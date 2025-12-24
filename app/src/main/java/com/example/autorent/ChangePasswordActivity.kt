package com.example.autorent

import android.content.Intent
import android.os.Bundle
import android.text.method.PasswordTransformationMethod
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.autorent.auth.AuthManager
import com.example.autorent.data.local.db.AppDatabase
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest

class ChangePasswordActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etNewPassword: EditText
    private lateinit var etRepeatPassword: EditText
    private lateinit var btnChangePassword: MaterialButton

    // Глазики + зоны клика
    private lateinit var btnToggleNewPassword: View
    private lateinit var btnToggleRepeatPassword: View
    private lateinit var ivToggleNewPassword: ImageView
    private lateinit var ivToggleRepeatPassword: ImageView

    private var isNewPasswordVisible = false
    private var isRepeatPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_change_password)

        etEmail = findViewById(R.id.etEmail)
        etNewPassword = findViewById(R.id.etNewPassword)
        etRepeatPassword = findViewById(R.id.etRepeatPassword)
        btnChangePassword = findViewById(R.id.btnChangePassword)

        btnToggleNewPassword = findViewById(R.id.btnToggleNewPassword)
        btnToggleRepeatPassword = findViewById(R.id.btnToggleRepeatPassword)
        ivToggleNewPassword = findViewById(R.id.ivToggleNewPassword)
        ivToggleRepeatPassword = findViewById(R.id.ivToggleRepeatPassword)

        // По умолчанию пароль скрыт
        etNewPassword.transformationMethod = PasswordTransformationMethod.getInstance()
        etRepeatPassword.transformationMethod = PasswordTransformationMethod.getInstance()

        btnToggleNewPassword.setOnClickListener { toggleNewPasswordVisibility() }
        btnToggleRepeatPassword.setOnClickListener { toggleRepeatPasswordVisibility() }

        btnChangePassword.setOnClickListener {
            onChangePasswordClicked()
        }
    }

    /** Переключение видимости нового пароля */
    private fun toggleNewPasswordVisibility() {
        isNewPasswordVisible = !isNewPasswordVisible
        if (isNewPasswordVisible) {
            etNewPassword.transformationMethod = null
            ivToggleNewPassword.setImageResource(R.drawable.ic_show)
        } else {
            etNewPassword.transformationMethod = PasswordTransformationMethod.getInstance()
            ivToggleNewPassword.setImageResource(R.drawable.ic_hide)
        }
        etNewPassword.setSelection(etNewPassword.text?.length ?: 0)
    }

    /** Переключение видимости повторного пароля */
    private fun toggleRepeatPasswordVisibility() {
        isRepeatPasswordVisible = !isRepeatPasswordVisible
        if (isRepeatPasswordVisible) {
            etRepeatPassword.transformationMethod = null
            ivToggleRepeatPassword.setImageResource(R.drawable.ic_show)
        } else {
            etRepeatPassword.transformationMethod = PasswordTransformationMethod.getInstance()
            ivToggleRepeatPassword.setImageResource(R.drawable.ic_hide)
        }
        etRepeatPassword.setSelection(etRepeatPassword.text?.length ?: 0)
    }

    private fun onChangePasswordClicked() {
        val email = etEmail.text.toString().trim()
        val pass1 = etNewPassword.text.toString()
        val pass2 = etRepeatPassword.text.toString()

        // Простая валидация
        if (email.isEmpty()) {
            etEmail.error = "Enter email"
            etEmail.requestFocus()
            return
        }

        // Не допускаем пароль только из пробелов
        if (pass1.trim().isEmpty()) {
            etNewPassword.error = "Password cannot be empty or spaces only"
            etNewPassword.requestFocus()
            return
        }

        if (pass1.length < 6) {
            etNewPassword.error = "Minimum 6 characters"
            etNewPassword.requestFocus()
            return
        }

        if (pass2.trim().isEmpty()) {
            etRepeatPassword.error = "Repeat the password"
            etRepeatPassword.requestFocus()
            return
        }

        if (pass1 != pass2) {
            etRepeatPassword.error = "Passwords do not match"
            etRepeatPassword.requestFocus()
            return
        }

        btnChangePassword.isEnabled = false

        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.get(applicationContext)
            val userDao = db.userDao()
            val user = userDao.getByEmail(email)

            if (user == null) {
                withContext(Dispatchers.Main) {
                    etEmail.error = "User not found"
                    Toast.makeText(
                        this@ChangePasswordActivity,
                        "No user with this email",
                        Toast.LENGTH_SHORT
                    ).show()
                    btnChangePassword.isEnabled = true
                }
                return@launch
            }

            // Обновляем пароль: храним SHA-256, как и в логине/регистрации
            val newHash = sha256(pass1)
            val updatedUser = user.copy(passwordHash = newHash)
            userDao.update(updatedUser)

            withContext(Dispatchers.Main) {
                // Разлогиниваем пользователя (если есть такой метод)
                try {
                    AuthManager.logout(this@ChangePasswordActivity)
                } catch (_: Throwable) {
                    // если logout не реализован, просто игнорируем
                }

                Toast.makeText(
                    this@ChangePasswordActivity,
                    "Password changed. Please log in again.",
                    Toast.LENGTH_SHORT
                ).show()

                // Отправляем на экран логина, чтобы пользователь зашёл с новым паролем
                val intent = Intent(this@ChangePasswordActivity, LogInActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
                finish()
            }
        }
    }

    /** Та же SHA-256, что и в LogInActivity / CreateActivity */
    private fun sha256(text: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(text.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
