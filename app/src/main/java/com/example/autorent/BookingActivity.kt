package com.example.autorent

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.autorent.auth.AuthManager
import com.example.autorent.data.local.db.AppDatabase
import com.example.autorent.data.local.entity.Booking
import com.example.autorent.ui.showAutoRentToast
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class BookingActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CAR_ID = "extra_car_id"
        const val EXTRA_START_UTC = "extra_start_utc"
        const val EXTRA_END_UTC = "extra_end_utc"

        fun startFromMenu(context: Context) {
            val intent = Intent(context, BookingActivity::class.java)
            context.startActivity(intent)
        }
    }

    private data class BookingDraft(
        val carId: Long,
        val startUtc: Long,
        val endUtc: Long
    )

    private fun draftPrefs() =
        getSharedPreferences("booking_draft", Context.MODE_PRIVATE)

    private var currentUserId: Long? = null

    private fun saveDraft(carId: Long, startUtc: Long, endUtc: Long) {
        val userId = currentUserId ?: return
        draftPrefs().edit()
            .putLong("user_id", userId)
            .putLong("car_id", carId)
            .putLong("start_utc", startUtc)
            .putLong("end_utc", endUtc)
            .apply()
    }

    private fun loadDraft(): BookingDraft? {
        val userId = currentUserId ?: return null
        val prefs = draftPrefs()
        val storedUserId = prefs.getLong("user_id", -1L)
        if (storedUserId != userId) return null

        val carId = prefs.getLong("car_id", -1L)
        val start = prefs.getLong("start_utc", -1L)
        val end = prefs.getLong("end_utc", -1L)
        return if (carId > 0L && start > 0L && end > 0L) {
            BookingDraft(carId, start, end)
        } else {
            null
        }
    }

    private fun clearDraft() {
        draftPrefs().edit().clear().apply()
    }

    private var currentCarId: Long? = null
    private var currentStartUtc: Long? = null
    private var currentEndUtc: Long? = null
    private var currentBookingId: Long? = null

    // views
    private lateinit var tvBookingStatus: TextView
    private lateinit var tvBookingId: TextView
    private lateinit var tvBookingDates: TextView
    private lateinit var tvBookingDays: TextView
    private lateinit var tvBookingTotal: TextView

    private lateinit var tvBookingCarName: TextView
    private lateinit var tvBookingCarPrice: TextView
    private lateinit var ivBookingCarPhoto: ImageView

    private lateinit var bookingContent: View
    private lateinit var tvEmptyBookings: View
    private lateinit var btnConfirm: MaterialButton
    private lateinit var btnCancel: MaterialButton

    // ---------------------------------------------------------
    // onCreate
    // ---------------------------------------------------------
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_booking)

        currentUserId = AuthManager.currentUserId(this)

        bindViews()

        val carIdExtra = intent.getLongExtra(EXTRA_CAR_ID, -1L)
        val startUtcExtra = intent.getLongExtra(EXTRA_START_UTC, -1L)
        val endUtcExtra = intent.getLongExtra(EXTRA_END_UTC, -1L)

        if (carIdExtra > 0L && startUtcExtra > 0L && endUtcExtra > 0L) {
            showDraft(
                BookingDraft(
                    carId = carIdExtra,
                    startUtc = startUtcExtra,
                    endUtc = endUtcExtra
                )
            )
            saveDraft(carIdExtra, startUtcExtra, endUtcExtra)
        } else {
            val draft = loadDraft()
            if (draft != null) {
                showDraft(draft)
            } else {
                loadLastBookingOrShowEmpty()
            }
        }

        btnConfirm.setOnClickListener { onConfirmClicked() }
        btnCancel.setOnClickListener { onCancelClicked() }

        setupBottomNav()
    }

    private fun bindViews() {
        tvBookingStatus = findViewById(R.id.tvBookingStatus)
        tvBookingId = findViewById(R.id.tvBookingId)
        tvBookingDates = findViewById(R.id.tvBookingDates)
        tvBookingDays = findViewById(R.id.tvBookingDays)
        tvBookingTotal = findViewById(R.id.tvBookingTotal)

        tvBookingCarName = findViewById(R.id.tvBookingCarName)
        tvBookingCarPrice = findViewById(R.id.tvBookingCarPrice)
        ivBookingCarPhoto = findViewById(R.id.ivBookingCarPhoto)

        bookingContent = findViewById(R.id.bookingContent)
        tvEmptyBookings = findViewById(R.id.tvEmptyBookings)
        btnConfirm = findViewById(R.id.btnConfirmBooking)
        btnCancel = findViewById(R.id.btnCancelBooking)

        btnCancel.visibility = View.GONE
    }

    private fun showDraft(draft: BookingDraft) {
        currentCarId = draft.carId
        currentStartUtc = draft.startUtc
        currentEndUtc = draft.endUtc
        currentBookingId = null

        bookingContent.visibility = View.VISIBLE
        tvEmptyBookings.visibility = View.GONE
        btnCancel.visibility = View.VISIBLE

        bindDates(draft.startUtc, draft.endUtc)
        loadCarAndBindUi(
            draft.carId,
            draft.startUtc,
            draft.endUtc,
            bookingFromDb = null
        )

        tvBookingStatus.text = "Pending"
        tvBookingStatus.setTextColor(
            ContextCompat.getColor(this, R.color.grey)
        )
        tvBookingId.text = "—"
    }

    private val MILLIS_IN_DAY = 24L * 60L * 60L * 1000L

    private fun normalizeToMidnightLocal(millis: Long): Long {
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun calculateDaysInclusive(startUtc: Long, endUtc: Long): Int {
        val startNorm = normalizeToMidnightLocal(startUtc)
        val endNorm = normalizeToMidnightLocal(endUtc)
        val diffDays = ((endNorm - startNorm) / MILLIS_IN_DAY).toInt()
        return (diffDays + 1).coerceAtLeast(1)
    }

    private fun bindDates(startUtc: Long, endUtc: Long) {
        val df = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

        val startDate = df.format(Date(startUtc))
        val endDate = df.format(Date(endUtc))
        tvBookingDates.text = "$startDate – $endDate"

        val days = calculateDaysInclusive(startUtc, endUtc)
        tvBookingDays.text = "$days day${if (days > 1) "s" else ""}"
    }
    private fun loadCarAndBindUi(
        carId: Long,
        startUtc: Long,
        endUtc: Long,
        bookingFromDb: Booking?
    ) {
        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.get(applicationContext)
            val car = db.carDao().getById(carId)

            withContext(Dispatchers.Main) {
                if (car == null) {
                    bookingContent.visibility = View.GONE
                    tvEmptyBookings.visibility = View.VISIBLE
                    btnCancel.visibility = View.GONE
                    currentBookingId = null

                    showAutoRentToast("Car not found")
                    return@withContext
                }

                tvBookingCarName.text = car.name

                val pricePerDay: Float = car.pricePerDay
                tvBookingCarPrice.text = String.format("$%.0f/day", pricePerDay)

                val imageName = car.imageName
                if (!imageName.isNullOrBlank()) {
                    val resId = resources.getIdentifier(
                        imageName,
                        "drawable",
                        packageName
                    )
                    if (resId != 0) {
                        ivBookingCarPhoto.setImageResource(resId)
                    }
                }

                val days = calculateDaysInclusive(startUtc, endUtc)
                val total = pricePerDay * days
                tvBookingTotal.text = String.format("$%.0f", total)

                if (bookingFromDb != null) {
                    // уже сохранённая бронь
                    currentBookingId = bookingFromDb.id
                    btnCancel.visibility = View.VISIBLE

                    tvBookingStatus.text = "Confirmed"
                    tvBookingStatus.setTextColor(
                        ContextCompat.getColor(
                            this@BookingActivity,
                            R.color.slider_track_active
                        )
                    )
                    tvBookingId.text = "AR-${bookingFromDb.id}"
                }
            }
        }
    }

    private fun loadLastBookingOrShowEmpty() {
        val userId = currentUserId
        if (userId == null) {
            bookingContent.visibility = View.GONE
            tvEmptyBookings.visibility = View.VISIBLE
            btnCancel.visibility = View.GONE
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.get(applicationContext)
            val bookingDao = db.bookingDao()
            val nowUtc = System.currentTimeMillis()

            val booking = bookingDao.getLastActiveBooking(userId, nowUtc)

            withContext(Dispatchers.Main) {
                if (booking == null) {
                    bookingContent.visibility = View.GONE
                    tvEmptyBookings.visibility = View.VISIBLE
                    btnCancel.visibility = View.GONE
                    currentBookingId = null
                } else {
                    bookingContent.visibility = View.VISIBLE
                    tvEmptyBookings.visibility = View.GONE

                    currentCarId = booking.carId
                    currentStartUtc = booking.startUtc
                    currentEndUtc = booking.endUtc
                    currentBookingId = booking.id
                    btnCancel.visibility = View.VISIBLE

                    bindDates(booking.startUtc, booking.endUtc)
                    loadCarAndBindUi(
                        booking.carId,
                        booking.startUtc,
                        booking.endUtc,
                        bookingFromDb = booking
                    )

                    tvBookingStatus.text = "Confirmed"
                    tvBookingStatus.setTextColor(
                        ContextCompat.getColor(this@BookingActivity, R.color.slider_track_active)
                    )
                    tvBookingId.text = "AR-${booking.id}"
                }
            }
        }
    }

    private fun onConfirmClicked() {
        val userId = currentUserId
        if (userId == null) {
            showAutoRentToast("You must be logged in")
            return
        }

        val carId = currentCarId
        val startUtc = currentStartUtc
        val endUtc = currentEndUtc

        if (carId == null || startUtc == null || endUtc == null) {
            showAutoRentToast("No booking data")
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.get(applicationContext)
            val bookingDao = db.bookingDao()
            val nowUtc = System.currentTimeMillis()

            val isFutureOrToday = endUtc >= nowUtc

            val existing = bookingDao.getByCarAndDates(carId, userId, startUtc, endUtc)
            if (existing != null) {
                withContext(Dispatchers.Main) {
                    currentBookingId = existing.id
                    btnCancel.visibility = View.VISIBLE

                    tvBookingStatus.text =
                        if (existing.endUtc >= nowUtc) "Confirmed" else "Completed"
                    tvBookingStatus.setTextColor(
                        ContextCompat.getColor(
                            this@BookingActivity,
                            if (existing.endUtc >= nowUtc)
                                R.color.slider_track_active
                            else
                                R.color.grey
                        )
                    )
                    tvBookingId.text = "AR-${existing.id}"
                    showAutoRentToast("This booking is already saved")
                    clearDraft()
                }
                return@launch
            }

            if (isFutureOrToday) {
                val activeCount = bookingDao.countActive(nowUtc, userId)
                if (activeCount >= 1) {
                    withContext(Dispatchers.Main) {
                        showAutoRentToast(
                            "You already have an active booking.\nCancel it before creating a new one."
                        )
                        clearDraft()
                        loadLastBookingOrShowEmpty()
                    }
                    return@launch
                }
            }

            val booking = Booking(
                carId = carId,
                userId = userId,
                startUtc = startUtc,
                endUtc = endUtc
            )

            val newId = bookingDao.insert(booking)

            withContext(Dispatchers.Main) {
                currentBookingId = newId
                btnCancel.visibility = View.VISIBLE
                clearDraft()

                if (isFutureOrToday) {
                    // Активная бронь
                    tvBookingStatus.text = "Confirmed"
                    tvBookingStatus.setTextColor(
                        ContextCompat.getColor(
                            this@BookingActivity,
                            R.color.slider_track_active
                        )
                    )
                    tvBookingId.text = "AR-$newId"
                    showAutoRentToast("Booking confirmed")
                } else {
                    tvBookingStatus.text = "Completed"
                    tvBookingStatus.setTextColor(
                        ContextCompat.getColor(
                            this@BookingActivity,
                            R.color.grey
                        )
                    )
                    tvBookingId.text = "AR-$newId"
                    showAutoRentToast("Booking added to history")

                    startActivity(Intent(this@BookingActivity, BookingHistoryActivity::class.java))
                    finish()
                }
            }
        }
    }

    private fun onCancelClicked() {
        val bookingId = currentBookingId

        if (bookingId == null) {
            clearDraft()
            currentCarId = null
            currentStartUtc = null
            currentEndUtc = null
            bookingContent.visibility = View.GONE
            tvEmptyBookings.visibility = View.VISIBLE
            btnCancel.visibility = View.GONE
            tvBookingStatus.text = ""
            tvBookingId.text = ""
            showAutoRentToast("Booking removed")
            return
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Cancel booking")
            .setMessage("Are you sure you want to cancel this booking?")
            .setNegativeButton("No") { dialog, _ ->
                dialog.dismiss()
            }
            .setPositiveButton("Yes") { dialog, _ ->
                dialog.dismiss()
                lifecycleScope.launch(Dispatchers.IO) {
                    val db = AppDatabase.get(applicationContext)
                    db.bookingDao().deleteById(bookingId)

                    withContext(Dispatchers.Main) {
                        showAutoRentToast("Booking cancelled")

                        clearDraft()
                        currentBookingId = null
                        loadLastBookingOrShowEmpty()
                    }
                }
            }
            .show()
    }

    private fun setupBottomNav() {
        findViewById<View>(R.id.navHome).setOnClickListener {
            startActivity(
                Intent(this, MainPageActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        findViewById<View>(R.id.navCars).setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        findViewById<View>(R.id.navFavorites).setOnClickListener {
            startActivity(Intent(this, FavoritesActivity::class.java))
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        // мы уже на Booking
        findViewById<View>(R.id.navRentals).setOnClickListener { /* no-op */ }

        findViewById<View>(R.id.navAccount).setOnClickListener {
            startActivity(
                Intent(this, AccountActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            )
            overridePendingTransition(0, 0)
        }
    }
}
