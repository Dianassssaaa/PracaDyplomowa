package com.example.autorent.auth

import android.content.Context
import android.content.SharedPreferences

object AuthManager {
    private const val PREFS = "auth"

    private const val KEY_USER_ID = "user_id"
    private const val KEY_USER_NAME = "user_name"
    private const val KEY_USER_EMAIL = "user_email"

    @Volatile
    private var inited = false
    private lateinit var prefs: SharedPreferences

    fun init(ctx: Context) {
        if (!inited) {
            prefs = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            inited = true
        }
    }

    private fun ensure(ctx: Context) {
        if (!inited) init(ctx)
    }

    /**
     * Старый вариант login, который уже используется в проекте.
     * Логику не ломаем: записываем user_id и очищаем имя/почту,
     * чтобы не оставались данные от предыдущего пользователя.
     */
    fun login(ctx: Context, userId: Long) {
        ensure(ctx)
        prefs.edit()
            .putLong(KEY_USER_ID, userId)
            .remove(KEY_USER_NAME)
            .remove(KEY_USER_EMAIL)
            .apply()
    }

    /**
     * Новый перегруженный login: сразу сохраняем id + имя + email.
     * Этот вариант можно использовать после логина/регистрации.
     */
    fun login(ctx: Context, userId: Long, name: String?, email: String?) {
        ensure(ctx)
        prefs.edit()
            .putLong(KEY_USER_ID, userId)
            .putString(KEY_USER_NAME, name)
            .putString(KEY_USER_EMAIL, email)
            .apply()
    }

    fun logout(ctx: Context) {
        ensure(ctx)
        // Полный выход — чистим всё
        prefs.edit().clear().apply()
    }

    fun currentUserId(ctx: Context): Long? {
        ensure(ctx)
        val v = prefs.getLong(KEY_USER_ID, -1L)
        return if (v > 0) v else null
    }

    fun currentUserName(ctx: Context): String? {
        ensure(ctx)
        return prefs.getString(KEY_USER_NAME, null)
    }

    fun currentUserEmail(ctx: Context): String? {
        ensure(ctx)
        return prefs.getString(KEY_USER_EMAIL, null)
    }

    fun isLoggedIn(ctx: Context): Boolean = currentUserId(ctx) != null
}
