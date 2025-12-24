package com.example.autorent

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.lifecycleScope
import com.example.autorent.auth.AuthManager
import com.example.autorent.data.local.entity.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import android.text.method.PasswordTransformationMethod
import android.view.View

class CreateActivity : AppCompatActivity() {

    private lateinit var nameEt: EditText
    private lateinit var emailEt: EditText
    private lateinit var passEt: EditText
    private lateinit var policyCb: CheckBox
    private lateinit var createBtn: Button

    // глаз
    private var togglePasswordContainer: View? = null
    private var togglePasswordIcon: ImageView? = null
    private var isPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_create)

        // edge-to-edge
        val root = findViewById<View>(R.id.cal_ic)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, ins ->
            val sb = ins.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(sb.left, sb.top, sb.right, sb.bottom)
            ins
        }

        // IDs
        nameEt    = findViewById(R.id.name_imp)
        emailEt   = findViewById(R.id.email_imp2)
        passEt    = findViewById(R.id.passsw_imp3)
        policyCb  = findViewById(R.id.policy_cb)
        createBtn = findViewById(R.id.create_btn)

        // глаз
        togglePasswordContainer = findViewById(R.id.btnTogglePassword)
        togglePasswordIcon      = findViewById(R.id.ivTogglePassword)

        // по умолчанию пароль скрыт
        passEt.transformationMethod = PasswordTransformationMethod.getInstance()
        passEt.setSelection(passEt.text?.length ?: 0)
        togglePasswordIcon?.setImageResource(R.drawable.ic_hide)

        togglePasswordContainer?.setOnClickListener {
            togglePasswordVisibility()
        }

        // очищаем ошибки при вводе
        nameEt.addTextChangedListener  { nameEt.error = null }
        emailEt.addTextChangedListener { emailEt.error = null }
        passEt.addTextChangedListener  { passEt.error = null }

        // кнопка "Create account"
        createBtn.setOnClickListener {
            if (validateForm()) createAccount()
        }

        // Done на клавиатуре = создать
        passEt.setOnEditorActionListener { _, id, _ ->
            if (id == EditorInfo.IME_ACTION_DONE) {
                createBtn.performClick()
                true
            } else false
        }
    }

    private fun togglePasswordVisibility() {
        val selection = passEt.text?.length ?: 0
        isPasswordVisible = !isPasswordVisible

        if (isPasswordVisible) {
            passEt.transformationMethod = null
            togglePasswordIcon?.setImageResource(R.drawable.ic_show)
        } else {
            passEt.transformationMethod = PasswordTransformationMethod.getInstance()
            togglePasswordIcon?.setImageResource(R.drawable.ic_hide)
        }
        passEt.setSelection(selection)
    }

    /** Валидация формы */
    private fun validateForm(): Boolean {
        val name  = nameEt.text.toString().trim()
        val email = emailEt.text.toString().trim()
        val pass  = passEt.text.toString()
        val passTrimmed = pass.trim()
        var ok = true

        if (name.isEmpty()) {
            nameEt.error = "Name is required"
            nameEt.requestFocus(); ok = false
        }

        if (email.isEmpty()) {
            emailEt.error = "Email is required"
            if (ok) emailEt.requestFocus(); ok = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEt.error = "Invalid email"
            if (ok) emailEt.requestFocus(); ok = false
        }

        // запрещаем пустой/из одних пробелов пароль
        if (passTrimmed.isEmpty()) {
            passEt.error = "Password cannot be empty or spaces only"
            if (ok) passEt.requestFocus(); ok = false
        } else if (pass.length < 6) {
            // длина в целом (может смешивать буквы/цифры/пробелы, но не только пробелы)
            passEt.error = "Min 6 characters"
            if (ok) passEt.requestFocus(); ok = false
        }

        if (!policyCb.isChecked) {
            Toast.makeText(this, "Please accept the Privacy Policy", Toast.LENGTH_SHORT).show()
            ok = false
        }

        return ok
    }

    /** Создание пользователя и переход на главный экран */
    private fun createAccount() {
        val name  = nameEt.text.toString().trim()
        val email = emailEt.text.toString().trim()
        val pass  = passEt.text.toString()

        createBtn.isEnabled = false

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val db = (application as AutoRentApp).db
                val userDao = db.userDao()

                // Проверка на уникальный email
                val exists = userDao.findByEmail(email)
                if (exists != null) {
                    withContext(Dispatchers.Main) {
                        emailEt.error = "This email is already registered"
                        emailEt.requestFocus()
                        createBtn.isEnabled = true
                    }
                    return@launch
                }

                // Создаём пользователя с SHA-256 пароля
                val newUser = User(
                    name = name,
                    email = email,
                    passwordHash = sha256(pass)
                )
                val newId = userDao.insert(newUser)

                withContext(Dispatchers.Main) {
                    // логиним сразу
                    AuthManager.login(
                        this@CreateActivity,
                        newId,
                        name,
                        email
                    )

                    Toast.makeText(
                        this@CreateActivity,
                        "Account created",
                        Toast.LENGTH_SHORT
                    ).show()

                    goToMain()
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CreateActivity,
                        "Error: ${e.localizedMessage}",
                        Toast.LENGTH_LONG
                    ).show()
                    createBtn.isEnabled = true
                }
            }
        }
    }

    /** Переход на главную */
    private fun goToMain() {
        val intent = Intent(this, MainPageActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        startActivity(intent)
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        finish()
    }

    /** SHA-256 */
    private fun sha256(text: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(text.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
