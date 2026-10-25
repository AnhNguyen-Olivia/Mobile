package com.example.jetpacknavigatepeopleroom
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {
    @Query("SELECT * FROM people ORDER BY id")
    fun getAll(): Flow<List<Person>>

    @Query("SELECT * FROM people WHERE id = :personId")
    suspend fun getById(personId: Int): Person?

    @Query("SELECT COUNT(*) FROM people")
    suspend fun count(): Int

    //Exercise
    @Query("SELECT * FROM people WHERE age > :minAge")
    fun getAdults(minAge: Int): Flow<List<Person>>

    @Insert
    suspend fun insertAll(people: List<Person>)
}