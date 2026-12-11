package com.aglakadam.app.core.scanning

import android.app.ActivityManager
import android.content.Context
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability

data class ScannerCapabilityReport(
    val totalRamMb: Long,
    val playServicesAvailable: Boolean,
    val supportsMlKitDocScanner: Boolean
)

/**
 * Checks ML Kit Document Scanner prerequisites:
 * - Total device RAM >= 1.7 GB (ML Kit throws UNSUPPORTED below 1.7 GB)
 * - Google Play Services present and usable
 */
object DeviceScannerCapability {

    private const val MIN_MLKIT_SCANNER_RAM_BYTES = 1_700_000_000L

    fun inspect(context: Context): ScannerCapabilityReport {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamBytes = memInfo.totalMem

        val playStatus = runCatching {
            GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
        }.getOrDefault(ConnectionResult.SERVICE_MISSING)

        val playOk = playStatus == ConnectionResult.SUCCESS
        val ramOk = totalRamBytes >= MIN_MLKIT_SCANNER_RAM_BYTES

        return ScannerCapabilityReport(
            totalRamMb = totalRamBytes / (1024L * 1024L),
            playServicesAvailable = playOk,
            supportsMlKitDocScanner = playOk && ramOk
        )
    }
}
