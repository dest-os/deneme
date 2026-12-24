package com.uygulama

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class GitHubRepository {

    private fun baglantiAc(
        urlStr: String,
        token: String,
        metod: String = "GET",
        zamanAsimiMs: Int = 30000
    ): HttpURLConnection {
        val url = URL(urlStr)
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = metod
        conn.setRequestProperty("Authorization", "Bearer ${token.trim()}")
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        conn.setRequestProperty("User-Agent", "Ares-GitHub-Yukleyici")
        conn.connectTimeout = 20000
        conn.readTimeout = zamanAsimiMs
        return conn
    }

    private fun yoluUrlKodla(yol: String): String {
        return Utils.yoluTemizle(yol)
            .split("/")
            .joinToString("/") { parca ->
                URLEncoder.encode(parca, "UTF-8").replace("+", "%20")
            }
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

    suspend fun repoOlusturVeyaGetir(
        token: String,
        sahip: String,
        repoAdi: String,
        gizliMi: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val kodluSahip = URLEncoder.encode(sahip.trim(), "UTF-8").replace("+", "%20")
            val kodluRepo = URLEncoder.encode(repoAdi.trim(), "UTF-8").replace("+", "%20")
            val kontrolConn = baglantiAc("https://api.github.com/repos/$kodluSahip/$kodluRepo", token, "GET")
            if (kontrolConn.responseCode in 200..299) {
                val metin = kontrolConn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(metin)
                val dal = json.optString("default_branch", "main").ifBlank { "main" }
                return@withContext Result.success(dal)
            }

            val conn = baglantiAc("https://api.github.com/user/repos", token, "POST")
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")

            val body = JSONObject().apply {
                put("name", repoAdi.trim())
                put("private", gizliMi)
                put("auto_init", true)
            }
            OutputStreamWriter(conn.outputStream, "UTF-8").use { it.write(body.toString()) }

            val kod = conn.responseCode
            if (kod in 200..299) {
                val metin = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(metin)
                val dal = json.optString("default_branch", "main").ifBlank { "main" }
                delay(1500L)
                Result.success(dal)
            } else if (kod == 422) {
                Result.success("main")
            } else {
                val hata = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP $kod"
                Result.failure(Exception("Repo oluşturulamadı ($kod): $hata"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun blobOlustur(
        token: String,
        kodluSahip: String,
        kodluRepo: String,
        base64Icerik: String
    ): Result<String> {
        var sonHata = "Bilinmeyen hata"
        val bodyStr = JSONObject().apply {
            put("content", base64Icerik)
            put("encoding", "base64")
        }.toString()

        for (deneme in 1..4) {
            try {
                val conn = baglantiAc(
                    urlStr = "https://api.github.com/repos/$kodluSahip/$kodluRepo/git/blobs",
                    token = token,
                    metod = "POST",
                    zamanAsimiMs = 60000
                )
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                OutputStreamWriter(conn.outputStream, "UTF-8").use { it.write(bodyStr) }

                val kod = conn.responseCode
                if (kod in 200..299) {
                    val metin = conn.inputStream.bufferedReader().use { it.readText() }
                    val sha = JSONObject(metin).optString("sha", "")
                    if (sha.isNotBlank()) return Result.success(sha)
                    sonHata = "Boş blob SHA döndü"
                } else {
                    val hata = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP $kod"
                    sonHata = "HTTP $kod: $hata"
                    if (kod == 403 || kod == 429) {
                        Thread.sleep(1500L * deneme)
                        continue
                    }
                }
            } catch (e: Exception) {
                sonHata = e.localizedMessage ?: "Bağlantı hatası"
            }
            Thread.sleep(400L * deneme)
        }
        return Result.failure(Exception(sonHata))
    }

    suspend fun projeyiTekCommitIleYukle(
        token: String,
        sahip: String,
        repoAdi: String,
        dal: String,
        dosyalar: List<YerelDosya>,
        mesaj: String,
        ilerleme: (Int, Int, String) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            if (dosyalar.isEmpty()) {
                return@withContext Result.failure(Exception("Yüklenecek dosya bulunamadı"))
            }

            val kodluSahip = URLEncoder.encode(sahip.trim(), "UTF-8").replace("+", "%20")
            val kodluRepo = URLEncoder.encode(repoAdi.trim(), "UTF-8").replace("+", "%20")
            val kodluDal = yoluUrlKodla(dal)

            var ustCommitSha: String? = null
            var baseTreeSha: String? = null

            val refConn = baglantiAc(
                "https://api.github.com/repos/$kodluSahip/$kodluRepo/git/ref/heads/$kodluDal",
                token,
                "GET"
            )
            if (refConn.responseCode in 200..299) {
                val refJson = JSONObject(refConn.inputStream.bufferedReader().use { it.readText() })
                ustCommitSha = refJson.optJSONObject("object")?.optString("sha", null)
                if (!ustCommitSha.isNullOrBlank()) {
                    val commitConn = baglantiAc(
                        "https://api.github.com/repos/$kodluSahip/$kodluRepo/git/commits/$ustCommitSha",
                        token,
                        "GET"
                    )
                    if (commitConn.responseCode in 200..299) {
                        val commitJson = JSONObject(commitConn.inputStream.bufferedReader().use { it.readText() })
                        baseTreeSha = commitJson.optJSONObject("tree")?.optString("sha", null)
                    }
                }
            }

            val treeArray = JSONArray()
            val toplam = dosyalar.size
            var yuklenen = 0

            for ((indeks, dosya) in dosyalar.withIndex()) {
                val temizYol = Utils.yoluTemizle(dosya.goreliYol)
                if (temizYol.isBlank()) continue

                val blobRes = blobOlustur(token, kodluSahip, kodluRepo, dosya.base64Icerik)
                val blobSha = blobRes.getOrElse { err ->
                    return@withContext Result.failure(Exception("(${dosya.ad}): ${err.message}"))
                }

                treeArray.put(
                    JSONObject().apply {
                        put("path", temizYol)
                        put("mode", "100644")
                        put("type", "blob")
                        put("sha", blobSha)
                    }
                )
                yuklenen++
                ilerleme(indeks + 1, toplam, temizYol)
            }

            val treeGovde = JSONObject().apply {
                if (!baseTreeSha.isNullOrBlank()) {
                    put("base_tree", baseTreeSha)
                }
                put("tree", treeArray)
            }
            val treeConn = baglantiAc(
                "https://api.github.com/repos/$kodluSahip/$kodluRepo/git/trees",
                token,
                "POST",
                60000
            )
            treeConn.doOutput = true
            treeConn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            OutputStreamWriter(treeConn.outputStream, "UTF-8").use { it.write(treeGovde.toString()) }
            if (treeConn.responseCode !in 200..299) {
                val hata = treeConn.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP ${treeConn.responseCode}"
                return@withContext Result.failure(Exception("Klasör ağacı oluşturulamadı: $hata"))
            }
            val yeniTreeSha = JSONObject(treeConn.inputStream.bufferedReader().use { it.readText() })
                .optString("sha", "")

            val commitGovde = JSONObject().apply {
                put("message", mesaj)
                put("tree", yeniTreeSha)
                if (!ustCommitSha.isNullOrBlank()) {
                    put("parents", JSONArray().put(ustCommitSha))
                }
            }
            val yeniCommitConn = baglantiAc(
                "https://api.github.com/repos/$kodluSahip/$kodluRepo/git/commits",
                token,
                "POST",
                60000
            )
            yeniCommitConn.doOutput = true
            yeniCommitConn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            OutputStreamWriter(yeniCommitConn.outputStream, "UTF-8").use { it.write(commitGovde.toString()) }
            if (yeniCommitConn.responseCode !in 200..299) {
                val hata = yeniCommitConn.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP ${yeniCommitConn.responseCode}"
                return@withContext Result.failure(Exception("Commit oluşturulamadı: $hata"))
            }
            val yeniCommitSha = JSONObject(yeniCommitConn.inputStream.bufferedReader().use { it.readText() })
                .optString("sha", "")

            val refGuncelle = if (!ustCommitSha.isNullOrBlank()) {
                val patchConn = baglantiAc(
                    "https://api.github.com/repos/$kodluSahip/$kodluRepo/git/refs/heads/$kodluDal",
                    token,
                    "PATCH"
                )
                patchConn.doOutput = true
                patchConn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                val govde = JSONObject().apply {
                    put("sha", yeniCommitSha)
                    put("force", true)
                }
                OutputStreamWriter(patchConn.outputStream, "UTF-8").use { it.write(govde.toString()) }
                patchConn
            } else {
                val createRefConn = baglantiAc(
                    "https://api.github.com/repos/$kodluSahip/$kodluRepo/git/refs",
                    token,
                    "POST"
                )
                createRefConn.doOutput = true
                createRefConn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                val govde = JSONObject().apply {
                    put("ref", "refs/heads/$dal")
                    put("sha", yeniCommitSha)
                }
                OutputStreamWriter(createRefConn.outputStream, "UTF-8").use { it.write(govde.toString()) }
                createRefConn
            }

            if (refGuncelle.responseCode in 200..299) {
                Result.success(yuklenen)
            } else {
                val hata = refGuncelle.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP ${refGuncelle.responseCode}"
                Result.failure(Exception("Dal güncellenemedi: $hata"))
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
            val kodluSahip = URLEncoder.encode(sahip.trim(), "UTF-8").replace("+", "%20")
            val kodluRepo = URLEncoder.encode(repoAdi.trim(), "UTF-8").replace("+", "%20")
            val kodluYol = yoluUrlKodla(yol)
            val apiUrl = "https://api.github.com/repos/$kodluSahip/$kodluRepo/contents/$kodluYol"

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
            val kodluSahip = URLEncoder.encode(sahip.trim(), "UTF-8").replace("+", "%20")
            val kodluRepo = URLEncoder.encode(repoAdi.trim(), "UTF-8").replace("+", "%20")
            val conn = baglantiAc(
                "https://api.github.com/repos/$kodluSahip/$kodluRepo/actions/runs?per_page=1",
                token,
                "GET"
            )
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
