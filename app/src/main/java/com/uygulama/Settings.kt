package com.uygulama

import android.content.Context

class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("ares_github_prefs", Context.MODE_PRIVATE)

    private fun tokenTemizle(raw: String): String {
        return raw.replace(Regex("[\\r\\n\\t\\s]+"), "").trim()
    }

    fun tokenAl(): String = tokenTemizle(prefs.getString("token", "") ?: "")
    fun tokenKaydet(token: String) {
        prefs.edit().putString("token", tokenTemizle(token)).apply()
    }

    fun kullaniciAdiAl(): String = prefs.getString("kullanici_adi", "")?.trim() ?: ""
    fun kullaniciAdiKaydet(ad: String) {
        prefs.edit().putString("kullanici_adi", ad.trim()).apply()
    }

    fun varsayilanGizliMi(): Boolean = prefs.getBoolean("varsayilan_gizli", true)
    fun varsayilanGizliKaydet(gizli: Boolean) {
        prefs.edit().putBoolean("varsayilan_gizli", gizli).apply()
    }

    fun haricKlasorlerAl(): String = prefs.getString("haric_klasorler", ".git, .gradle, build, .idea") ?: ".git, .gradle, build, .idea"
    fun haricKlasorlerKaydet(liste: String) {
        prefs.edit().putString("haric_klasorler", liste).apply()
    }
}
