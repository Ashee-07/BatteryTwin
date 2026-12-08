package com.batterytwin.data.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.batterytwin.data.database.Sample
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class CsvExporter(private val context: Context) {

    fun exportSamples(samples: List<Sample>) {
        val fileName = "BatteryTwin_Log_${System.currentTimeMillis()}.csv"
        val file = File(context.cacheDir, fileName)
        
        val header = "Timestamp,Level,Current_mA,Voltage_V,Temp_C,Charging,Screen,Brightness,Network,Thermal,TopApp\n"
        
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        
        val content = StringBuilder().apply {
            append(header)
            samples.forEach { sample ->
                append(sdf.format(Date(sample.ts))).append(",")
                append(sample.level).append(",")
                // Convert uA to mA
                append(sample.currentUa / 1000f).append(",")
                // Convert mV to V
                append(sample.voltageMv / 1000f).append(",")
                // Convert deciC to C
                append(sample.tempDeciC / 10f).append(",")
                append(if (sample.plugged > 0) "Yes" else "No").append(",")
                append(sample.screenOn).append(",")
                append(sample.brightness).append(",")
                append(sample.netType).append(",")
                append(sample.thermalStatus).append(",")
                append(sample.topApp ?: "N/A").append("\n")
            }
        }.toString()

        file.writeText(content)
        shareFile(file)
    }

    private fun shareFile(file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "BatteryTwin Telemetry Export")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        
        context.startActivity(Intent.createChooser(intent, "Export Telemetry CSV"))
    }
}
