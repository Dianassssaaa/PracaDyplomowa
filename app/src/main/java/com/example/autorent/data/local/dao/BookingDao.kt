package com.example.autorent.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.autorent.data.local.entity.Booking
import com.example.autorent.data.local.entity.BookingWithCar
import kotlinx.coroutines.flow.Flow

@Dao
interface BookingDao {

    // --- Вставка / удаление ---

    @Insert
    suspend fun insert(booking: Booking): Long

    @Query("DELETE FROM bookings WHERE id = :id")
    suspend fun deleteById(id: Long)

    // --- Полная история (глобально, только для отладки / сидов) ---

    @Transaction
    @Query(
        """
        SELECT * FROM bookings
        ORDER BY start_utc DESC
        """
    )
    suspend fun getHistory(): List<BookingWithCar>

    @Transaction
    @Query(
        """
        SELECT * FROM bookings
        ORDER BY start_utc DESC
        """
    )
    fun observeAllWithCar(): Flow<List<BookingWithCar>>

    // --- Пересечение дат (глобально по всем пользователям, для календаря) ---

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM bookings
            WHERE :from <= end_utc
              AND :to   >= start_utc
        )
        """
    )
    suspend fun hasOverlap(from: Long, to: Long): Boolean

    // --- Кол-во АКТИВНЫХ броней текущего пользователя ---

    @Query(
        """
        SELECT COUNT(*) FROM bookings
        WHERE end_utc >= :nowUtc
          AND user_id = :userId
        """
    )
    suspend fun countActive(nowUtc: Long, userId: Long): Int

    // --- Последняя АКТИВНАЯ бронь пользователя для экрана Booking ---

    @Query(
        """
        SELECT * FROM bookings
        WHERE user_id = :userId
          AND end_utc >= :nowUtc
        ORDER BY start_utc DESC
        LIMIT 1
        """
    )
    suspend fun getLastActiveBooking(userId: Long, nowUtc: Long): Booking?

    // --- Прошедшие брони пользователя (разовый запрос) ---

    @Transaction
    @Query(
        """
        SELECT * FROM bookings
        WHERE end_utc < :nowUtc
          AND user_id = :userId
        ORDER BY start_utc DESC
        """
    )
    suspend fun getPastBookingsWithCar(
        nowUtc: Long,
        userId: Long
    ): List<BookingWithCar>

    // --- Поиск конкретной брони пользователя (та же машина и те же даты) ---

    @Query(
        """
        SELECT * FROM bookings
        WHERE car_id    = :carId
          AND user_id   = :userId
          AND start_utc = :startUtc
          AND end_utc   = :endUtc
        LIMIT 1
        """
    )
    suspend fun getByCarAndDates(
        carId: Long,
        userId: Long,
        startUtc: Long,
        endUtc: Long
    ): Booking?

    // --- История прошедших бронирований пользователя (Flow для BookingHistoryActivity) ---

    @Transaction
    @Query(
        """
        SELECT * FROM bookings
        WHERE end_utc < :nowUtc
          AND user_id = :userId
        ORDER BY start_utc DESC
        """
    )
    fun observePastWithCar(
        nowUtc: Long,
        userId: Long
    ): Flow<List<BookingWithCar>>

    // То же самое, но с сигнатурой userId первым — именно этот метод
    // ты сейчас используешь в BookingHistoryActivity
    @Transaction
    @Query(
        """
        SELECT * FROM bookings
        WHERE user_id = :userId
          AND end_utc < :nowUtc
        ORDER BY start_utc DESC
        """
    )
    fun observePastForUser(
        userId: Long,
        nowUtc: Long
    ): Flow<List<BookingWithCar>>

    // --- Брони конкретной машины в диапазоне дат (для календаря доступности) ---

    @Query(
        """
        SELECT * FROM bookings
        WHERE car_id = :carId
          AND NOT (end_utc < :fromUtc OR start_utc > :toUtc)
        ORDER BY start_utc ASC
        """
    )
    suspend fun getForCarInRange(
        carId: Long,
        fromUtc: Long,
        toUtc: Long
    ): List<Booking>
}
