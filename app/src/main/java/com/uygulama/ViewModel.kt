package com.uygulama

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val settings = Settings(application)
    private val repo = GitHubRepository()

    var aktifSekme by mutableStateOf(Sekme.ANA_SAYFA)

    var token by mutableStateOf(settings.tokenAl())
    var kullaniciAdi by mutableStateOf(settings.kullaniciAdiAl())
    var varsayilanGizli by mutableStateOf(settings.varsayilanGizliMi())
    var haricKlasorler by mutableStateOf(settings.haricKlasorlerAl())

    var repoAdi by mutableStateOf("")
    var gizliRepoMu by mutableStateOf(settings.varsayilanGizliMi())
    var secilenKlasorUri by mutableStateOf<Uri?>(null)
    var tarananDosyalar by mutableStateOf<List<YerelDosya>>(emptyList())

    var tekGuncellenecekDosya by mutableStateOf<YerelDosya?>(null)
    var hedefDosyaYolu by mutableStateOf("")

    var durumMesaji by mutableStateOf("Hazır")
    var yukleniyorMu by mutableStateOf(false)
    var ilerleme by mutableFloatStateOf(0f)

    var onayPenceresi by mutableStateOf<OnayBilgisi?>(null)

    var depolar by mutableStateOf<List<RepoBilgi>>(emptyList())
    var buildDurumlari by mutableStateOf<Map<String, String>>(emptyMap())
    var depoYukleniyor by mutableStateOf(false)

    init {
        if (token.isNotBlank() && kullaniciAdi.isBlank()) {
            tokenKaydetVeTestEt(token)
        }
    }

    private fun haziraDonPlanla(beklemeMs: Long = 3500L) {
        viewModelScope.launch {
            delay(beklemeMs)
            if (!yukleniyorMu) {
                ilerleme = 0f
                durumMesaji = "Hazır"
            }
        }
    }

    fun tokenKaydetVeTestEt(yeniToken: String) {
        val temizToken = yeniToken.trim()
        token = temizToken
        settings.tokenKaydet(temizToken)

        if (temizToken.isBlank()) {
            kullaniciAdi = ""
            settings.kullaniciAdiKaydet("")
            durumMesaji = "Token temizlendi. Ayarlardan yeni token girebilirsiniz."
            return
        }

        viewModelScope.launch {
            durumMesaji = "GitHub bağlantısı kontrol ediliyor..."
            val sonuc = repo.kullaniciGetir(temizToken)
            sonuc.onSuccess { user: KullaniciBilgi ->
                kullaniciAdi = user.login
                settings.kullaniciAdiKaydet(user.login)
                durumMesaji = "Bağlantı başarılı (${user.login})"
                depolariYenile()
                haziraDonPlanla(3000L)
            }.onFailure { err: Throwable ->
                durumMesaji = "Bağlantı hatası: ${err.message}"
            }
        }
    }

    fun ayarlarıKaydet(gizli: Boolean, haric: String) {
        varsayilanGizli = gizli
        gizliRepoMu = gizli
        haricKlasorler = haric
        settings.varsayilanGizliKaydet(gizli)
        settings.haricKlasorlerKaydet(haric)
        durumMesaji = "Ayarlar kaydedildi."
        haziraDonPlanla(2500L)
    }

    fun klasorSecildi(uri: Uri) {
        secilenKlasorUri = uri
        val ctx = getApplication<Application>()
        val ad = Utils.klasorAdiniAl(ctx, uri)
        if (ad.isNotBlank()) {
            repoAdi = ad
        }
        viewModelScope.launch {
            durumMesaji = "Klasör taranıyor..."
            val haricListe = haricKlasorler.split(",").map { parca -> parca.trim() }.filter { parca -> parca.isNotEmpty() }
            val dosyalar = Utils.klasoruTara(ctx, uri, haricListe)
            tarananDosyalar = dosyalar
            tekGuncellenecekDosya = null
            durumMesaji = "${dosyalar.size} dosya hazır ($repoAdi)"
        }
    }

    fun tekDosyaSecildi(uri: Uri) {
        val ctx = getApplication<Application>()
        val dosya = Utils.tekDosyaOku(ctx, uri)
        if (dosya == null) {
            durumMesaji = "Hata: Seçilen dosya okunamadı."
            return
        }
        tekGuncellenecekDosya = dosya
        val eslesen = tarananDosyalar.find { item -> item.ad == dosya.ad }
        hedefDosyaYolu = eslesen?.goreliYol ?: dosya.ad
        durumMesaji = "Güncellenecek dosya: $hedefDosyaYolu"
        tekDosyaOnayiIste()
    }

    fun topluYuklemeOnayiIste() {
        if (token.isBlank()) {
            durumMesaji = "Uyarı: Önce GitHub Token girin."
            return
        }
        if (repoAdi.isBlank()) {
            durumMesaji = "Uyarı: Repo adı boş olamaz."
            return
        }
        if (tarananDosyalar.isEmpty()) {
            durumMesaji = "Uyarı: Önce proje klasörü seçin."
            return
        }
        onayPenceresi = OnayBilgisi(
            baslik = "GitHub Yükleme Onayı",
            aciklama = "Aşağıdaki proje dosyaları GitHub hesabınıza gönderilecektir. Onaylıyor musunuz?",
            repoAdi = repoAdi.trim(),
            gizliMi = gizliRepoMu,
            dosyaSayisi = tarananDosyalar.size,
            tekDosyaMi = false
        )
    }

    fun tekDosyaOnayiIste() {
        if (token.isBlank()) {
            durumMesaji = "Uyarı: Önce GitHub Token girin."
            return
        }
        if (repoAdi.isBlank()) {
            durumMesaji = "Uyarı: Hedef repo adını yazın veya seçin."
            return
        }
        val dosya = tekGuncellenecekDosya ?: return
        onayPenceresi = OnayBilgisi(
            baslik = "Tek Dosya Güncelleme Onayı",
            aciklama = "'${dosya.ad}' dosyası mevcut reponun üzerine yazılacaktır. Onaylıyor musunuz?",
            repoAdi = repoAdi.trim(),
            gizliMi = gizliRepoMu,
            dosyaSayisi = 1,
            tekDosyaMi = true
        )
    }

    fun onayiKapat() {
        onayPenceresi = null
    }

    fun yuklemeyiBaslat() {
        val onay = onayPenceresi ?: return
        onayPenceresi = null

        viewModelScope.launch {
            yukleniyorMu = true
            ilerleme = 0.02f

            try {
                if (kullaniciAdi.isBlank()) {
                    durumMesaji = "Kullanıcı doğrulanıyor..."
                    val uRes = repo.kullaniciGetir(token)
                    val user = uRes.getOrElse { err: Throwable ->
                        durumMesaji = "Token hatası: ${err.message}"
                        yukleniyorMu = false
                        ilerleme = 0f
                        return@launch
                    }
                    kullaniciAdi = user.login
                    settings.kullaniciAdiKaydet(user.login)
                }

                val temizRepo = onay.repoAdi
                durumMesaji = "Repo hazırlanıyor ($temizRepo)..."
                val repoRes = repo.repoOlusturVeyaGetir(token, temizRepo, onay.gizliMi)
                if (repoRes.isFailure) {
                    durumMesaji = "Repo hatası: ${repoRes.exceptionOrNull()?.message}"
                    yukleniyorMu = false
                    ilerleme = 0f
                    return@launch
                }

                if (onay.tekDosyaMi) {
                    val dosya = tekGuncellenecekDosya ?: return@launch
                    val yol = hedefDosyaYolu.trim().removePrefix("/")
                    ilerleme = 0.5f
                    durumMesaji = "Güncelleniyor: $yol"
                    val guncelleRes = repo.dosyaYukleVeyaGuncelle(
                        token = token,
                        sahip = kullaniciAdi,
                        repoAdi = temizRepo,
                        yol = yol,
                        base64Icerik = dosya.base64Icerik,
                        mesaj = "Düzeltme güncellendi: ${dosya.ad}"
                    )
                    if (guncelleRes.isSuccess) {
                        ilerleme = 1f
                        durumMesaji = "Tamamlandı: $yol güncellendi"
                        tekGuncellenecekDosya = null
                        depolariYenile()
                    } else {
                        ilerleme = 0f
                        durumMesaji = "Güncelleme hatası: ${guncelleRes.exceptionOrNull()?.message}"
                    }
                } else {
                    val liste = tarananDosyalar
                    val toplam = liste.size
                    var basarili = 0

                    for ((index, dosya) in liste.withIndex()) {
                        ilerleme = (index + 1).toFloat() / toplam.toFloat()
                        durumMesaji = "Yükleniyor (${index + 1}/$toplam): ${dosya.ad}"
                        val res = repo.dosyaYukleVeyaGuncelle(
                            token = token,
                            sahip = kullaniciAdi,
                            repoAdi = temizRepo,
                            yol = dosya.goreliYol,
                            base64Icerik = dosya.base64Icerik,
                            mesaj = "Proje dosyası yüklendi: ${dosya.goreliYol}"
                        )
                        if (res.isSuccess) {
                            basarili++
                        } else {
                            durumMesaji = "Hata (${dosya.ad}): ${res.exceptionOrNull()?.message}"
                            yukleniyorMu = false
                            ilerleme = 0f
                            return@launch
                        }
                    }
                    ilerleme = 1f
                    durumMesaji = "Tamamlandı! $basarili/$toplam dosya yüklendi"
                    depolariYenile()
                }
            } catch (e: Exception) {
                ilerleme = 0f
                durumMesaji = "Beklenmeyen hata: ${e.localizedMessage}"
            } finally {
                yukleniyorMu = false
                if (ilerleme >= 1f) {
                    haziraDonPlanla(3500L)
                }
            }
        }
    }

    fun depolariYenile() {
        if (token.isBlank()) return
        viewModelScope.launch {
            depoYukleniyor = true
            val res = repo.depolariListele(token)
            res.onSuccess { liste: List<RepoBilgi> ->
                depolar = liste
                val yeniDurumlar = mutableMapOf<String, String>()
                liste.take(10).forEach { r: RepoBilgi ->
                    if (kullaniciAdi.isNotBlank()) {
                        yeniDurumlar[r.name] = repo.sonBuildDurumu(token, kullaniciAdi, r.name)
                    }
                }
                buildDurumlari = yeniDurumlar
            }
            depoYukleniyor = false
        }
    }
}
