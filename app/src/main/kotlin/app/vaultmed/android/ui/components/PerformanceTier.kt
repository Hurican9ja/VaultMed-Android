package app.vaultmed.android.ui.components

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Low-end phone auto-tiering:
 * Detects Android Go / low-RAM devices (<= 3 GB or isLowRamDevice) and system
 * reduced-motion so decorative blur, circular wipe, stagger, and ambient loops
 * turn off automatically while keeping the UI crisp and responsive.
 */
enum class PerfTier {
    FULL,
    LITE,
}

fun detectPerfTier(context: Context): PerfTier {
    if (prefersReducedMotion(context)) return PerfTier.LITE
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    if (am?.isLowRamDevice == true) return PerfTier.LITE
    val memInfo = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(memInfo)
    val totalGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
    if (totalGb in 0.1..3.2) return PerfTier.LITE
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return PerfTier.LITE
    return PerfTier.FULL
}

@Composable
fun rememberPerfTier(): PerfTier {
    val context = LocalContext.current
    return remember(context) { detectPerfTier(context) }
}
