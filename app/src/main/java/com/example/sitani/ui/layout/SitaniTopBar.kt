package com.example.sitani.ui.layout

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.sitani.R
import com.example.sitani.data.Profile
import com.example.sitani.ui.theme.BorderDefault
import com.example.sitani.ui.theme.BrandDark
import com.example.sitani.ui.theme.BrandPrimary
import com.example.sitani.ui.theme.DangerStrong
import com.example.sitani.ui.theme.TextSecondary

@Composable
fun AdaptiveStatusBarEffect(isDarkHeader: Boolean) {
    val view = LocalView.current
    val isDarkTheme = isSystemInDarkTheme()
    val useLightStatusBars = if (isDarkHeader) false else !isDarkTheme

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = useLightStatusBars
            controller.isAppearanceLightNavigationBars = !isDarkTheme
        }
    }
}

data class SitaniTopBarConfig(
    val key: String,
    val onBack: (() -> Unit)? = null,
    val actions: (@Composable RowScope.() -> Unit)? = null
)

class SitaniTopBarController {
    var config by mutableStateOf<SitaniTopBarConfig?>(null)
        private set

    fun update(config: SitaniTopBarConfig) {
        this.config = config
    }

    fun clear(key: String) {
        if (config?.key == key) config = null
    }
}

val LocalSitaniTopBarController = compositionLocalOf { SitaniTopBarController() }

@Composable
fun SitaniTopBar(
    title: String = "SITANI",
    profile: Profile? = null,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onLogout: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToUserManagement: () -> Unit = {}
) {
    var menuOpen by remember { mutableStateOf(false) }
    val initials = remember(profile?.nama) {
        val name = profile?.nama?.trim().orEmpty()
        if (name.isBlank()) "UT"
        else name.split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .map { it.first().uppercaseChar() }
            .joinToString("")
            .ifBlank { "UT" }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = BrandDark,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 56.dp, max = 64.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color.White
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(BrandPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_sitani_leaf),
                            contentDescription = "Logo SITANI",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                actions()

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onNotificationClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_notification_bell),
                        contentDescription = "Notifikasi",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Box {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(BrandPrimary)
                            .clickable { menuOpen = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = profile?.nama?.ifBlank { "-" } ?: "-",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = profile?.role?.ifBlank { "-" } ?: "-",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                        HorizontalDivider(color = BorderDefault)
                        DropdownMenuItem(
                            text = { Text("Profil Saya") },
                            onClick = {
                                menuOpen = false
                                onNavigateToProfile()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Pengaturan") },
                            onClick = {
                                menuOpen = false
                                onNavigateToSettings()
                            }
                        )
                        if (profile?.isSuperadmin == true) {
                            DropdownMenuItem(
                                text = { Text("Kelola User") },
                                onClick = {
                                    menuOpen = false
                                    onNavigateToUserManagement()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Keluar", color = DangerStrong) },
                            onClick = {
                                menuOpen = false
                                onLogout()
                            }
                        )
                    }
                }
            }
        }
    }
}