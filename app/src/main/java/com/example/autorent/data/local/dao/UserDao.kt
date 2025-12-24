package com.example.autorent.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.autorent.data.local.entity.User

@Dao
interface UserDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: User): Long

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun findByEmail(email: String): User?

    @Query("SELECT * FROM users WHERE email = :email AND password_hash = :hash LIMIT 1")
    suspend fun auth(email: String, hash: String): User?

    @Query("UPDATE users SET email = :newEmail WHERE id = :userId")
    suspend fun updateEmail(userId: Long, newEmail: String): Int

    @Query("UPDATE users SET password_hash = :newHash WHERE id = :userId")
    suspend fun updatePasswordHash(userId: Long, newHash: String): Int

    @Query("UPDATE users SET name = :newName WHERE id = :userId")
    suspend fun updateName(userId: Long, newName: String): Int

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): User?

    @Query("SELECT * FROM users LIMIT 1")
    suspend fun getAny(): User?

    @Update
    suspend fun update(user: User)

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getByEmail(email: String): User?
}
