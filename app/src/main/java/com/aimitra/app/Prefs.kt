package com.aimitra.app

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("aimitra", Context.MODE_PRIVATE)

    fun key(c: Context): String = sp(c).getString("key", "") ?: ""

    fun model(c: Context): String {
        val m = sp(c).getString("model", "") ?: ""
        return if (m.isBlank()) "gemini-2.5-flash" else m
    }

    fun save(c: Context, key: String, model: String) {
        sp(c).edit().putString("key", key.trim()).putString("model", model.trim()).apply()
    }
}
