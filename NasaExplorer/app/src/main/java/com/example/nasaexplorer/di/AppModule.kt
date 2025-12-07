package com.example.nasaexplorer.di

import android.content.Context
import androidx.room.Room
import com.example.nasaexplorer.data.ApodDao
import com.example.nasaexplorer.data.AppDatabase
import com.example.nasaexplorer.data.NasaApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    // 1. Configurare Retrofit (Internet)
    @Provides
    @Singleton
    fun provideRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://api.nasa.gov/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideNasaApi(retrofit: Retrofit): NasaApi {
        return retrofit.create(NasaApi::class.java)
    }

    // 2. Configurare Room (Baza de date)
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "nasa_database"
        ).build()
    }

    @Provides
    @Singleton
    fun provideApodDao(database: AppDatabase): ApodDao {
        return database.apodDao()
    }
}