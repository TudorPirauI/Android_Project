package com.example.nasaexplorer.ui.screens

import android.app.WallpaperManager
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.example.nasaexplorer.ui.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    date: String,
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit
) {
    // Găsim APOD-ul după dată
    val apodList by viewModel.apodList.collectAsState()
    val favoriteList by viewModel.favoriteList.collectAsState(initial = emptyList())

    // Căutăm în ambele liste
    val apod = apodList.find { it.date == date }
        ?: favoriteList.find { it.date == date }

    if (apod == null) {
        // Dacă nu găsim APOD-ul, afișăm un mesaj de eroare
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Details") },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("APOD not found")
            }
        }
        return
    }

    // Verificăm dacă este favorit
    var isFavorite by remember { mutableStateOf(apod.isFavorite) }

    // Actualizăm starea când se schimbă lista de favorite
    LaunchedEffect(favoriteList) {
        isFavorite = favoriteList.any { it.date == date } || apod.isFavorite
    }

    // State pentru wallpaper loading
    var isSettingWallpaper by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // ========== TEXT-TO-SPEECH SETUP ==========
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsInitialized by remember { mutableStateOf(false) }

    // Initialize TextToSpeech
    val textToSpeech = remember {
        TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsInitialized = true
            }
        }
    }

    // Configure TTS language and settings
    LaunchedEffect(ttsInitialized) {
        if (ttsInitialized) {
            textToSpeech.language = Locale.US
            textToSpeech.setSpeechRate(1.0f)
            textToSpeech.setPitch(1.0f)
        }
    }

    // Cleanup TTS when leaving the screen
    DisposableEffect(Unit) {
        onDispose {
            if (textToSpeech.isSpeaking) {
                textToSpeech.stop()
            }
            textToSpeech.shutdown()
        }
    }

    // TTS toggle function
    val toggleTextToSpeech: () -> Unit = toggleTextToSpeech@{
        if (!ttsInitialized) {
            Toast.makeText(
                context,
                "Text-to-Speech is initializing...",
                Toast.LENGTH_SHORT
            ).show()
            return@toggleTextToSpeech
        }

        if (isSpeaking) {
            // Stop speaking
            textToSpeech.stop()
            isSpeaking = false
        } else {
            // Start speaking
            val speechText = "${apod.title}. ${apod.explanation}"
            val result = textToSpeech.speak(
                speechText,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "APOD_SPEECH"
            )

            if (result == TextToSpeech.SUCCESS) {
                isSpeaking = true

                // Set up listener to update state when speech completes
                textToSpeech.setOnUtteranceProgressListener(
                    object : android.speech.tts.UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            // Speech started
                        }

                        override fun onDone(utteranceId: String?) {
                            isSpeaking = false
                        }

                        override fun onError(utteranceId: String?) {
                            isSpeaking = false
                        }
                    }
                )
            } else {
                Toast.makeText(
                    context,
                    "Failed to start Text-to-Speech",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    // ========== END TTS SETUP ==========

    // Funcție pentru setarea wallpaper-ului
    val setWallpaper: () -> Unit = {
        coroutineScope.launch {
            isSettingWallpaper = true
            try {
                withContext(Dispatchers.IO) {
                    // Folosim Coil pentru a descărca imaginea
                    val imageLoader = context.imageLoader
                    val request = ImageRequest.Builder(context)
                        .data(apod.imageUrl)
                        .allowHardware(false) // Bitmap-ul hardware nu poate fi folosit cu WallpaperManager
                        .build()

                    val result = imageLoader.execute(request)
                    val bitmap = (result.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap

                    if (bitmap != null) {
                        val wallpaperManager = WallpaperManager.getInstance(context)
                        wallpaperManager.setBitmap(bitmap)

                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context,
                                "Wallpaper set successfully!",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else {
                        throw Exception("Failed to load bitmap")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        "Failed to set wallpaper: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } finally {
                isSettingWallpaper = false
            }
        }
    }

    // Funcție pentru share
    val shareApod: () -> Unit = {
        try {
            val shareText = "Check out this NASA Astronomy Picture of the Day!\n\n" +
                    "${apod.title}\n" +
                    "Date: ${apod.date}\n\n" +
                    "${apod.imageUrl}"

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "NASA APOD: ${apod.title}")
                putExtra(Intent.EXTRA_TEXT, shareText)
            }

            context.startActivity(Intent.createChooser(shareIntent, "Share via"))
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Failed to share: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    // Wallpaper button
                    IconButton(
                        onClick = setWallpaper,
                        enabled = !isSettingWallpaper
                    ) {
                        if (isSettingWallpaper) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Set as wallpaper"
                            )
                        }
                    }

                    // Share button
                    IconButton(onClick = shareApod) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share"
                        )
                    }

                    // Favorite button
                    IconButton(
                        onClick = {
                            viewModel.toggleFavorite(apod)
                        }
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                            tint = if (isFavorite) Color.Red else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            // Imaginea la lățime completă
            AsyncImage(
                model = apod.imageUrl,
                contentDescription = apod.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            )

            // Titlu
            Text(
                text = apod.title,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(16.dp)
            )

            // Data
            Text(
                text = apod.date,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // ========== EXPLANATION WITH TTS BUTTON ==========
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Explanation",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )

                // Text-to-Speech button
                IconButton(
                    onClick = toggleTextToSpeech,
                    enabled = ttsInitialized
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = if (isSpeaking) "Stop reading" else "Read explanation",
                        tint = if (isSpeaking) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
            }

            // Explicația (scrollable)
            Text(
                text = apod.explanation,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

