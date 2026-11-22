package com.example.sitani.data

import android.content.Context
import com.example.sitani.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeoutOrNull

sealed class ProfileLoadResult {
    data class Success(val profile: Profile) : ProfileLoadResult()
    data object Inactive : ProfileLoadResult()
    data object NotFound : ProfileLoadResult()
    data object OfflineNoCache : ProfileLoadResult()
    data class Error(val message: String?) : ProfileLoadResult()
}

class ProfileSessionManager(
    context: Context,
    private val profileRepository: ProfileRepository = ProfileRepository(),
    private val authRepository: AuthRepository = AuthRepository()
) {
    private val cache = ProfileCache(context.applicationContext)

    private val _profile = MutableStateFlow<Profile?>(cache.load())
    val profile: StateFlow<Profile?> = _profile.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    suspend fun loadForUser(userId: String, timeoutMs: Long = 4000L): ProfileLoadResult {
        _loading.value = true
        try {
            val remote = withTimeoutOrNull(timeoutMs) {
                runCatching { profileRepository.getMyProfile(userId) }.getOrNull()
            }
            if (remote != null) {
                if (!remote.isActive) {
                    _profile.value = null
                    cache.clear()
                    return ProfileLoadResult.Inactive
                }
                _profile.value = remote
                cache.save(remote)
                return ProfileLoadResult.Success(remote)
            }

            // remote null/timeout/fetch failed - try cache
            val cached = cache.load()
            if (cached != null && cached.id == userId) {
                if (!cached.isActive) {
                    _profile.value = null
                    cache.clear()
                    return ProfileLoadResult.Inactive
                }
                _profile.value = cached
                return ProfileLoadResult.Success(cached)
            }

            // no cache, check if we had a timeout vs not found
            // Distinguish: if remote fetch completed (not timeout) and returned null => NotFound
            val fetchCompleted = withTimeoutOrNull(1L) { true } != null // always true; need better check
            return ProfileLoadResult.OfflineNoCache
        } finally {
            _loading.value = false
        }
    }

    suspend fun loadForUserStrict(userId: String, timeoutMs: Long = 4000L): ProfileLoadResult {
        _loading.value = true
        try {
            val fetchResult = withTimeoutOrNull(timeoutMs) {
                runCatching { profileRepository.getMyProfile(userId) }
            }

            if (fetchResult == null) {
                // timeout
                val cached = cache.load()
                if (cached != null && cached.id == userId) {
                    if (!cached.isActive) {
                        _profile.value = null
                        cache.clear()
                        return ProfileLoadResult.Inactive
                    }
                    _profile.value = cached
                    return ProfileLoadResult.Success(cached)
                }
                return ProfileLoadResult.OfflineNoCache
            }

            val remote = fetchResult.getOrElse { e ->
                val cached = cache.load()
                if (cached != null && cached.id == userId) {
                    if (!cached.isActive) {
                        _profile.value = null
                        cache.clear()
                        return ProfileLoadResult.Inactive
                    }
                    _profile.value = cached
                    return ProfileLoadResult.Success(cached)
                }
                return ProfileLoadResult.Error(e.message)
            }

            if (remote == null) {
                _profile.value = null
                cache.clear()
                return ProfileLoadResult.NotFound
            }

            if (!remote.isActive) {
                _profile.value = null
                cache.clear()
                return ProfileLoadResult.Inactive
            }

            _profile.value = remote
            cache.save(remote)
            return ProfileLoadResult.Success(remote)
        } finally {
            _loading.value = false
        }
    }

    fun clear() {
        _profile.value = null
        cache.clear()
    }

    fun setProfile(profile: Profile?) {
        _profile.value = profile
    }

    fun cachedProfile(): Profile? = cache.load()

    suspend fun refreshFromRemote(userId: String, timeoutMs: Long = 4000L): ProfileLoadResult {
        val fetchResult = withTimeoutOrNull(timeoutMs) {
            runCatching { profileRepository.getMyProfile(userId) }
        } ?: return ProfileLoadResult.OfflineNoCache

        val remote = fetchResult.getOrElse { e -> return ProfileLoadResult.Error(e.message) }
            ?: return ProfileLoadResult.NotFound

        if (!remote.isActive) {
            _profile.value = null
            cache.clear()
            return ProfileLoadResult.Inactive
        }

        _profile.value = remote
        cache.save(remote)
        return ProfileLoadResult.Success(remote)
    }
}
