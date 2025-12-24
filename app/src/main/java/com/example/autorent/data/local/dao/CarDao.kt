package com.example.autorent.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.autorent.data.local.entity.Car
import kotlinx.coroutines.flow.Flow

@Dao
interface CarDao {

    // --- Основные списки ---

    @Query("SELECT * FROM cars WHERE is_active = 1 ORDER BY price_per_day ASC")
    fun observeAllActive(): Flow<List<Car>>

    @Query("""
        SELECT * FROM cars
        WHERE is_active = 1
          AND price_per_day BETWEEN :min AND :max
        ORDER BY price_per_day ASC
    """)
    fun observeInPrice(min: Int, max: Int): Flow<List<Car>>

    // --- Списки для экранов категорий ---

    // All – 10 любых активных машин
    @Query("""
        SELECT * FROM cars
        WHERE is_active = 1
        ORDER BY price_per_day ASC, name ASC
        LIMIT :limit
    """)
    fun observeAllLimited(limit: Int = 10): Flow<List<Car>>

    // Конкретная категория (ECONOMY / SEDAN / CROSSOVER / PREMIUM и т.д.)
    @Query("""
        SELECT * FROM cars
        WHERE is_active = 1
          AND category = :category
        ORDER BY price_per_day ASC, name ASC
        LIMIT :limit
    """)
    fun observeByCategory(
        category: String,
        limit: Int = 10
    ): Flow<List<Car>>

    // --- Популярные ---

    @Query("""
        SELECT * FROM cars
        WHERE is_active = 1 AND is_popular = 1
        ORDER BY COALESCE(popular_rank, 2147483647), name ASC
        LIMIT :limit
    """)
    fun observePopular(limit: Int = 3): Flow<List<Car>>

    @Query("""
        SELECT * FROM cars
        WHERE is_active = 1 AND is_popular = 1
        ORDER BY COALESCE(popular_rank, 2147483647), name ASC
        LIMIT :limit
    """)
    suspend fun getPopularOnce(limit: Int = 3): List<Car>

    @Query("UPDATE cars SET is_popular = :isPopular, popular_rank = :rank WHERE id = :id")
    suspend fun updatePopularity(id: Long, isPopular: Boolean, rank: Int?)

    @Query("UPDATE cars SET is_popular = 1, popular_rank = :rank WHERE name = :name")
    suspend fun markPopularByName(name: String, rank: Int?)

    @Query("""
        UPDATE cars
        SET image_name = :imageName
        WHERE name = :name AND (image_name IS NULL OR image_name = '')
    """)
    suspend fun fillImageIfEmpty(name: String, imageName: String)

    // --- Сиды / вставки ---

    @Query("SELECT COUNT(*) FROM cars")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<Car>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(item: Car): Long

    // --- Доступные в диапазоне дат ---

    @Query("""
        SELECT * FROM cars c
        WHERE c.is_active = 1
          AND NOT EXISTS (
              SELECT 1 FROM bookings b
              WHERE b.car_id = c.id
                AND NOT (b.end_utc < :fromUtc OR b.start_utc > :toUtc)
          )
        ORDER BY c.price_per_day ASC
    """)
    fun observeAvailable(fromUtc: Long, toUtc: Long): Flow<List<Car>>

    @Query("SELECT * FROM cars WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Car?

    @Query("SELECT * FROM cars WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<Car?>

    @Query("SELECT * FROM cars WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): Car?

    // --- Избранные машины ---

    @Query("""
        SELECT * FROM cars
        WHERE is_active = 1
          AND is_favorite = 1
        ORDER BY name ASC
    """)
    fun observeFavorites(): Flow<List<Car>>

    @Query("UPDATE cars SET is_favorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    // --- Поиск по названию машины ---
    @Query("""
        SELECT * FROM cars
        WHERE is_active = 1
          AND LOWER(name) LIKE '%' || LOWER(:query) || '%'
        ORDER BY price_per_day ASC, name ASC
    """)
    fun searchByName(query: String): Flow<List<Car>>

    // --- Обновление машины (для лайков, картинок и т.п.) ---
    @Update
    suspend fun update(car: Car)

    // Для демо-заполнения броней: список всех id машин
    @androidx.room.Query("SELECT id FROM cars")
    suspend fun getAllIds(): List<Long>

}
