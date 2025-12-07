package com.example.nasaexplorer.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

@Entity(tableName = "apod_table")
data class ApodModel(
    @PrimaryKey
    @SerializedName("date")
    val date: String,

    @SerializedName("title")
    val title: String,

    @SerializedName("explanation")
    val explanation: String,

    @SerializedName("url")
    val imageUrl: String,

    @SerializedName("media_type")
    val mediaType: String,

    var isFavorite: Boolean = false
)