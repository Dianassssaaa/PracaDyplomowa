package com.example.autorent

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.autorent.auth.AuthManager
import com.example.autorent.data.local.entity.Booking
import com.example.autorent.data.local.entity.Car
import com.example.autorent.data.local.entity.Favorite
import com.example.autorent.ui.showAutoRentToast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.max

class CarInfoActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CAR_ID = "extra_car_id"

        fun start(context: Context, carId: Long) {
            val intent = Intent(context, CarInfoActivity::class.java)
            intent.putExtra(EXTRA_CAR_ID, carId)
            context.startActivity(intent)
        }
    }

    private var carId: Long = -1L
    private var currentCar: Car? = null

    // --- slider ---
    private lateinit var sliderThumb: View
    private lateinit var sliderContainer: View
    private lateinit var tvPriceTotalTop: TextView
    private lateinit var tvSliderArrows: TextView

    // --- calendar views ---
    private lateinit var tvMonthLabel: TextView
    private lateinit var btnPrevMonth: ImageView
    private lateinit var btnNextMonth: ImageView
    private lateinit var gridCalendarDays: GridLayout
    private lateinit var tvSelectedDates: TextView
    private lateinit var tvTotalPrice: TextView

    // состояние отображаемого месяца
    private val calendar: Calendar = Calendar.getInstance()
    private var displayYear: Int = 0
    private var displayMonth: Int = 0          // 0..11
    private val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH)

    // выбранный диапазон
    private var selectedStartUtc: Long? = null
    private var selectedEndUtc: Long? = null

    // дни текущего месяца в гриде
    private data class DayCell(
        val dateMillis: Long,
        val dayOfMonth: Int,
        val textView: TextView
    )

    private val dayCells = mutableListOf<DayCell>()

    // дни, занятые бронированиями и «заглушками»
    private val unavailableDaysUtc = mutableSetOf<Long>()

    private val millisInDay = 24L * 60L * 60L * 1000L

    // ---------------------------------------------------------
    // onCreate
    // ---------------------------------------------------------
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_car_info)

        carId = intent.getLongExtra(EXTRA_CAR_ID, -1L)
        if (carId <= 0L) {
            finish()
            return
        }

        // back
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        // slider views
        sliderThumb = findViewById(R.id.sliderThumb)
        sliderContainer = findViewById(R.id.sliderContainer)
        tvPriceTotalTop = findViewById(R.id.tvPriceTotal)
        tvSliderArrows = findViewById(R.id.tvSliderArrows)

        // calendar views
        tvMonthLabel = findViewById(R.id.tvMonthLabel)
        btnPrevMonth = findViewById(R.id.btnPrevMonth)
        btnNextMonth = findViewById(R.id.btnNextMonth)
        gridCalendarDays = findViewById(R.id.gridCalendarDays)
        tvSelectedDates = findViewById(R.id.tvSelectedDates)
        tvTotalPrice = findViewById(R.id.tvTotalPrice)

        // стартовый месяц = текущий месяц
        calendar.timeInMillis = System.currentTimeMillis()
        displayYear = calendar.get(Calendar.YEAR)
        displayMonth = calendar.get(Calendar.MONTH)

        setupSlider()
        setupMonthButtons()

        // грузим машину и подписываемся на изменения
        val db = (application as AutoRentApp).db
        val carDao = db.carDao()

        lifecycleScope.launch {
            carDao.observeById(carId).collectLatest { loadedCar ->
                if (loadedCar == null) {
                    finish()
                    return@collectLatest
                }
                currentCar = loadedCar
                bindCar(loadedCar)
                // после загрузки машины обновляем календарь
                refreshMonthBookings()
            }
        }

        // на всякий случай сразу строим пустой календарь (без бронирований)
        buildMonthGrid()
        updateSelectedDatesLabel()
        updateTotalPriceLabel()
    }

    // ---------------------------------------------------------
    // Привязка данных машины + избранное per-user
    // ---------------------------------------------------------
    private fun bindCar(car: Car) {
        // карточка
        findViewById<TextView>(R.id.tvTitle).text = car.name

        val ivPhoto = findViewById<ImageView>(R.id.ivPhoto)
        val resId = resources.getIdentifier(car.imageName ?: "", "drawable", packageName)
        if (resId != 0) ivPhoto.setImageResource(resId) else ivPhoto.setImageDrawable(null)

        val infoText = buildString {
            append(car.category ?: "Class")
            append(" / ")
            append("5 seats")
        }
        findViewById<TextView>(R.id.tvInfo).text = infoText

        val dayPrice = car.pricePerDay.toInt()
        findViewById<TextView>(R.id.tvPrice).text = "${dayPrice}$/day"

        // --- избранное по конкретному пользователю ---
        val ivFav = findViewById<ImageView>(R.id.ivFav)
        val activeColor = ContextCompat.getColor(this, R.color.bottom_nav_icon_active)
        val inactiveColor = ContextCompat.getColor(this, R.color.bottom_nav_icon_inactive)

        val userId = AuthManager.currentUserId(this)

        if (userId == null) {
            // Не залогинен — показываем пустое сердце и предлагаем логин
            ivFav.setColorFilter(inactiveColor)
            ivFav.setOnClickListener {
                showAutoRentToast("Please log in to use Favorites")
            }
        } else {
            val db = (application as AutoRentApp).db
            val favoriteDao = db.favoriteDao()

            // 1. Узнаём текущее состояние для этого пользователя
            lifecycleScope.launch(Dispatchers.IO) {
                val isFav = favoriteDao.isFavorite(userId, car.id)

                withContext(Dispatchers.Main) {
                    ivFav.setColorFilter(if (isFav) activeColor else inactiveColor)

                    // 2. Обрабатываем клики по сердцу
                    ivFav.setOnClickListener {
                        lifecycleScope.launch(Dispatchers.IO) {
                            val currentlyFav = favoriteDao.isFavorite(userId, car.id)
                            if (currentlyFav) {
                                favoriteDao.removeFavorite(userId, car.id)
                            } else {
                                favoriteDao.insert(
                                    Favorite(
                                        userId = userId,
                                        carId = car.id
                                    )
                                )
                            }

                            val newState = !currentlyFav
                            withContext(Dispatchers.Main) {
                                ivFav.setColorFilter(
                                    if (newState) activeColor else inactiveColor
                                )
                            }
                        }
                    }
                }
            }
        }

        // спеки
        findViewById<TextView>(R.id.tvSpecTransmission).text = car.transmission
        findViewById<TextView>(R.id.tvSpecClass).text = car.category
        findViewById<TextView>(R.id.tvSpecAC).text = if (car.hasAC) "Yes" else "No"

        // заглушки
        findViewById<TextView>(R.id.tvSpecFuel).text = "10.0 l/100km"
        findViewById<TextView>(R.id.tvSpecSpeed).text = "220 km/h"
        findViewById<TextView>(R.id.tvSpecSeats).text = "5 seats"

        // начальные значения цены
        updateTotalPriceLabel()
    }

    // ---------------------------------------------------------
    // Календарь: кнопки << и >>
    // ---------------------------------------------------------
    private fun setupMonthButtons() {
        btnPrevMonth.setOnClickListener {
            changeMonth(-1) // можно ходить в прошлое
        }
        btnNextMonth.setOnClickListener {
            changeMonth(+1)
        }
    }

    private fun changeMonth(delta: Int) {
        val cal = Calendar.getInstance()
        cal.set(displayYear, displayMonth, 1)
        cal.add(Calendar.MONTH, delta)
        displayYear = cal.get(Calendar.YEAR)
        displayMonth = cal.get(Calendar.MONTH)

        // при смене месяца сбрасываем выбор
        selectedStartUtc = null
        selectedEndUtc = null
        updateSelectedDatesLabel()

        // обновляем список занятых дат и перерисовываем сетку
        refreshMonthBookings()
    }

    // ---------------------------------------------------------
    // Загрузка бронирований для текущего месяца
    // + ДОБАВЛЕНИЕ СИНТЕТИЧЕСКИХ ЗАГЛУШАЕК
    // ---------------------------------------------------------
    private fun refreshMonthBookings() {
        if (carId <= 0L) return

        val db = (application as AutoRentApp).db
        val bookingDao = db.bookingDao()

        lifecycleScope.launch(Dispatchers.IO) {
            val (fromUtc, toUtc) = getMonthBounds(displayYear, displayMonth)

            // 1) реальные бронирования (из БД, любые пользователи)
            val bookings: List<Booking> =
                bookingDao.getForCarInRange(carId, fromUtc, toUtc)

            val daysSet = mutableSetOf<Long>()
            for (b in bookings) {
                var t = normalizeToMidnight(b.startUtc)
                val end = normalizeToMidnight(b.endUtc)
                while (t <= end) {
                    daysSet.add(t)
                    t = addOneDay(t)
                }
            }

            // 2) синтетические «лишь для визуала» занятые дни
            val fakeDays = generateFakeUnavailableDays(
                carId = carId,
                year = displayYear,
                month = displayMonth,
                fromUtc = fromUtc,
                toUtc = toUtc
            )
            daysSet.addAll(fakeDays)

            withContext(Dispatchers.Main) {
                unavailableDaysUtc.clear()
                unavailableDaysUtc.addAll(daysSet)
                buildMonthGrid()
            }
        }
    }

    /**
     * Генерируем «заглушки» занятых дней для машины.
     *
     * Ничего не пишем в базу: это чисто визуальные блокировки,
     * как будто бронь сделал кто-то другой.
     */
    private fun generateFakeUnavailableDays(
        carId: Long,
        year: Int,
        month: Int,      // 0..11
        fromUtc: Long,
        toUtc: Long
    ): Set<Long> {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(year, month, 1, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)

        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        // Только с декабря 2025 и дальше
        if (year < 2025 || (year == 2025 && month < Calendar.DECEMBER)) {
            return emptySet()
        }

        // Детeрминированный "псевдо-рандом" на основе carId + год + месяц
        val base = (carId * 37L + year * 13L + (month + 1) * 7L).toInt()

        // Кол-во занятых дней от 0 до 5
        var busyCount = base % 6    // 0..5
        if (busyCount < 0) busyCount += 6
        if (busyCount == 0) return emptySet() // иногда месяц полностью свободный

        val usedDays = mutableSetOf<Int>()
        var k = 0
        while (usedDays.size < busyCount && k < daysInMonth * 2) {
            val day = (base + k * 3) % daysInMonth + 1  // от 1 до daysInMonth
            usedDays.add(day)
            k++
        }

        val result = mutableSetOf<Long>()
        for (day in usedDays) {
            cal.set(year, month, day, 0, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val millis = cal.timeInMillis
            if (millis in fromUtc..toUtc) {
                result.add(millis)
            }
        }

        return result
    }

    private fun getMonthBounds(year: Int, month: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(year, month, 1, 0, 0, 0)
        val from = cal.timeInMillis
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        cal.set(year, month, daysInMonth, 23, 59, 59)
        cal.set(Calendar.MILLISECOND, 999)
        val to = cal.timeInMillis
        return from to to
    }

    private fun normalizeToMidnight(millis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun addOneDay(millis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    private fun dayToMillis(year: Int, month: Int, day: Int): Long {
        val cal = Calendar.getInstance()
        cal.set(year, month, day, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    // ---------------------------------------------------------
    // Построение сетки месяца
    // ---------------------------------------------------------
    private fun buildMonthGrid() {
        dayCells.clear()
        gridCalendarDays.removeAllViews()

        val cal = Calendar.getInstance()
        cal.set(displayYear, displayMonth, 1)

        tvMonthLabel.text = monthFormat.format(cal.time)

        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1=Sun..7=Sat
        // хотим, чтобы неделя начиналась с понедельника
        val firstColumnIndex = (firstDayOfWeek + 5) % 7 // Mon->0, Sun->6

        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val totalCells = firstColumnIndex + daysInMonth
        val rows = max(1, (totalCells + 6) / 7)
        gridCalendarDays.rowCount = rows

        var dayNumber = 1

        val availableColor = ContextCompat.getColor(this, R.color.slider_track_active)
        val unavailableColor = ContextCompat.getColor(this, android.R.color.holo_red_dark)

        for (i in 0 until rows * 7) {
            val tv = TextView(this)
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = ViewGroup.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(0, dpToPx(4), 0, dpToPx(4))
            }
            tv.layoutParams = params
            tv.gravity = Gravity.CENTER
            tv.textSize = 14f
            tv.setPadding(0, dpToPx(2), 0, dpToPx(2))

            if (i < firstColumnIndex || dayNumber > daysInMonth) {
                tv.text = ""
                gridCalendarDays.addView(tv)
                continue
            }

            val day = dayNumber++
            tv.text = day.toString()

            val millis = dayToMillis(displayYear, displayMonth, day)
            val isUnavailable = unavailableDaysUtc.contains(millis)

            if (isUnavailable) {
                tv.setTextColor(unavailableColor)
                tv.alpha = 0.7f
            } else {
                tv.setTextColor(availableColor)
                tv.alpha = 1f
            }

            tv.setOnClickListener {
                onDayClicked(millis)
            }

            val cell = DayCell(millis, day, tv)
            dayCells.add(cell)
            gridCalendarDays.addView(tv)
        }

        updateSelectionStyles()
        updateSelectedDatesLabel()
        updateTotalPriceLabel()
    }

    private fun dpToPx(dp: Int): Int {
        val density = resources.displayMetrics.density
        return (dp * density).toInt()
    }

    // ---------------------------------------------------------
    // Обработка клика по дню
    // ---------------------------------------------------------
    private fun onDayClicked(dayMillis: Long) {
        // если день уже помечен как недоступный – ничего не делаем
        if (unavailableDaysUtc.contains(dayMillis)) {
            return
        }

        val start = selectedStartUtc
        val end = selectedEndUtc

        if (start == null || end != null) {
            // старт ещё не выбран ИЛИ диапазон уже завершён -> начинаем новый
            selectedStartUtc = dayMillis
            selectedEndUtc = null
        } else {
            // есть старт, но ещё нет конца
            val startNonNull = start   // здесь уже точно не null

            if (dayMillis < startNonNull) {
                // кликнули раньше старта — считаем это новым стартом
                selectedStartUtc = dayMillis
                selectedEndUtc = null
            } else if (dayMillis == startNonNull) {
                // второй клик по той же дате — сброс диапазона
                selectedStartUtc = null
                selectedEndUtc = null
            } else {
                // проверяем, нет ли внутри диапазона занятых дат
                var t: Long = startNonNull
                var hasBlocked = false
                while (t <= dayMillis) {
                    if (unavailableDaysUtc.contains(t)) {
                        hasBlocked = true
                        break
                    }
                    t = addOneDay(t)
                }

                if (hasBlocked) {
                    showAutoRentToast("This range includes unavailable dates")
                    // начинаем новый диапазон с кликнутого дня
                    selectedStartUtc = dayMillis
                    selectedEndUtc = null
                } else {
                    // всё ок — фиксируем конец диапазона
                    selectedEndUtc = dayMillis
                }
            }
        }

        updateSelectionStyles()
        updateSelectedDatesLabel()
        updateTotalPriceLabel()
    }

    // ---------------------------------------------------------
    // Подсветка выбранного диапазона
    // ---------------------------------------------------------
    private fun updateSelectionStyles() {
        val availableColor = ContextCompat.getColor(this, R.color.slider_track_active)
        val unavailableColor = ContextCompat.getColor(this, android.R.color.holo_red_dark)
        val selectedTextColor = ContextCompat.getColor(this, android.R.color.white)

        val start = selectedStartUtc
        val end = selectedEndUtc

        for (cell in dayCells) {
            val tv = cell.textView
            val millis = cell.dateMillis
            val isUnavailable = unavailableDaysUtc.contains(millis)

            // базовый стиль (доступно / недоступно)
            tv.background = null
            if (isUnavailable) {
                tv.setTextColor(unavailableColor)
                tv.alpha = 0.7f
            } else {
                tv.setTextColor(availableColor)
                tv.alpha = 1f
            }

            // накладываем подсветку выбора
            if (start != null && end == null) {
                if (millis == start) {
                    tv.setBackgroundResource(R.drawable.bg_calendar_selected)
                    tv.setTextColor(selectedTextColor)
                }
            } else if (start != null && end != null) {
                if (millis == start || millis == end || (millis > start && millis < end)) {
                    tv.setBackgroundResource(R.drawable.bg_calendar_selected)
                    tv.setTextColor(selectedTextColor)
                }
            }
        }
    }

    // ---------------------------------------------------------
    // Текст под календарём + цена
    // ---------------------------------------------------------
    private fun updateSelectedDatesLabel() {
        val pickup = formatDate(selectedStartUtc)
        val dropoff = formatDate(selectedEndUtc)
        tvSelectedDates.text = "Pickup: $pickup    Drop-off: $dropoff"
    }

    private fun formatDate(millis: Long?): String {
        if (millis == null) return "--/--/----"
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val m = cal.get(Calendar.MONTH) + 1
        val y = cal.get(Calendar.YEAR)
        return "%02d/%02d/%04d".format(m, d, y)
    }

    private fun updateTotalPriceLabel() {
        val car = currentCar ?: return
        val dayPrice = car.pricePerDay.toInt()

        val start = selectedStartUtc
        val end = selectedEndUtc

        if (start == null || end == null || end < start) {
            // дефолт: 1 день
            tvTotalPrice.text = "Total: ${dayPrice}$ for 1 day"
            tvPriceTotalTop.text = "${dayPrice}$"
            return
        }

        val days = max(
            1,
            (((normalizeToMidnight(end) - normalizeToMidnight(start)) / millisInDay).toInt() + 1)
        )
        val total = dayPrice * days

        tvTotalPrice.text = "Total: ${total}$ for $days day${if (days > 1) "s" else ""}"
        tvPriceTotalTop.text = "${total}$"
    }

    // ---------------------------------------------------------
    // Хелперы для слайдера / открытия брони
    // ---------------------------------------------------------
    private fun resetSlider() {
        sliderThumb.animate()
            .translationX(0f)
            .setDuration(150)
            .withEndAction { tvSliderArrows.alpha = 1f }
            .start()
    }

    private fun openBookingActivity(car: Car, start: Long, end: Long) {
        val intent = Intent(this, BookingActivity::class.java).apply {
            putExtra(BookingActivity.EXTRA_CAR_ID, car.id)
            putExtra(BookingActivity.EXTRA_START_UTC, start)
            putExtra(BookingActivity.EXTRA_END_UTC, end)

            // Дополнительные данные, как у тебя было
            putExtra("extra_car_name", car.name)
            putExtra("extra_car_image_name", car.imageName)
            putExtra("extra_price_per_day", car.pricePerDay.toInt())
        }
        startActivity(intent)
    }

    // ---------------------------------------------------------
    // Слайдер Book now
    // ---------------------------------------------------------
    private fun setupSlider() {
        var downX = 0f
        var startX = 0f
        var maxOffset = 0f

        sliderContainer.post {
            val thumbWidth = sliderThumb.width.toFloat()
            val priceLeft = tvPriceTotalTop.left.toFloat()
            val margin = 16f * resources.displayMetrics.density
            maxOffset = (priceLeft - thumbWidth - margin).coerceAtLeast(0f)
        }

        sliderThumb.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    startX = v.translationX
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    var newX = startX + dx
                    if (newX < 0f) newX = 0f
                    if (newX > maxOffset) newX = maxOffset
                    v.translationX = newX

                    if (maxOffset > 0f) {
                        val progress = newX / maxOffset
                        tvSliderArrows.alpha = 1f - 0.5f * progress
                    }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (maxOffset > 0f && v.translationX > maxOffset * 0.7f) {
                        v.animate()
                            .translationX(maxOffset)
                            .setDuration(150)
                            .withEndAction { onSliderConfirmed() }
                            .start()
                    } else {
                        v.animate()
                            .translationX(0f)
                            .setDuration(150)
                            .withEndAction { tvSliderArrows.alpha = 1f }
                            .start()
                    }
                    true
                }

                else -> false
            }
        }
    }

    private fun onSliderConfirmed() {
        val car = currentCar ?: return

        val start = selectedStartUtc
        val end = selectedEndUtc
        if (start == null || end == null || end < start) {
            showAutoRentToast("Please select pickup and drop-off dates")
            resetSlider()
            return
        }

        // 1) Проверяем, залогинен ли пользователь
        val userId = AuthManager.currentUserId(this)
        if (userId == null) {
            showAutoRentToast("Please log in to make a booking")
            resetSlider()
            return
        }

        val nowUtc = System.currentTimeMillis()
        val isFutureOrToday = end >= nowUtc

        // 2) Если диапазон полностью в прошлом — просто даём создать бронь (для истории)
        if (!isFutureOrToday) {
            openBookingActivity(car, start, end)
            resetSlider()
            return
        }

        // 3) Будущая бронь: допускается только ОДНА активная на аккаунт
        val db = (application as AutoRentApp).db
        val bookingDao = db.bookingDao()

        lifecycleScope.launch(Dispatchers.IO) {
            val activeCount = bookingDao.countActive(nowUtc, userId)

            withContext(Dispatchers.Main) {
                if (activeCount >= 1) {
                    // Уже есть активная бронь — не даём создать вторую
                    MaterialAlertDialogBuilder(this@CarInfoActivity)
                        .setTitle("Active booking already exists")
                        .setMessage(
                            "You already have an active upcoming booking."
                        )
                        .setNegativeButton("Close") { dialog, _ ->
                            dialog.dismiss()
                        }
                        .setPositiveButton("View booking") { dialog, _ ->
                            dialog.dismiss()
                            BookingActivity.startFromMenu(this@CarInfoActivity)
                        }
                        .show()

                    resetSlider()
                } else {
                    // Активных броней нет — можно создавать черновик
                    openBookingActivity(car, start, end)
                    resetSlider()
                }
            }
        }
    }
}
