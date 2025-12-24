package com.example.autorent.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bookings",
    indices = [
        Index(value = ["car_id"]),
        Index(value = ["start_utc"]),
        Index(value = ["user_id"]) // 🔹 чтобы быстро искать брони пользователя
    ],
    foreignKeys = [
        ForeignKey(
            entity = Car::class,
            parentColumns = ["id"],
            childColumns = ["car_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Booking(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "car_id")
    val carId: Long,

    // 🔹 Владелец брони.
    //    Для "системных" бронирований (чисто для занятых дат в календаре)
    //    оставляем null.
    @ColumnInfo(name = "user_id")
    val userId: Long? = null,

    // начало брони (UTC millis, включительно)
    @ColumnInfo(name = "start_utc")
    val startUtc: Long,

    // конец брони (UTC millis, включительно)
    @ColumnInfo(name = "end_utc")
    val endUtc: Long,

    // просто время создания — удобно для истории/отладки
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
