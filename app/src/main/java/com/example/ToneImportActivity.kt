package com.example

import android.app.AlertDialog
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.example.data.local.SettingsDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class ToneImportActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent.data
        if (intent.action != "com.link.action.SET_RINGTONE" || uri?.scheme != "content" || intent.type != "audio/wav") {
            finish()
            return
        }
        val title = intent.getStringExtra("tone_title")?.take(100)?.ifBlank { "Custom ringtone" } ?: "Custom ringtone"
        AlertDialog.Builder(this)
            .setTitle("Set LINK ringtone?")
            .setMessage(title)
            .setNegativeButton("Cancel") { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .setPositiveButton("Apply") { _, _ ->
                lifecycleScope.launch {
                    val result = runCatching {
                        withContext(Dispatchers.IO) {
                            val dir = File(filesDir, "imported_tones").apply { mkdirs() }
                            val file = File(dir, UUID.randomUUID().toString() + ".wav")
                            try {
                                val input = contentResolver.openInputStream(uri) ?: error("Cannot read audio")
                                input.use { source ->
                                    file.outputStream().use { out ->
                                        val buffer = ByteArray(8192)
                                        var total = 0L
                                        while (true) {
                                            val count = source.read(buffer)
                                            if (count < 0) break
                                            total += count
                                            require(total <= 15L * 1024 * 1024) { "Audio too large" }
                                            out.write(buffer, 0, count)
                                        }
                                        require(total > 44) { "Empty audio" }
                                    }
                                }
                                val header = ByteArray(12)
                                file.inputStream().use { require(it.read(header) == 12) }
                                require(String(header, 0, 4, Charsets.US_ASCII) == "RIFF" && String(header, 8, 4, Charsets.US_ASCII) == "WAVE") { "Invalid WAV" }
                                val saved = FileProvider.getUriForFile(this@ToneImportActivity, packageName + ".tones", file)
                                SettingsDataStore(applicationContext).setImportedRingtone(saved.toString(), title)
                            } catch (e: Exception) {
                                file.delete()
                                throw e
                            }
                        }
                    }
                    Toast.makeText(this@ToneImportActivity, if (result.isSuccess) "LINK ringtone applied" else "Could not import ringtone", Toast.LENGTH_LONG).show()
                    finish()
                }
            }.show()
    }
}
