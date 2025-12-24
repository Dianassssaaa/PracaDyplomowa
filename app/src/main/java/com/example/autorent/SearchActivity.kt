package com.example.autorent

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.autorent.auth.AuthManager
import com.example.autorent.data.local.db.AppDatabase
import com.example.autorent.data.local.entity.Car
import com.example.autorent.data.local.entity.Favorite
import com.example.autorent.ui.showAutoRentToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class SearchActivity : AppCompatActivity() {

    private lateinit var adapter: CarListAdapter
    private var searchJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)

        setupBottomNav()
        setupSearch()
    }

    private fun setupSearch() {
        val etSearch = findViewById<EditText>(R.id.etSearch)
        val rv = findViewById<RecyclerView>(R.id.rvSearchResults)
        val tvEmpty = findViewById<TextView>(R.id.tvEmptySearch)

        val db = AppDatabase.get(applicationContext)
        val carDao = db.carDao()
        val favoriteDao = db.favoriteDao()
        val userId = AuthManager.currentUserId(this)

        // ---- адаптер: карточка + лайк ----
        adapter = CarListAdapter(
            onCarClick = { car: Car ->
                // открыть экран деталей машины
                CarInfoActivity.start(this, car.id)
            },
            onFavClick = { car: Car ->
                // клик по сердцу — работаем с таблицей favorites per-user
                val uid = userId
                if (uid == null) {
                    showAutoRentToast("Please log in to use Favorites")
                } else {
                    lifecycleScope.launch(Dispatchers.IO) {
                        if (car.isFavorite) {
                            // уже в избранном → удалить
                            favoriteDao.removeFavorite(uid, car.id)
                        } else {
                            // добавить в избранное
                            favoriteDao.insert(
                                Favorite(
                                    userId = uid,
                                    carId = car.id
                                )
                            )
                        }
                        // UI сам обновится, потому что ниже мы слушаем observeFavoriteCars(...)
                    }
                }
            }
        )

        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter
        rv.setHasFixedSize(false)

        tvEmpty.visibility = View.VISIBLE
        tvEmpty.text = "Type something to search"
        rv.visibility = View.GONE

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim().orEmpty()

                // отменяем прошлый поиск
                searchJob?.cancel()

                if (query.isBlank()) {
                    adapter.submitList(emptyList())
                    tvEmpty.visibility = View.VISIBLE
                    tvEmpty.text = "Type something to search"
                    rv.visibility = View.GONE
                    return
                }

                rv.visibility = View.VISIBLE

                // новый поиск
                searchJob = lifecycleScope.launch {
                    if (userId == null) {
                        // пользователь не залогинен — просто поиск без учёта избранного
                        carDao.searchByName(query).collectLatest { cars ->
                            val uiList = cars.map { car ->
                                car.copy(isFavorite = false)
                            }
                            adapter.submitList(uiList)

                            val empty = uiList.isEmpty()
                            tvEmpty.visibility = if (empty) View.VISIBLE else View.GONE
                            if (empty) tvEmpty.text = "No cars found"
                        }
                    } else {
                        // залогинен — комбинируем поиск + список избранного пользователя
                        combine(
                            carDao.searchByName(query),
                            favoriteDao.observeFavoriteCars(userId)
                        ) { cars, favCars ->
                            val favIds = favCars.map { it.id }.toSet()
                            cars.map { car ->
                                car.copy(isFavorite = car.id in favIds)
                            }
                        }.collectLatest { uiList ->
                            adapter.submitList(uiList)

                            val empty = uiList.isEmpty()
                            tvEmpty.visibility = if (empty) View.VISIBLE else View.GONE
                            if (empty) tvEmpty.text = "No cars found"
                        }
                    }
                }
            }

            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) { /* no-op */ }

            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) { /* no-op */ }
        })
    }

    // ---------- нижнее меню как на других экранах ----------
    private fun setupBottomNav() {
        // Home → главная
        findViewById<View>(R.id.navHome).setOnClickListener {
            startActivity(
                Intent(this, MainPageActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        // Search – мы уже здесь
        findViewById<View>(R.id.navCars).setOnClickListener {
            // no-op
        }

        // Favorites
        findViewById<View>(R.id.navFavorites).setOnClickListener {
            startActivity(
                Intent(this, FavoritesActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            )
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        // Rentals / Bookings – история бронирований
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
