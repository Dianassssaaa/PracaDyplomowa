package com.example.autorent

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.autorent.data.local.db.AppDatabase
import com.example.autorent.data.local.entity.Car
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted

class CarsViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = (app as AutoRentApp).db.carDao()

    // Диапазон цены (мин..макс) — строго типизируем Pair<Float, Float>
    private val priceRange: MutableStateFlow<Pair<Float, Float>> =
        MutableStateFlow(0f to 500f)

    // Публичный поток списка машин с фильтром по цене
    val cars: StateFlow<List<Car>> =
        combine(
            dao.observeAllActive(),        // Flow<List<Car>>
            priceRange                     // Flow<Pair<Float, Float>>
        ) { list: List<Car>, range: Pair<Float, Float> ->
            val (min, max) = range
            list.filter { car -> car.pricePerDay in min..max }   // ClosedFloatingPointRange<Float>
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = emptyList()
        )

    // Вызываешь из Activity при движении ползунка
    fun setPrice(min: Float, max: Float) {
        priceRange.value = min to max
    }
}
