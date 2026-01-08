package com.example.autorent.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.autorent.data.local.dao.BookingDao
import com.example.autorent.data.local.dao.CarDao
import com.example.autorent.data.local.dao.FavoriteDao
import com.example.autorent.data.local.dao.UserDao
import com.example.autorent.data.local.entity.Booking
import com.example.autorent.data.local.entity.Car
import com.example.autorent.data.local.entity.Favorite
import com.example.autorent.data.local.entity.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Random

@Database(
    entities = [
        Car::class,
        User::class,
        Booking::class,
        Favorite::class
    ],
    version = 6,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun carDao(): CarDao
    abstract fun userDao(): UserDao
    abstract fun bookingDao(): BookingDao
    abstract fun favoriteDao(): FavoriteDao   // 🔹 новый DAO

    companion object {
        private const val DB_NAME = "autorent.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { db ->
                        INSTANCE = db
                        startDemoBookingsSeeding(db)
                    }
            }
        }

        private fun startDemoBookingsSeeding(db: AppDatabase) {
            GlobalScope.launch(Dispatchers.IO) {
                try {
                    val bookingDao = db.bookingDao()
                    val carDao = db.carDao()

                    val existing = bookingDao.getHistory()
                    if (existing.isNotEmpty()) return@launch

                    val carIds: List<Long> = carDao.getAllIds()
                    if (carIds.isEmpty()) return@launch

                    val rnd = Random(42L)

                    val bookingsToInsert = mutableListOf<Booking>()

                    val baseCal = Calendar.getInstance().apply {
                        clear()
                        set(2025, Calendar.DECEMBER, 1, 0, 0, 0)
                        set(Calendar.MILLISECOND, 0)
                    }

                    for (carId in carIds) {
                        val shouldHaveBookings = rnd.nextInt(6) != 0
                        if (!shouldHaveBookings) continue

                        val monthsCount = 6

                        for (monthOffset in 0 until monthsCount) {
                            val cal = baseCal.clone() as Calendar
                            cal.add(Calendar.MONTH, monthOffset)

                            val year = cal.get(Calendar.YEAR)
                            val month = cal.get(Calendar.MONTH)
                            val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

                            val rangesCount = 1 + rnd.nextInt(3)

                            repeat(rangesCount) {

                                val length = 1 + rnd.nextInt(4)

                                val startDay =
                                    1 + rnd.nextInt((daysInMonth - length + 1).coerceAtLeast(1))

                                val startUtc = dayToMillisUtc(year, month, startDay)
                                val endUtc = dayToMillisUtc(year, month, startDay + length - 1)

                                bookingsToInsert += Booking(
                                    carId = carId,
                                    startUtc = startUtc,
                                    endUtc = endUtc
                                )
                            }
                        }
                    }

                    for (b in bookingsToInsert) {
                        bookingDao.insert(b)
                    }

                } catch (_: Exception) {
                }
            }
        }

        private fun dayToMillisUtc(year: Int, month: Int, day: Int): Long {
            val cal = Calendar.getInstance()
            cal.clear()
            cal.set(year, month, day, 0, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }
    }
}
