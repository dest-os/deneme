package com.uygulama

enum class Sekme {
    ANA_SAYFA,
    GITHUB,
    AYARLAR,
    HAKKINDA
}

data class YerelDosya(
    val ad: String,
    val goreliYol: String,
    val base64Icerik: String
)

data class OnayBilgisi(
    val baslik: String,
    val aciklama: String,
    val repoAdi: String,
    val gizliMi: Boolean,
    val dosyaSayisi: Int,
    val tekDosyaMi: Boolean
)

data class KullaniciBilgi(
    val login: String,
    val avatarUrl: String = ""
)

data class RepoBilgi(
    val name: String,
    val private: Boolean,
    val htmlUrl: String
)
