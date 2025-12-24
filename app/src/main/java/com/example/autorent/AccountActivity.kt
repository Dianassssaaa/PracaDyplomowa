package com.example.autorent

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.autorent.auth.AuthManager
import com.example.autorent.data.local.db.AppDatabase
import com.example.autorent.ui.showAutoRentToast
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AccountActivity : AppCompatActivity() {

    private lateinit var tvGreetingName: TextView
    private lateinit var tvUserName: TextView
    private lateinit var tvUserEmail: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_account)

        tvGreetingName = findViewById(R.id.tvGreetingName)
        tvUserName = findViewById(R.id.tvUserName)
        tvUserEmail = findViewById(R.id.tvUserEmail)

        // Читаем данные из AuthManager
        val name = AuthManager.currentUserName(this) ?: "User"
        val email = AuthManager.currentUserEmail(this) ?: ""

        tvGreetingName.text = name
        tvUserName.text = name
        tvUserEmail.text = email

        // Edit name
        findViewById<View>(R.id.btnEditName).setOnClickListener {
            showEditNameDialog()
        }

        // Открыть экран смены пароля
        findViewById<View>(R.id.rowChangePassword).setOnClickListener {
            startActivity(Intent(this, ChangePasswordActivity::class.java))
        }

        // Полный logout -> чистим сессию и открываем ChangePasswordActivity
        findViewById<View>(R.id.rowLogout).setOnClickListener {
            AuthManager.logout(this)

            val intent = Intent(this, ChangePasswordActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }

        // Открываем историю бронирований (отдельный экран)
        findViewById<View>(R.id.btnOpenBookings).setOnClickListener {
            startActivity(Intent(this, BookingHistoryActivity::class.java))
        }

        setupBottomNav()
    }

    // --------------------------------------------------------------------
    // Красивый кастомный диалог редактирования имени
    // --------------------------------------------------------------------
    private fun showEditNameDialog() {
        val currentName = AuthManager.currentUserName(this) ?: ""
        val email = AuthManager.currentUserEmail(this)

        if (email.isNullOrBlank()) {
            showAutoRentToast("No user email")
            return
        }

        val dialogView = LayoutInflater.from(this)
            .inflate(R.layout.dialog_edit_name, null, false)

        val tilName = dialogView.findViewById<TextInputLayout>(R.id.tilName)
        val etName = dialogView.findViewById<TextInputEditText>(R.id.etName)
        val btnCancel = dialogView.findViewById<MaterialButton>(R.id.btnCancel)
        val btnSave = dialogView.findViewById<MaterialButton>(R.id.btnSave)

        etName.setText(currentName)
        etName.setSelection(currentName.length)

        val dialog = MaterialAlertDialogBuilder(this)
            .setView(dialogView)
            .setCancelable(true)
            .create()

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnSave.setOnClickListener {
            val newName = etName.text?.toString()?.trim().orEmpty()
            if (newName.isEmpty()) {
                tilName.error = "Name cannot be empty"
                return@setOnClickListener
            } else {
                tilName.error = null
            }

            updateUserName(email, newName)
            dialog.dismiss()
        }

        dialog.show()

        // Прозрачный фон окна, чтобы был виден наш белый bg_dialog_autorent
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
    }

    // --------------------------------------------------------------------
    // Обновление имени пользователя в БД и UI
    // --------------------------------------------------------------------
    private fun updateUserName(email: String, newName: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.get(applicationContext)
            val userDao = db.userDao()
            val user = userDao.getByEmail(email)

            if (user != null) {
                val updated = user.copy(name = newName)
                userDao.update(updated)

                withContext(Dispatchers.Main) {
                    // Обновляем AuthManager, чтобы имя везде было актуальным
                    AuthManager.login(
                        this@AccountActivity,
                        updated.id,
                        updated.name,
                        updated.email
                    )

                    tvGreetingName.text = newName
                    tvUserName.text = newName

                    showAutoRentToast("Name updated")
                }
            } else {
                withContext(Dispatchers.Main) {
                    showAutoRentToast("User not found")
                }
            }
        }
    }

    // --------------------------------------------------------------------
    // Нижнее меню
    // --------------------------------------------------------------------
    private fun setupBottomNav() {
        // Home
        findViewById<View>(R.id.navHome).setOnClickListener {
            startActivity(
                Intent(this, MainPageActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        // Search
        findViewById<View>(R.id.navCars).setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        // Favorites
        findViewById<View>(R.id.navFavorites).setOnClickListener {
            startActivity(Intent(this, FavoritesActivity::class.java))
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        // Rentals
        findViewById<View>(R.id.navRentals).setOnClickListener {
            startActivity(Intent(this, BookingActivity::class.java))
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        // Account — мы уже здесь
        findViewById<View>(R.id.navAccount).setOnClickListener { /* no-op */ }
    }
}
