package app.vaultmed.android.ui.viewer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.vaultmed.android.ui.components.VaultRadius
import app.vaultmed.android.ui.theme.ViewerTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL
import java.security.MessageDigest

data class ViewerTarget(
    val title: String,
    val storagePath: String,
    val mimeType: String,
)

object ViewedFilesCache {
    private fun dir(context: Context): File =
        File(context.cacheDir, "viewed_files").apply { mkdirs() }

    private fun keyFile(context: Context, storagePath: String): File {
        val digest = MessageDigest.getInstance("SHA-256").digest(storagePath.toByteArray())
        val hex = digest.joinToString("") { "%02x".format(it) }.take(24)
        val ext = storagePath.substringAfterLast('.', "bin").take(8).filter { it.isLetterOrDigit() }
        return File(dir(context), "$hex.$ext")
    }

    suspend fun getOrDownload(
        context: Context,
        storagePath: String,
        getSignedUrl: suspend (String) -> Result<String>,
    ): Result<File> = withContext(Dispatchers.IO) {
        val target = keyFile(context, storagePath)
        if (target.exists() && target.length() > 0L) {
            return@withContext Result.success(target)
        }
        val urlRes = getSignedUrl(storagePath)
        val signedUrl = urlRes.getOrElse { return@withContext Result.failure(it) }
        runCatching {
            val conn = URL(signedUrl).openConnection().apply {
                connectTimeout = 15_000
                readTimeout = 25_000
            }
            val tmp = File(dir(context), "${target.name}.tmp")
            conn.getInputStream().use { inp ->
                tmp.outputStream().use { out -> inp.copyTo(out) }
            }
            tmp.renameTo(target)
            target
        }
    }

    fun clearAll(context: Context) {
        runCatching {
            val d = dir(context)
            if (d.exists()) d.deleteRecursively()
        }
    }
}

@Composable
fun ReportViewerDialog(
    target: ViewerTarget,
    getSignedUrl: suspend (String) -> Result<String>,
    onOpenExternal: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var loading by remember(target.storagePath) { mutableStateOf(true) }
    var errorMsg by remember(target.storagePath) { mutableStateOf<String?>(null) }
    var localFile by remember(target.storagePath) { mutableStateOf<File?>(null) }
    var pageIndex by remember(target.storagePath) { mutableIntStateOf(0) }
    var pageCount by remember(target.storagePath) { mutableIntStateOf(1) }
    var currentBitmap by remember(target.storagePath) { mutableStateOf<Bitmap?>(null) }

    var scale by remember(target.storagePath, pageIndex) { mutableFloatStateOf(1f) }
    var offset by remember(target.storagePath, pageIndex) { mutableStateOf(Offset.Zero) }
    var dismissDragY by remember(target.storagePath) { mutableFloatStateOf(0f) }

    val isPdf = target.mimeType.contains("pdf", ignoreCase = true) ||
        target.storagePath.endsWith(".pdf", ignoreCase = true)

    LaunchedEffect(target.storagePath) {
        loading = true
        errorMsg = null
        ViewedFilesCache.getOrDownload(context, target.storagePath, getSignedUrl)
            .onSuccess { file ->
                localFile = file
                loading = false
            }
            .onFailure {
                errorMsg = "Couldn't load this file right now. Check your connection and try again."
                loading = false
            }
    }

    // Render PDF page or decode bitmap off main thread
    LaunchedEffect(localFile, pageIndex, isPdf) {
        val file = localFile ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            runCatching {
                if (isPdf) {
                    val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                    pfd.use { fd ->
                        PdfRenderer(fd).use { renderer ->
                            pageCount = renderer.pageCount.coerceAtLeast(1)
                            val safeIndex = pageIndex.coerceIn(0, pageCount - 1)
                            renderer.openPage(safeIndex).use { page ->
                                val scaleFactor = (1600f / page.width.coerceAtLeast(1)).coerceIn(1f, 3f)
                                val bmp = Bitmap.createBitmap(
                                    (page.width * scaleFactor).toInt(),
                                    (page.height * scaleFactor).toInt(),
                                    Bitmap.Config.ARGB_8888,
                                )
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bmp
                            }
                        }
                    }
                } else {
                    pageCount = 1
                    decodeSampledBitmap(file.absolutePath, maxDimPx = 1920)
                }
            }.onSuccess { bmp ->
                currentBitmap = bmp
                if (bmp == null) errorMsg = "Unsupported image format."
            }.onFailure {
                errorMsg = "Couldn't render this preview. Try opening it externally."
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            currentBitmap = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val backdropAlpha = (1f - (kotlin.math.abs(dismissDragY) / 900f)).coerceIn(0.35f, 1f)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ViewerTokens.Backdrop.copy(alpha = backdropAlpha))
                .graphicsLayer { translationY = dismissDragY },
        ) {
            // Solid dark viewer header
            Surface(color = ViewerTokens.BarSurface, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Close viewer",
                            tint = Color.White,
                        )
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(
                            text = target.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (isPdf) "Page ${pageIndex + 1} of $pageCount · Pinch to zoom" else "Pinch to zoom",
                            style = MaterialTheme.typography.labelMedium,
                            color = ViewerTokens.MutedText,
                        )
                    }
                    IconButton(onClick = onOpenExternal) {
                        Icon(
                            Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = "Open externally",
                            tint = Color.White,
                        )
                    }
                }
            }

            // Main Zoomable Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(pageIndex, localFile, scale) {
                        if (scale <= 1.02f) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (kotlin.math.abs(dismissDragY) > 190f) {
                                        onDismiss()
                                    } else {
                                        dismissDragY = 0f
                                    }
                                },
                                onDragCancel = { dismissDragY = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    dismissDragY = (dismissDragY + dragAmount).coerceAtLeast(-80f)
                                },
                            )
                        }
                    }
                    .pointerInput(pageIndex, localFile) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4.5f)
                            scale = newScale
                            offset = if (newScale > 1.02f) {
                                Offset(
                                    x = (offset.x + pan.x).coerceIn(-1200f, 1200f),
                                    y = (offset.y + pan.y).coerceIn(-1600f, 1600f),
                                )
                            } else {
                                Offset.Zero
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                when {
                    loading -> CircularProgressIndicator(color = ViewerTokens.Accent)
                    errorMsg != null -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(24.dp),
                    ) {
                        Text(
                            text = errorMsg ?: "Could not preview file.",
                            color = ViewerTokens.ErrorText,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = "Tap the top-right icon to open externally.",
                            color = ViewerTokens.MutedText,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }

                    currentBitmap != null -> {
                        val bmp = currentBitmap!!
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = target.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y,
                                ),
                        )
                    }
                }
            }

            // Bottom PDF pagination controls
            if (isPdf && pageCount > 1) {
                Surface(color = ViewerTokens.BarSurface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(VaultRadius.Control),
                            color = ViewerTokens.ControlBg,
                        ) {
                            IconButton(
                                onClick = { if (pageIndex > 0) pageIndex-- },
                                enabled = pageIndex > 0,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                    contentDescription = "Previous page",
                                    tint = if (pageIndex > 0) Color.White else ViewerTokens.DisabledIcon,
                                )
                            }
                        }

                        Text(
                            text = "Page ${pageIndex + 1} / $pageCount",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )

                        Surface(
                            shape = RoundedCornerShape(VaultRadius.Control),
                            color = ViewerTokens.ControlBg,
                        ) {
                            IconButton(
                                onClick = { if (pageIndex < pageCount - 1) pageIndex++ },
                                enabled = pageIndex < pageCount - 1,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = "Next page",
                                    tint = if (pageIndex < pageCount - 1) Color.White else ViewerTokens.DisabledIcon,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Downsamples large camera photos so low-RAM phones never hit OutOfMemoryError. */
private fun decodeSampledBitmap(path: String, maxDimPx: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val outW = bounds.outWidth
    val outH = bounds.outHeight
    var sample = 1
    if (outW > maxDimPx || outH > maxDimPx) {
        val largest = maxOf(outW, outH)
        while ((largest / sample) > maxDimPx) {
            sample *= 2
        }
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeFile(path, opts)
}
