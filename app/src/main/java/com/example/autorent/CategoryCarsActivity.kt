package com.example.autorent

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.autorent.auth.AuthManager
import com.example.autorent.data.local.db.AppDatabase
import com.example.autorent.data.local.entity.Car
import com.example.autorent.data.local.entity.Favorite
import com.example.autorent.ui.showAutoRentToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class CategoryCarsActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CATEGORY_CODE = "extra_category_code"

        const val CAT_ALL       = "ALL"
        const val CAT_ECONOMY   = "Economy"
        const val CAT_SEDAN     = "Sedan"
        const val CAT_CROSSOVER = "Crossover"
        const val CAT_PREMIUM   = "Premium"
        const val CAT_SPORT     = "Sport"
    }

    private lateinit var adapter: CategoryCarsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_category_cars)

        val categoryCode = intent.getStringExtra(EXTRA_CATEGORY_CODE) ?: CAT_ALL

        val chipAll       = findViewById<TextView>(R.id.chipAll)
        val chipEconomy   = findViewById<TextView>(R.id.chipEconomy)
        val chipSedan     = findViewById<TextView>(R.id.chipSedan)
        val chipCrossover = findViewById<TextView>(R.id.chipCrossover)
        val chipPremium   = findViewById<TextView>(R.id.chipPremium)
        val chipSport     = findViewById<TextView>(R.id.chipSport)

        val allChips = listOf(chipAll, chipEconomy, chipSedan, chipCrossover, chipPremium, chipSport)

        highlightCurrentCategory(categoryCode, allChips)

        val selectedChip = getChipForCategory(categoryCode, allChips)
        scrollToSelectedChip(selectedChip)

        chipAll.setOnClickListener       { openCategory(CAT_ALL,       categoryCode) }
        chipEconomy.setOnClickListener   { openCategory(CAT_ECONOMY,   categoryCode) }
        chipSedan.setOnClickListener     { openCategory(CAT_SEDAN,     categoryCode) }
        chipCrossover.setOnClickListener { openCategory(CAT_CROSSOVER, categoryCode) }
        chipPremium.setOnClickListener   { openCategory(CAT_PREMIUM,   categoryCode) }
        chipSport.setOnClickListener     { openCategory(CAT_SPORT,     categoryCode) }

        val rv = findViewById<RecyclerView>(R.id.rvCategoryCars)

        val db = AppDatabase.get(applicationContext)
        val carDao = db.carDao()
        val favoriteDao = db.favoriteDao()
        val userId = AuthManager.currentUserId(this)

        adapter = CategoryCarsAdapter(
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
                    }
                }
            }
        )

        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter
        rv.setHasFixedSize(false)

        val flow: Flow<List<Car>> = when (categoryCode) {
            CAT_ALL       -> carDao.observeAllActive()
            CAT_ECONOMY   -> carDao.observeByCategory(CAT_ECONOMY,   limit = 50)
            CAT_SEDAN     -> carDao.observeByCategory(CAT_SEDAN,     limit = 50)
            CAT_CROSSOVER -> carDao.observeByCategory(CAT_CROSSOVER, limit = 50)
            CAT_PREMIUM   -> carDao.observeByCategory(CAT_PREMIUM,   limit = 50)
            CAT_SPORT     -> carDao.observeByCategory(CAT_SPORT,     limit = 50)
            else          -> carDao.observeAllActive()
        }

        lifecycleScope.launch {
            val tvEmpty = findViewById<View>(R.id.tvEmptyCategory)

            if (userId == null) {
                flow.collectLatest { list ->
                    val uiList = list.map { it.copy(isFavorite = false) }
                    adapter.submitList(uiList)
                    tvEmpty.visibility = if (uiList.isEmpty()) View.VISIBLE else View.GONE
                }
            } else {
                combine(
                    flow,
                    favoriteDao.observeFavoriteCars(userId)
                ) { cars, favCars ->
                    val favIds = favCars.map { it.id }.toSet()
                    cars.map { car ->
                        car.copy(isFavorite = car.id in favIds)
                    }
                }.collectLatest { uiList ->
                    adapter.submitList(uiList)
                    tvEmpty.visibility = if (uiList.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }

        setupBottomNav()
    }

    private fun highlightCurrentCategory(categoryCode: String, allChips: List<TextView>) {
        allChips.forEach { chip ->
            chip.setBackgroundResource(R.drawable.bg_category_chip_unselected)
            chip.setTextColor(ContextCompat.getColor(this, R.color.grey))
        }

        val selectedChip = getChipForCategory(categoryCode, allChips)
        selectedChip.setBackgroundResource(R.drawable.bg_category_chip_selected)
        selectedChip.setTextColor(ContextCompat.getColor(this, android.R.color.white))
    }

    private fun getChipForCategory(categoryCode: String, allChips: List<TextView>): TextView {
        val chipAll       = allChips[0]
        val chipEconomy   = allChips[1]
        val chipSedan     = allChips[2]
        val chipCross     = allChips[3]
        val chipPremium   = allChips[4]
        val chipSport     = allChips[5]

        return when (categoryCode) {
            CAT_ECONOMY   -> chipEconomy
            CAT_SEDAN     -> chipSedan
            CAT_CROSSOVER -> chipCross
            CAT_PREMIUM   -> chipPremium
            CAT_SPORT     -> chipSport
            else          -> chipAll
        }
    }

    private fun scrollToSelectedChip(selectedChip: TextView) {
        val scrollView = findViewById<HorizontalScrollView>(R.id.categoriesScroll)
        scrollView.post {
            val padding = 32
            val targetX = (selectedChip.left - padding).coerceAtLeast(0)
            scrollView.smoothScrollTo(targetX, 0)
        }
    }

    private fun openCategory(targetCode: String, currentCode: String) {
        if (targetCode == currentCode) return

        val intent = Intent(this, CategoryCarsActivity::class.java).apply {
            putExtra(EXTRA_CATEGORY_CODE, targetCode)
        }
        startActivity(intent)
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        finish()
    }

    private fun setupBottomNav() {
        findViewById<View>(R.id.navHome).setOnClickListener {
            finish()
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        // Cars / Search
        findViewById<View>(R.id.navCars).setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        // Favorites
        findViewById<View>(R.id.navFavorites).setOnClickListener {
            startActivity(Intent(this, FavoritesActivity::class.java))
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        // Rentals / Booking
        findViewById<View>(R.id.navRentals).setOnClickListener {
            val userId = AuthManager.currentUserId(this)
            if (userId == null) {
                startActivity(Intent(this, LogInActivity::class.java))
            } else {
                startActivity(Intent(this, BookingActivity::class.java))
            }
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        findViewById<View>(R.id.navAccount).setOnClickListener {
            val userId = AuthManager.currentUserId(this)
            if (userId == null) {
                startActivity(Intent(this, LogInActivity::class.java))
            } else {
                startActivity(Intent(this, AccountActivity::class.java))
            }
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }
    }
}
