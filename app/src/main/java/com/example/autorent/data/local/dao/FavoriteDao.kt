package com.example.autorent.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.autorent.data.local.entity.Car
import com.example.autorent.data.local.entity.Favorite
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {

    /**
     * Добавить машину в избранное для конкретного пользователя.
     * Первичный ключ в таблице favorites — (user_id, car_id),
     * поэтому при повторном лайке IGNORE просто ничего не сделает.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(favorite: Favorite)

    /**
     * Удалить машину из избранного пользователя.
     */
    @Query(
        """
        DELETE FROM favorites
        WHERE user_id = :userId AND car_id = :carId
        """
    )
    suspend fun removeFavorite(userId: Long, carId: Long)

    /**
     * Наблюдать все избранные машины конкретного пользователя.
     * Используется в FavoritesActivity.
     */
    @Query(
        """
        SELECT c.* FROM cars c
        INNER JOIN favorites f ON f.car_id = c.id
        WHERE f.user_id = :userId
        ORDER BY c.name ASC
        """
    )
    fun observeFavoriteCars(userId: Long): Flow<List<Car>>

    /**
     * Проверка, находится ли машина в избранном у данного пользователя.
     * Используется для покраски сердечка на экране машины.
     */
    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM favorites
            WHERE user_id = :userId AND car_id = :carId
        )
        """
    )
    suspend fun isFavorite(userId: Long, carId: Long): Boolean
}
