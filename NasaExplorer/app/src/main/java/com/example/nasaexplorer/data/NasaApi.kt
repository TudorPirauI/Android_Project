package com.example.nasaexplorer.data

import com.example.nasaexplorer.model.ApodModel
import retrofit2.http.GET
import retrofit2.http.Query

interface NasaApi {
    @GET("planetary/apod")
    suspend fun getApodList(
        @Query("api_key") apiKey: String,
        @Query("count") count: Int
    ): List<ApodModel>

    @GET("planetary/apod")
    suspend fun getApodByDate(
        @Query("api_key") apiKey: String,
        @Query("date") date: String
    ): ApodModel
}