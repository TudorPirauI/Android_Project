package com.example.nasaexplorer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.nasaexplorer.model.ApodModel
import kotlinx.coroutines.flow.Flow

@Dao
interface ApodDao {
    @Query("SELECT * FROM apod_table")
    fun getFavorites(): Flow<List<ApodModel>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApod(apod: ApodModel)

    @Query("DELETE FROM apod_table WHERE date = :dateId")
    suspend fun deleteApod(dateId: String)
}