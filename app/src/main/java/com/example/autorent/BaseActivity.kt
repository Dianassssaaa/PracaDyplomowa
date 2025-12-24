package com.example.autorent

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

open class BaseActivity : AppCompatActivity() {

    override fun startActivity(intent: Intent?) {
        super.startActivity(intent)
        // плавный переход между экранами
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
    }

    override fun finish() {
        super.finish()
        // плавный выход с экрана
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
    }
}
