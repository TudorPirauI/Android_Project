package com.example.nasaexplorer.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nasaexplorer.BuildConfig
import com.example.nasaexplorer.data.ApodDao
import com.example.nasaexplorer.data.NasaApi
import com.example.nasaexplorer.model.ApodModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val api: NasaApi,
    private val dao: ApodDao
) : ViewModel() {

    // Starea ecranului (Lista de poze)
    private val _apodList = MutableStateFlow<List<ApodModel>>(emptyList())
    val apodList: StateFlow<List<ApodModel>> = _apodList

    // Starea pentru încărcare (Loading spinner)
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    // Starea pentru text de căutare
    private val _searchText = MutableStateFlow("")
    val searchText: StateFlow<String> = _searchText

    // Lista filtrată bazată pe text de căutare
    val filteredApodList: StateFlow<List<ApodModel>> = combine(
        _apodList,
        _searchText
    ) { apodList, searchText ->
        if (searchText.isEmpty()) {
            apodList
        } else {
            apodList.filter { apod ->
                apod.title.contains(searchText, ignoreCase = true)
            }
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    // Lista de favorite (vine automat din baza de date)
    val favoriteList = dao.getFavorites().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    init {
        // Când pornește aplicația, descărcăm datele
        fetchApodList()
    }

    fun fetchApodList() {
        viewModelScope.launch {
            _isLoading.value = true
            Log.d("MainViewModel", "Starting to fetch APOD list...")
            try {
                // Use the API key from BuildConfig (set in gradle.properties)
                val apiKey = BuildConfig.NASA_API_KEY.ifEmpty { "DEMO_KEY" }
                Log.d("MainViewModel", "Using API key: ${apiKey.take(10)}...")

                // Request 20 random images
                val result = api.getApodList(apiKey, 20)
                Log.d("MainViewModel", "API returned ${'$'}{result.size} items")

                // Filter only images because APOD can return videos too
                val imagesOnly = result.filter { it.mediaType.equals("image", ignoreCase = true) }
                Log.d("MainViewModel", "Filtered images only: ${'$'}{imagesOnly.size} items")

                // If there are no images returned (rare), fall back to using the original result
                val usableResult = if (imagesOnly.isNotEmpty()) imagesOnly else result

                // Sincronizăm cu favoritele din baza de date
                val favoriteDates = favoriteList.value.map { it.date }.toSet()
                val updatedResult = usableResult.map { apod ->
                    apod.copy(isFavorite = favoriteDates.contains(apod.date))
                }

                _apodList.value = updatedResult
                Log.d("MainViewModel", "Successfully updated apodList with ${'$'}{updatedResult.size} items")
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error fetching APOD list", e)
                e.printStackTrace() // Aici am putea afișa o eroare în UI
            } finally {
                _isLoading.value = false
                Log.d("MainViewModel", "Finished loading, isLoading = false")
            }
        }
    }

    fun toggleFavorite(apod: ApodModel) {
        viewModelScope.launch {
            // Verificăm dacă există în baza de date
            val isCurrentlyFavorite = favoriteList.value.any { it.date == apod.date }

            if (isCurrentlyFavorite) {
                // Ștergem din baza de date
                dao.deleteApod(apod.date)
                // Actualizăm lista locală cu o copie nouă
                _apodList.value = _apodList.value.map { item ->
                    if (item.date == apod.date) {
                        item.copy(isFavorite = false)
                    } else {
                        item
                    }
                }
            } else {
                // Adăugăm în baza de date
                val newApod = apod.copy(isFavorite = true)
                dao.insertApod(newApod)
                // Actualizăm lista locală cu o copie nouă
                _apodList.value = _apodList.value.map { item ->
                    if (item.date == apod.date) {
                        item.copy(isFavorite = true)
                    } else {
                        item
                    }
                }
            }
        }
    }

    // Helper function pentru a găsi APOD după dată
    fun getApodByDate(date: String): ApodModel? {
        return _apodList.value.find { it.date == date }
    }

    // Funcție pentru actualizarea textului de căutare
    fun onSearchTextChange(text: String) {
        _searchText.value = text
    }

    // Funcție pentru a obține APOD pentru o dată specifică (Time Travel)
    fun fetchApodForDate(date: String) {
        viewModelScope.launch {
            _isLoading.value = true
            Log.d("MainViewModel", "Fetching APOD for date: $date")
            try {
                val apiKey = BuildConfig.NASA_API_KEY.ifEmpty { "DEMO_KEY" }
                val result = api.getApodByDate(apiKey, date)
                Log.d("MainViewModel", "API returned APOD for date: ${result.date}")

                // Sincronizăm cu favoritele din baza de date
                val favoriteDates = favoriteList.value.map { it.date }.toSet()
                val updatedResult = result.copy(isFavorite = favoriteDates.contains(result.date))

                // Creăm o listă cu un singur element
                _apodList.value = listOf(updatedResult)
                Log.d("MainViewModel", "Successfully updated apodList with specific date APOD")
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error fetching APOD for date: $date", e)
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }
}