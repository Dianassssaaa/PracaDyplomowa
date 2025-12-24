package com.example.autorent.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cars")
data class Car(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val name: String,

    @ColumnInfo(name = "price_per_day")
    val pricePerDay: Float,

    val category: String,
    val transmission: String,

    @ColumnInfo(name = "has_ac")
    val hasAC: Boolean,

    @ColumnInfo(name = "is_active")
    val isActive: Boolean,

    @ColumnInfo(name = "image_name")
    val imageName: String? = null,

    @ColumnInfo(name = "is_popular")
    val isPopular: Boolean = false,

    @ColumnInfo(name = "popular_rank")
    val popularRank: Int? = null,

    // НОВОЕ поле
    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false
)
