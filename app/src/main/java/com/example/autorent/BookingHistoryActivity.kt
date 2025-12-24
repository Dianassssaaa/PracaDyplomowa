package com.example.autorent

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
import com.example.autorent.data.local.entity.BookingWithCar
import com.example.autorent.data.local.dao.BookingDao
import kotlinx.coroutines.launch

class BookingHistoryActivity : AppCompatActivity() {

    private lateinit var rvHistory: RecyclerView
    private lateinit var tvEmptyHistory: TextView

    private lateinit var adapter: BookingHistoryAdapter
    private lateinit var bookingDao: BookingDao

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_booking_history)

        rvHistory = findViewById(R.id.rvHistory)
        tvEmptyHistory = findViewById(R.id.tvEmptyHistory)

        findViewById<View>(R.id.btnBack).setOnClickListener {
            finish()
        }

        // Инициализируем DAO один раз
        bookingDao = AppDatabase.get(applicationContext).bookingDao()

        // Адаптер с колбэком удаления
        adapter = BookingHistoryAdapter(
            onDeleteClick = { bookingWithCar ->
                deleteBookingFromHistory(bookingWithCar)
            }
        )

        rvHistory.layoutManager = LinearLayoutManager(this)
        rvHistory.adapter = adapter

        observeHistoryForCurrentUser()
    }

    private fun observeHistoryForCurrentUser() {
        val userId = AuthManager.currentUserId(this)

        if (userId == null) {
            // если почему-то попали сюда без логина — истории быть не может
            tvEmptyHistory.visibility = View.VISIBLE
            rvHistory.visibility = View.GONE
            tvEmptyHistory.text = "You have no past bookings.\nLog in to see your history."
            Toast.makeText(this, "Please log in to view booking history", Toast.LENGTH_SHORT).show()
            return
        }

        val nowUtc = System.currentTimeMillis()

        lifecycleScope.launch {
            // здесь используется персонифицированный метод DAO:
            // observePastForUser(userId, nowUtc)
            bookingDao.observePastForUser(userId, nowUtc).collect { list ->
                if (list.isEmpty()) {
                    tvEmptyHistory.visibility = View.VISIBLE
                    rvHistory.visibility = View.GONE
                } else {
                    tvEmptyHistory.visibility = View.GONE
                    rvHistory.visibility = View.VISIBLE
                    adapter.submit(list)
                }
            }
        }
    }

    private fun deleteBookingFromHistory(item: BookingWithCar) {
        lifecycleScope.launch {
            try {
                // предполагаем, что BookingWithCar содержит Booking внутри
                bookingDao.deleteById(item.booking.id)

                Toast.makeText(
                    this@BookingHistoryActivity,
                    "Booking removed from history",
                    Toast.LENGTH_SHORT
                ).show()
                // Ничего вручную обновлять не нужно: Flow из observePastForUser
                // сам перешлёт новый список в collect { ... }
            } catch (e: Exception) {
                Toast.makeText(
                    this@BookingHistoryActivity,
                    "Error while deleting booking",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
