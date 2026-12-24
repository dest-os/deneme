package com.uygulama

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.provider.OpenableColumns
import android.util.Base64
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Utils {

    private val varsayilanHaricKlasorler = setOf(
        ".git",
        ".gradle",
        ".idea",
        "build",
        "node_modules",
        ".cxx",
        "captures"
    )

    private val varsayilanHaricDosyalar = setOf(
        ".DS_Store",
        "Thumbs.db",
        "local.properties"
    )

    fun anlikSaat(): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }

    fun pilYuzdesi(context: Context): Int {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) (level * 100) / scale else 100
        } catch (_: Exception) {
            100
        }
    }

    fun wifiBagliMi(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } catch (_: Exception) {
            true
        }
    }

    fun klasorAdiniAl(context: Context, treeUri: Uri): String {
        return try {
            DocumentFile.fromTreeUri(context, treeUri)?.name ?: "YeniProje"
        } catch (_: Exception) {
            "YeniProje"
        }
    }

    fun yoluTemizle(hamYol: String): String {
        return hamYol
            .replace('\\', '/')
            .split('/')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != "." && it != ".." }
            .joinToString("/")
    }

    suspend fun klasoruTara(
        context: Context,
        treeUri: Uri,
        haricKlasorler: List<String>
    ): List<YerelDosya> = withContext(Dispatchers.IO) {
        val sonuc = mutableListOf<YerelDosya>()
        val kok = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext sonuc
        val engelliKlasorler = varsayilanHaricKlasorler +
            haricKlasorler.map { it.trim() }.filter { it.isNotEmpty() }

        fun tara(klasor: DocumentFile, onEk: String) {
            for (oge in klasor.listFiles()) {
                val ad = oge.name?.trim() ?: continue
                if (oge.isDirectory) {
                    if (engelliKlasorler.any { it.equals(ad, ignoreCase = true) }) continue
                    val yeniOnEk = if (onEk.isEmpty()) ad else "$onEk/$ad"
                    tara(oge, yeniOnEk)
                } else if (oge.isFile) {
                    if (varsayilanHaricDosyalar.any { it.equals(ad, ignoreCase = true) }) continue
                    try {
                        val bytes = context.contentResolver.openInputStream(oge.uri)?.use { it.readBytes() }
                        if (bytes != null) {
                            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                            val temizYol = yoluTemizle(if (onEk.isEmpty()) ad else "$onEk/$ad")
                            if (temizYol.isNotEmpty()) {
                                sonuc.add(YerelDosya(ad = ad, goreliYol = temizYol, base64Icerik = b64))
                            }
                        }
                    } catch (_: Exception) {
                    }
                }
            }
        }

        tara(kok, "")
        sonuc.distinctBy { it.goreliYol }.sortedBy { it.goreliYol }
    }

    fun tekDosyaOku(context: Context, fileUri: Uri): YerelDosya? {
        return try {
            var dosyaAdi = "guncel_dosya"
            context.contentResolver.query(fileUri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex >= 0) {
                    dosyaAdi = cursor.getString(nameIndex)
                }
            }
            val bytes = context.contentResolver.openInputStream(fileUri)?.use { it.readBytes() } ?: return null
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            YerelDosya(ad = dosyaAdi, goreliYol = yoluTemizle(dosyaAdi), base64Icerik = b64)
        } catch (_: Exception) {
            null
        }
    }
}
