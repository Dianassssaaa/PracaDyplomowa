package com.example.autorent

import android.content.Intent
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.method.PasswordTransformationMethod
import android.text.style.ForegroundColorSpan
import android.text.style.UnderlineSpan
import android.util.Patterns
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.lifecycleScope
import com.example.autorent.auth.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest

class LogInActivity : AppCompatActivity() {

    private lateinit var emailEt: EditText
    private lateinit var passEt: EditText
    private lateinit var loginBtn: Button
    private lateinit var linkTv: TextView

    // элементы для глаза
    private lateinit var togglePasswordContainer: View
    private lateinit var togglePasswordIcon: ImageView
    private var isPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_log_in)

        val root = findViewById<View>(R.id.cal_ic)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val sb = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(sb.left, sb.top, sb.right, sb.bottom)
            insets
        }

        // Инициализируем AuthManager
        AuthManager.init(this)

        // -------- IDs ----------
        emailEt  = findViewById(R.id.email_imp)
        passEt   = findViewById(R.id.passw_imp2)
        loginBtn = findViewById(R.id.LogIn_2)
        linkTv   = findViewById(R.id.link_create_from_login)

        // контейнер и иконка глаза (из layout’а)
        togglePasswordContainer = findViewById(R.id.btnTogglePassword)
        togglePasswordIcon      = findViewById(R.id.ivTogglePassword)

        // по умолчанию пароль скрыт
        passEt.transformationMethod = PasswordTransformationMethod.getInstance()
        passEt.setSelection(passEt.text?.length ?: 0)
        togglePasswordIcon.setImageResource(R.drawable.ic_hide)

        // обработчик клика по большой зоне с глазом
        togglePasswordContainer.setOnClickListener {
            val selection = passEt.text?.length ?: 0
            isPasswordVisible = !isPasswordVisible

            if (isPasswordVisible) {
                passEt.transformationMethod = null              // показать
                togglePasswordIcon.setImageResource(R.drawable.ic_show)
            } else {
                passEt.transformationMethod =
                    PasswordTransformationMethod.getInstance()  // скрыть
                togglePasswordIcon.setImageResource(R.drawable.ic_hide)
            }
            passEt.setSelection(selection)
        }

        // Убираем ошибки при вводе
        emailEt.addTextChangedListener { emailEt.error = null }
        passEt.addTextChangedListener  { passEt.error = null }

        // Кликабельная "Create one"
        makeCreateOneLink(linkTv)

        // Кнопка "Log in"
        loginBtn.setOnClickListener {
            if (validateLogin()) doLogin()
        }

        // Нажатие Done на клавиатуре
        passEt.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                loginBtn.performClick(); true
            } else false
        }
    }

    /** Проверка перед логином */
    private fun validateLogin(): Boolean {
        val email = emailEt.text.toString().trim()
        val pass  = passEt.text.toString()
        var ok = true

        if (email.isEmpty()) {
            emailEt.error = "Email is required"
            emailEt.requestFocus(); ok = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEt.error = "Invalid email"
            emailEt.requestFocus(); ok = false
        }

        if (pass.isEmpty()) {
            passEt.error = "Password is required"
            if (ok) passEt.requestFocus(); ok = false
        }

        return ok
    }

    /** Поиск пользователя + логин */
    private fun doLogin() {
        val email = emailEt.text.toString().trim()
        val pass  = passEt.text.toString()

        loginBtn.isEnabled = false

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val app = application as AutoRentApp
                val user = app.db.userDao().findByEmail(email)

                if (user == null) {
                    withContext(Dispatchers.Main) {
                        emailEt.error = "User not found"
                        emailEt.requestFocus()
                        loginBtn.isEnabled = true
                    }
                    return@launch
                }

                // Сравнение с SHA-256
                val ok = (user.passwordHash == sha256(pass))

                withContext(Dispatchers.Main) {
                    if (ok) {
                        AuthManager.login(
                            this@LogInActivity,
                            user.id,
                            user.name,
                            user.email
                        )

                        Toast.makeText(
                            this@LogInActivity,
                            "Logged in",
                            Toast.LENGTH_SHORT
                        ).show()
                        goToMain()
                    } else {
                        passEt.error = "Wrong password"
                        passEt.requestFocus()
                        loginBtn.isEnabled = true
                    }
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@LogInActivity,
                        "Error: ${e.localizedMessage}",
                        Toast.LENGTH_LONG
                    ).show()
                    loginBtn.isEnabled = true
                }
            }
        }
    }

    /** Плавный переход на главную */
    private fun goToMain() {
        val intent = Intent(this, MainPageActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        startActivity(intent)
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        finish()
    }

    /** Оформляем и подключаем ссылку "Create one" */
    private fun makeCreateOneLink(tv: TextView) {
        val full = tv.text.toString()
        val part = "Create one"
        val start = full.indexOf(part)

        if (start >= 0) {
            val end = start + part.length
            val span = SpannableString(full)

            // подчёркивание и синий цвет только на "Create one"
            span.setSpan(
                UnderlineSpan(),
                start,
                end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            span.setSpan(
                ForegroundColorSpan(
                    ContextCompat.getColor(this, R.color.blue)
                ),
                start,
                end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )

            tv.text = span
        }

        // клик по ВСЕМУ TextView ведёт на CreateActivity
        tv.isClickable = true
        tv.setOnClickListener {
            startActivity(Intent(this@LogInActivity, CreateActivity::class.java))
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }
    }

    /** SHA-256 */
    private fun sha256(text: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(text.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
