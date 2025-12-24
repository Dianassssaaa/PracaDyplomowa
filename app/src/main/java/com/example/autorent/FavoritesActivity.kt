package com.example.autorent

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.autorent.auth.AuthManager
import com.example.autorent.data.local.db.AppDatabase
import com.example.autorent.data.local.entity.Car
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class FavoritesActivity : AppCompatActivity() {

    private lateinit var adapter: CarListAdapter
    private lateinit var rvFavorites: RecyclerView
    private lateinit var tvEmpty: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_favorites)

        rvFavorites = findViewById(R.id.rvFavorites)
        tvEmpty = findViewById(R.id.tvEmptyFavorites)

        val userId = AuthManager.currentUserId(this)
        if (userId == null) {
            Toast.makeText(this, "Please log in to see Favorites", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val db = AppDatabase.get(applicationContext)
        val favoriteDao = db.favoriteDao()

        // ---- Recycler с любимыми машинами ----
        adapter = CarListAdapter(
            onCarClick = { car: Car ->
                // открыть экран с деталями машины
                CarInfoActivity.start(this, car.id)
            },
            onFavClick = { car: Car ->
                // На экране избранного клик по сердцу = УДАЛИТЬ из избранного для текущего пользователя
                lifecycleScope.launch(Dispatchers.IO) {
                    favoriteDao.removeFavorite(userId, car.id)
                    // список сам обновится через observeFavoriteCars
                }
            }
        )

        rvFavorites.layoutManager = LinearLayoutManager(this)
        rvFavorites.adapter = adapter
        rvFavorites.setHasFixedSize(false)

        // наблюдаем избранные МАШИНЫ ТЕКУЩЕГО ПОЛЬЗОВАТЕЛЯ
        lifecycleScope.launch {
            favoriteDao.observeFavoriteCars(userId).collectLatest { list ->
                // принудительно помечаем их как isFavorite = true для адаптера
                val uiList = list.map { car -> car.copy(isFavorite = true) }

                adapter.submitList(uiList)

                val isEmpty = uiList.isEmpty()
                tvEmpty.visibility = if (isEmpty) View.VISIBLE else View.GONE
                rvFavorites.visibility = if (isEmpty) View.GONE else View.VISIBLE
            }
        }

        setupBottomNav()
    }

    private fun setupBottomNav() {
        // Home → главная
        findViewById<View>(R.id.navHome).setOnClickListener {
            startActivity(
                Intent(this, MainPageActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        // Search
        findViewById<View>(R.id.navCars).setOnClickListener {
            startActivity(
                Intent(this, SearchActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            )
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        // Favorites – мы уже здесь
        findViewById<View>(R.id.navFavorites).setOnClickListener {
            // no-op
        }

        // Rentals / Bookings – экран текущей/последней брони
        findViewById<View>(R.id.navRentals).setOnClickListener {
            BookingActivity.startFromMenu(this)
        }

        // Account
        findViewById<View>(R.id.navAccount).setOnClickListener {
            startActivity(
                Intent(this, AccountActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            )
            overridePendingTransition(0, 0)
        }
    }
}
