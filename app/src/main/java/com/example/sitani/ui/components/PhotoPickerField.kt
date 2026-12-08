package com.example.sitani.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Environment
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult // Launcher Compose untuk hasil Activity eksternal
import androidx.activity.result.PickVisualMediaRequest // Permintaan pemilih foto galeri sistem
import androidx.activity.result.contract.ActivityResultContracts // Kontrak kamera (TakePicture) dan galeri (PickVisualMedia)
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider // Membagikan URI file sementara secara aman ke aplikasi kamera
import com.example.sitani.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.roundToInt

const val MAX_BUKTI_PHOTOS = 3
private const val PREFS_PHOTO_PICKER = "photo_picker_pending"
private const val KEY_PENDING_PATH = "pending_camera_path"
private const val KEY_REPLACE_INDEX = "pending_replace_index"

fun parsePhotoPaths(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    val trimmed = raw.trim()
    if (trimmed.startsWith("[")) {
        return runCatching {
            Json.decodeFromString<List<String>>(trimmed)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(MAX_BUKTI_PHOTOS)
        }.getOrElse { listOf(trimmed) }
    }
    return listOf(trimmed)
}

fun encodePhotoPaths(paths: List<String>): String? {
    val clean = paths.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(MAX_BUKTI_PHOTOS)
    return when {
        clean.isEmpty() -> null
        clean.size == 1 -> clean.first()
        else -> Json.encodeToString(clean)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoPickerField(
    photoPath: String?,
    onPhotoChanged: (String?) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Foto bukti",
    showLabel: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val photos = remember(photoPath) { parsePhotoPaths(photoPath) }
    val currentPhotos by rememberUpdatedState(photos)
    val currentOnPhotoChanged by rememberUpdatedState(onPhotoChanged)

    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(PREFS_PHOTO_PICKER, Context.MODE_PRIVATE)
    }

    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }
    var replaceIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    val currentReplaceIndex by rememberUpdatedState(replaceIndex)

    var processing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showSourceSheet by remember { mutableStateOf(false) }
    var fullScreenIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    fun applyNewPhotos(newPaths: List<String>, targetReplaceIndex: Int?) {
        if (newPaths.isEmpty()) return
        val base = currentPhotos
        val updated = if (targetReplaceIndex != null && targetReplaceIndex in base.indices) {
            base.toMutableList().apply { this[targetReplaceIndex] = newPaths.first() }
        } else {
            (base + newPaths).distinct().take(MAX_BUKTI_PHOTOS)
        }
        currentOnPhotoChanged(encodePhotoPaths(updated))
    }

    fun removePhotoAt(index: Int) {
        val updated = currentPhotos.filterIndexed { i, _ -> i != index }
        currentOnPhotoChanged(encodePhotoPaths(updated))
    }

    // Menerima hasil foto dari kamera sistem lalu mengompresnya di thread IO
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val tempPath = pendingPath ?: prefs.getString(KEY_PENDING_PATH, null) // tempPath = path foto sementara (cadangan dari SharedPreferences prefs jika Activity sempat recreate)
        val storedReplace = prefs.getInt(KEY_REPLACE_INDEX, -1).takeIf { it >= 0 } // Indeks foto yang diganti jika ada
        val targetReplace = currentReplaceIndex ?: storedReplace // Prioritaskan state memori sebelum cadangan prefs
        pendingPath = null
        replaceIndex = null
        prefs.edit().remove(KEY_PENDING_PATH).remove(KEY_REPLACE_INDEX).apply() // Bersihkan state sementara di prefs
        Log.d("PhotoPicker", "TakePicture result: success=$success tempPath=$tempPath")

        if (success && tempPath != null) {
            scope.launch {
                processing = true
                val compressedPath = withContext(Dispatchers.IO) { compressPhoto(tempPath) } // Kompres foto di thread IO agar UI tidak macet
                if (compressedPath != null) {
                    applyNewPhotos(listOf(compressedPath), targetReplace)
                } else {
                    withContext(Dispatchers.IO) { File(tempPath).delete() }
                    errorMessage = "Foto gagal diproses. Coba ambil ulang."
                }
                processing = false
            }
        } else if (tempPath != null) {
            File(tempPath).delete()
        }
    }

    val singleGalleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val targetReplace = currentReplaceIndex
        replaceIndex = null
        if (uri == null) return@rememberLauncherForActivityResult

        scope.launch {
            processing = true
            val compressedPath = withContext(Dispatchers.IO) { copyAndCompressUri(context, uri) }
            if (compressedPath != null) {
                applyNewPhotos(listOf(compressedPath), targetReplace)
            } else {
                errorMessage = "Foto gagal diproses. Coba pilih foto lain."
            }
            processing = false
        }
    }

    val multiGalleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_BUKTI_PHOTOS)
    ) { uris ->
        val targetReplace = currentReplaceIndex
        replaceIndex = null
        if (uris.isEmpty()) return@rememberLauncherForActivityResult

        val remaining = (MAX_BUKTI_PHOTOS - currentPhotos.size).coerceAtLeast(0)
        if (remaining == 0 && targetReplace == null) return@rememberLauncherForActivityResult

        val selected = if (targetReplace != null) uris.take(1) else uris.take(remaining)
        val wasTrimmed = targetReplace == null && uris.size > remaining

        scope.launch {
            processing = true
            val compressedPaths = withContext(Dispatchers.IO) {
                selected.mapNotNull { copyAndCompressUri(context, it) }
            }
            if (compressedPaths.isNotEmpty()) {
                applyNewPhotos(compressedPaths, targetReplace)
                errorMessage = when {
                    wasTrimmed -> "Maksimal $MAX_BUKTI_PHOTOS foto. Hanya $remaining foto pertama yang ditambahkan."
                    compressedPaths.size < selected.size -> "Sebagian foto gagal diproses."
                    else -> null
                }
            } else {
                errorMessage = "Foto gagal diproses. Coba pilih foto lain."
            }
            processing = false
        }
    }

    fun openCamera() {
        errorMessage = null
        val file = createPictureFile(context)
        if (file == null) {
            replaceIndex = null
            errorMessage = "Penyimpanan tidak tersedia di perangkat ini."
            return
        }
        runCatching {
            pendingPath?.let { File(it).delete() }
            pendingPath = file.absolutePath
            prefs.edit()
                .putString(KEY_PENDING_PATH, file.absolutePath)
                .putInt(KEY_REPLACE_INDEX, replaceIndex ?: -1)
                .commit()
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            cameraLauncher.launch(uri)
        }.onFailure {
            file.delete()
            pendingPath = null
            replaceIndex = null
            prefs.edit().remove(KEY_PENDING_PATH).remove(KEY_REPLACE_INDEX).apply()
            errorMessage = "Kamera tidak tersedia di perangkat ini."
        }
    }

    fun openGallery() {
        errorMessage = null
        val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        val remaining = (MAX_BUKTI_PHOTOS - currentPhotos.size).coerceAtLeast(0)
        runCatching {
            if (replaceIndex != null || remaining <= 1) {
                singleGalleryLauncher.launch(request)
            } else {
                multiGalleryLauncher.launch(request)
            }
        }.onFailure {
            replaceIndex = null
            errorMessage = "Galeri tidak tersedia di perangkat ini."
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (showLabel && label.isNotBlank()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = if (photos.isEmpty()) "Opsional (maks. $MAX_BUKTI_PHOTOS)" else "Opsional · ${photos.size}/$MAX_BUKTI_PHOTOS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary
                )
            }
        }

        if (photos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceSubtle)
                    .border(
                        width = 1.5.dp,
                        color = BorderChart,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(enabled = !processing) {
                        replaceIndex = null
                        showSourceSheet = true
                    }
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (processing) {
                    CircularProgressIndicator(color = BrandPrimary, modifier = Modifier.size(28.dp))
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(BrandPrimary.copy(alpha = 0.12f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = BrandPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Ketuk untuk tambah foto bukti",
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = "Kamera atau galeri · Maks. $MAX_BUKTI_PHOTOS foto",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        } else {
            val canAddMore = photos.size < MAX_BUKTI_PHOTOS
            val emptySlots = (MAX_BUKTI_PHOTOS - photos.size - if (canAddMore) 1 else 0).coerceAtLeast(0)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                photos.forEachIndexed { index, path ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, BorderChart)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { fullScreenIndex = index }
                        ) {
                            PhotoImage(
                                path = path,
                                maxSize = 600,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .clickable(enabled = !processing) { removePhotoAt(index) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Hapus foto",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                if (canAddMore) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceSubtle)
                            .border(1.5.dp, BorderChart, RoundedCornerShape(12.dp))
                            .clickable(enabled = !processing) {
                                replaceIndex = null
                                showSourceSheet = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (processing) {
                            CircularProgressIndicator(color = BrandPrimary, modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Tambah foto",
                                    tint = BrandPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "Tambah",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                repeat(emptySlots) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }
    }

    if (showSourceSheet) {
        val remaining = (MAX_BUKTI_PHOTOS - photos.size).coerceAtLeast(1)
        ModalBottomSheet(
            onDismissRequest = {
                showSourceSheet = false
                replaceIndex = null
            },
            containerColor = SurfaceWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (replaceIndex != null) "Ganti foto bukti" else "Tambah foto bukti",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                Surface(
                    onClick = {
                        showSourceSheet = false
                        openCamera()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceSubtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            tint = BrandPrimary
                        )
                        Column {
                            Text("Ambil foto (Kamera)", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = TextPrimary)
                            Text("Foto langsung menggunakan kamera", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                }

                Surface(
                    onClick = {
                        showSourceSheet = false
                        openGallery()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceSubtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = null,
                            tint = BrandPrimary
                        )
                        Column {
                            Text("Pilih dari galeri", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = TextPrimary)
                            val sub = if (replaceIndex == null && remaining > 1) {
                                "Bisa pilih hingga $remaining foto sekaligus"
                            } else {
                                "Pilih gambar dari penyimpanan perangkat"
                            }
                            Text(sub, fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }

    val activeFullScreen = fullScreenIndex
    if (activeFullScreen != null && photos.isNotEmpty()) {
        val safeIdx = activeFullScreen.coerceIn(0, photos.lastIndex)
        val pagerState = rememberPagerState(initialPage = safeIdx, pageCount = { photos.size })
        LaunchedEffect(safeIdx) {
            if (pagerState.currentPage != safeIdx) pagerState.scrollToPage(safeIdx)
        }

        Dialog(
            onDismissRequest = { fullScreenIndex = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    PhotoImage(
                        path = photos[page],
                        maxSize = 2048,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(12.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Black.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${photos.size}",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    IconButton(
                        onClick = { fullScreenIndex = null },
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.55f), CircleShape)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.White)
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            replaceIndex = pagerState.currentPage
                            showSourceSheet = true
                        },
                        enabled = !processing,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text("Ganti")
                    }
                    OutlinedButton(
                        onClick = {
                            val page = pagerState.currentPage
                            val remainingAfter = photos.size - 1
                            removePhotoAt(page)
                            fullScreenIndex = if (remainingAfter <= 0) null else page.coerceAtMost(remainingAfter - 1)
                        },
                        enabled = !processing,
                        border = BorderStroke(1.dp, DangerStrong.copy(alpha = 0.8f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFB4AB))
                    ) {
                        Text("Hapus")
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoImage(
    path: String,
    maxSize: Int,
    modifier: Modifier = Modifier,
    contentScale: ContentScale
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, path, maxSize) {
        value = withContext(Dispatchers.IO) { decodeSampledBitmap(path, maxSize) }
    }

    val current = bitmap
    if (current != null) {
        Image(
            bitmap = current.asImageBitmap(),
            contentDescription = "Pratinjau foto bukti",
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("Foto tidak dapat dibuka", color = TextSecondary, fontSize = 12.sp)
        }
    }
}

private fun createPictureFile(context: Context): File? {
    val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        ?: File(context.filesDir, "Pictures").apply { mkdirs() }
    if (!dir.exists() && !dir.mkdirs()) return null
    val file = File(dir, "bukti_${UUID.randomUUID()}_${System.currentTimeMillis()}.jpg")
    return runCatching {
        file.createNewFile()
        file
    }.getOrElse {
        file.delete()
        null
    }
}

private fun copyAndCompressUri(context: Context, uri: Uri): String? {
    val file = createPictureFile(context) ?: return null
    val copied = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(file).use { output ->
                input.copyTo(output)
            }
            true
        } ?: false
    }.getOrDefault(false)
    if (!copied) {
        file.delete()
        return null
    }
    val compressed = compressPhoto(file.absolutePath)
    if (compressed == null) file.delete()
    return compressed
}

private fun compressPhoto(path: String): String? {
    val file = File(path)
    if (!file.exists()) return null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    val longestSide = maxOf(bounds.outWidth, bounds.outHeight)
    while (longestSide / sampleSize > 2560) {
        sampleSize *= 2
    }

    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val original = BitmapFactory.decodeFile(path, options) ?: return null

    val rotated = applyExifOrientation(original, path)
    val scale = minOf(
        1280f / rotated.width,
        1280f / rotated.height,
        1f
    )
    val scaled = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            rotated,
            (rotated.width * scale).roundToInt().coerceAtLeast(1),
            (rotated.height * scale).roundToInt().coerceAtLeast(1),
            true
        )
    } else {
        rotated
    }

    val saved = runCatching {
        FileOutputStream(file).use { output ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 80, output)
        }
    }.getOrDefault(false)

    if (scaled !== rotated) scaled.recycle()
    if (rotated !== original) rotated.recycle()
    original.recycle()

    return if (saved) file.absolutePath else null
}

private fun applyExifOrientation(bitmap: Bitmap, path: String): Bitmap {
    val orientation = runCatching {
        ExifInterface(path).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.setRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.setRotate(270f)
            matrix.postScale(-1f, 1f)
        }
    }

    return if (matrix.isIdentity) {
        bitmap
    } else {
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

private fun decodeSampledBitmap(path: String, maxSize: Int): Bitmap? {
    val file = File(path)
    if (!file.exists()) return null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (bounds.outWidth / sampleSize > maxSize || bounds.outHeight / sampleSize > maxSize) {
        sampleSize *= 2
    }

    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return BitmapFactory.decodeFile(path, options)
}
