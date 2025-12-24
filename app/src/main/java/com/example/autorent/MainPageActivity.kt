package com.example.autorent

import android.content.Intent
import android.os.Bundle
import android.view.View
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class MainPageActivity : AppCompatActivity() {

    // используем тот же адаптер, что и на экранах категорий
    private lateinit var popularAdapter: CategoryCarsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main_page)

        // активная вкладка – Home
        setupBottomNav(activeTabId = R.id.navHome)

        setupCategoryChips()
        setupPopularBlock()
    }

    // ---------- нижняя панель (иконки) ----------
    private fun setupBottomNav(activeTabId: Int) {
        // Home
        findViewById<View?>(R.id.navHome)?.setOnClickListener {
            // уже здесь – ничего не делаем
        }

        // Search
        findViewById<View?>(R.id.navCars)?.setOnClickListener {
            if (activeTabId != R.id.navCars) {
                startActivity(
                    Intent(this, SearchActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                )
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
            }
        }

        // Favorites
        findViewById<View?>(R.id.navFavorites)?.setOnClickListener {
            if (activeTabId != R.id.navFavorites) {
                startActivity(
                    Intent(this, FavoritesActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                )
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
            }
        }

        // Bookings (Rentals)
        findViewById<View?>(R.id.navRentals)?.setOnClickListener {
            if (activeTabId != R.id.navRentals) {
                BookingActivity.startFromMenu(this)
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
            }
        }

        // Account
        findViewById<View?>(R.id.navAccount)?.setOnClickListener {
            if (activeTabId != R.id.navAccount) {
                startActivity(
                    Intent(this, AccountActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                )
                overridePendingTransition(0, 0)
            }
        }
    }

    // ---------- клики по категориям (чипы сверху) ----------
    private fun setupCategoryChips() {
        findViewById<View>(R.id.chipAll).setOnClickListener {
            openCategory(CategoryCarsActivity.CAT_ALL)
        }
        findViewById<View>(R.id.chipEconomy).setOnClickListener {
            openCategory(CategoryCarsActivity.CAT_ECONOMY)
        }
        findViewById<View>(R.id.chipSedan).setOnClickListener {
            openCategory(CategoryCarsActivity.CAT_SEDAN)
        }
        findViewById<View>(R.id.chipCrossover).setOnClickListener {
            openCategory(CategoryCarsActivity.CAT_CROSSOVER)
        }
        findViewById<View>(R.id.chipPremium).setOnClickListener {
            openCategory(CategoryCarsActivity.CAT_PREMIUM)
        }
        findViewById<View>(R.id.chipSport).setOnClickListener {
            openCategory(CategoryCarsActivity.CAT_SPORT)
        }
    }

    // ---------- блок "Popular cars" c per-user лайками ----------
    private fun setupPopularBlock() {
        val rvPopular: RecyclerView = findViewById(R.id.rvPopular)

        val db = AppDatabase.get(applicationContext)
        val carDao = db.carDao()
        val favoriteDao = db.favoriteDao()
        val userId = AuthManager.currentUserId(this)

        popularAdapter = CategoryCarsAdapter(
            onItemClick = { car: Car ->
                CarInfoActivity.start(this, car.id)
            },
            onFavClick = { car: Car ->
                val uid = userId
                if (uid == null) {
                    showAutoRentToast("Please log in to use Favorites")
                } else {
                    lifecycleScope.launch(Dispatchers.IO) {
                        val isFav = favoriteDao.isFavorite(uid, car.id)
                        if (isFav) {
                            favoriteDao.removeFavorite(uid, car.id)
                        } else {
                            favoriteDao.insert(Favorite(uid, car.id))
                        }
                        // список популярного сам обновится через combine ниже
                    }
                }
            }
        )

        rvPopular.layoutManager = LinearLayoutManager(this)
        rvPopular.adapter = popularAdapter
        rvPopular.setHasFixedSize(false)

        lifecycleScope.launch {
            if (userId == null) {
                // не залогинен – просто показываем список, сердечки пустые
                carDao.observePopular(limit = 3).collectLatest { list ->
                    val uiList = list.map { it.copy(isFavorite = false) }
                    popularAdapter.submitList(uiList)
                }
            } else {
                // залогинен – комбинируем популярные + избранные этого пользователя
                combine(
                    carDao.observePopular(limit = 3),
                    favoriteDao.observeFavoriteCars(userId)
                ) { popularCars, favoriteCars ->
                    val favIds = favoriteCars.map { it.id }.toSet()
                    popularCars.map { car ->
                        car.copy(isFavorite = car.id in favIds)
                    }
                }.collectLatest { uiList ->
                    popularAdapter.submitList(uiList)
                }
            }
        }
    }

    // ---------- переход на экран списка по категории ----------
    private fun openCategory(categoryCode: String) {
        val intent = Intent(this, CategoryCarsActivity::class.java).apply {
            putExtra(CategoryCarsActivity.EXTRA_CATEGORY_CODE, categoryCode)
        }
        startActivity(intent)
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
    }
}
