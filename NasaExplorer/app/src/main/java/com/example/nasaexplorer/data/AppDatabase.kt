package com.example.nasaexplorer.data

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.nasaexplorer.model.ApodModel

@Database(entities = [ApodModel::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun apodDao(): ApodDao
}