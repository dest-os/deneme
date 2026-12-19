package com.uygulama

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class GitHubRepository {

    private fun baglantiAc(urlStr: String, token: String, metod: String = "GET"): HttpURLConnection {
        val url = URL(urlStr)
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = metod
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        conn.setRequestProperty("User-Agent", "Ares-GitHub-Yukleyici")
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        return conn
    }

    suspend fun kullaniciGetir(token: String): Result<KullaniciBilgi> = withContext(Dispatchers.IO) {
        try {
            val conn = baglantiAc("https://api.github.com/user", token)
            val kod = conn.responseCode
            if (kod in 200..299) {
                val metin = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(metin)
                Result.success(
                    KullaniciBilgi(
                        login = json.optString("login", "")
                    )
                )
            } else {
                Result.failure(Exception("Geçersiz token ($kod)"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun repoOlusturVeyaGetir(token: String, repoAdi: String, gizliMi: Boolean): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val conn = baglantiAc("https://api.github.com/user/repos", token, "POST")
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")

            val body = JSONObject().apply {
                put("name", repoAdi)
                put("private", gizliMi)
                put("auto_init", false)
            }
            OutputStreamWriter(conn.outputStream, "UTF-8").use { it.write(body.toString()) }

            val kod = conn.responseCode
            if (kod in 200..299 || kod == 422) {
                Result.success(true)
            } else {
                val hata = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP $kod"
                Result.failure(Exception("Repo oluşturulamadı ($kod): $hata"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun dosyaYukleVeyaGuncelle(
        token: String,
        sahip: String,
        repoAdi: String,
        yol: String,
        base64Icerik: String,
        mesaj: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val temizYol = yol.trim().removePrefix("/")
            val apiUrl = "https://api.github.com/repos/$sahip/$repoAdi/contents/$temizYol"

            var mevcutSha: String? = null
            try {
                val getConn = baglantiAc(apiUrl, token, "GET")
                if (getConn.responseCode == 200) {
                    val mevcutMetin = getConn.inputStream.bufferedReader().use { it.readText() }
                    val mevcutJson = JSONObject(mevcutMetin)
                    mevcutSha = mevcutJson.optString("sha", null)
                }
            } catch (_: Exception) {
            }

            val putConn = baglantiAc(apiUrl, token, "PUT")
            putConn.doOutput = true
            putConn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")

            val body = JSONObject().apply {
                put("message", mesaj)
                put("content", base64Icerik)
                if (!mevcutSha.isNullOrBlank()) {
                    put("sha", mevcutSha)
                }
            }
            OutputStreamWriter(putConn.outputStream, "UTF-8").use { it.write(body.toString()) }

            val kod = putConn.responseCode
            if (kod in 200..299) {
                Result.success(true)
            } else {
                val hata = putConn.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP $kod"
                Result.failure(Exception("HTTP $kod: $hata"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun depolariListele(token: String): Result<List<RepoBilgi>> = withContext(Dispatchers.IO) {
        try {
            val conn = baglantiAc("https://api.github.com/user/repos?sort=updated&per_page=30", token, "GET")
            val kod = conn.responseCode
            if (kod in 200..299) {
                val metin = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONArray(metin)
                val liste = mutableListOf<RepoBilgi>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    liste.add(
                        RepoBilgi(
                            name = obj.optString("name", ""),
                            private = obj.optBoolean("private", false),
                            htmlUrl = obj.optString("html_url", "")
                        )
                    )
                }
                Result.success(liste)
            } else {
                Result.failure(Exception("Depolar alınamadı ($kod)"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sonBuildDurumu(token: String, sahip: String, repoAdi: String): String = withContext(Dispatchers.IO) {
        try {
            val conn = baglantiAc("https://api.github.com/repos/$sahip/$repoAdi/actions/runs?per_page=1", token, "GET")
            if (conn.responseCode in 200..299) {
                val metin = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(metin)
                val runs = json.optJSONArray("workflow_runs")
                if (runs != null && runs.length() > 0) {
                    val son = runs.getJSONObject(0)
                    val status = son.optString("status", "")
                    val conclusion = son.optString("conclusion", "")
                    when {
                        status == "in_progress" || status == "queued" -> "Derleniyor..."
                        conclusion == "success" -> "Başarılı (APK Hazır)"
                        conclusion == "failure" -> "Hata Oluştu"
                        else -> status.ifBlank { "Bilinmiyor" }
                    }
                } else {
                    "Derleme Yok"
                }
            } else {
                "Kontrol Edilemedi"
            }
        } catch (_: Exception) {
            "Kontrol Edilemedi"
        }
    }
}
