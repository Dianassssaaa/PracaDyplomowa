package com.example.autorent

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton

class StartActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Рисуем контент под статус-баром (чтобы картинка была прямо от верха экрана)
        enableEdgeToEdge()
        setContentView(R.layout.activity_start)

        // Не добавляем паддинг сверху, только слева/справа/снизу
        val root = findViewById<View>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val sb = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(sb.left, 0, sb.right, sb.bottom)
            insets
        }

        // Статус-бар прозрачный, чтобы сверху была видна картинка
        window.statusBarColor = Color.TRANSPARENT
        // Навигейшн-бар под общий светлый фон
        window.navigationBarColor = ContextCompat.getColor(this, R.color.app_bg)

        // 🔹 Переход на LogIn — плавный fade
        findViewById<MaterialButton>(R.id.btnLogin).setOnClickListener {
            startActivity(Intent(this, LogInActivity::class.java))
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        // 🔹 Кликабельная часть "Create one"
        val tv = findViewById<TextView>(R.id.tvCreateAccount)
        val fullText = tv.text.toString()
        val clickablePart = "Create one"

        val start = fullText.indexOf(clickablePart)
        if (start >= 0) {
            val end = start + clickablePart.length
            val span = SpannableString(fullText)

            val clickSpan = object : ClickableSpan() {
                override fun onClick(widget: View) {
                    startActivity(Intent(this@StartActivity, CreateActivity::class.java))
                    overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
                }

                override fun updateDrawState(ds: TextPaint) {
                    super.updateDrawState(ds)
                    ds.isUnderlineText = true
                    ds.color = ContextCompat.getColor(
                        this@StartActivity,
                        R.color.slider_track_active   // твой голубой акцент
                    )
                }
            }

            span.setSpan(clickSpan, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            tv.text = span
            tv.movementMethod = LinkMovementMethod.getInstance()
            tv.highlightColor = Color.TRANSPARENT
        }
    }

    // 🔹 Когда закрываем стартовый экран — тоже плавный fade
    override fun finish() {
        super.finish()
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
    }
}
