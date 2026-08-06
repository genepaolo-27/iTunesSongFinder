package com.example.itunessongfinder

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SongFinderApp() }
    }
}

@Composable
private fun SongFinderApp() {
    var darkTheme by remember { mutableStateOf(true) }
    MaterialTheme(colorScheme = if (darkTheme) BlueBlackDarkColors else BlueBlackLightColors) {
        Surface(modifier = Modifier.fillMaxSize()) {
            SongSearchScreen(
                darkTheme = darkTheme,
                onToggleTheme = { darkTheme = !darkTheme }
            )
        }
    }
}

private val BlueBlackDarkColors = androidx.compose.material3.darkColorScheme(
    primary = Color(0xFF4DA3FF),
    onPrimary = Color(0xFF001B3A),
    primaryContainer = Color(0xFF063A73),
    onPrimaryContainer = Color(0xFFD8E9FF),
    secondary = Color(0xFF82B1E8),
    secondaryContainer = Color(0xFF102A46),
    onSecondaryContainer = Color(0xFFD5E6FF),
    tertiary = Color(0xFF79D8FF),
    tertiaryContainer = Color(0xFF07394D),
    onTertiaryContainer = Color(0xFFC7F0FF),
    background = Color(0xFF070B14),
    onBackground = Color(0xFFE6EDF7),
    surface = Color(0xFF0D1420),
    onSurface = Color(0xFFE6EDF7),
    surfaceVariant = Color(0xFF1B2737),
    onSurfaceVariant = Color(0xFFC2D0E2)
)

private val BlueBlackLightColors = androidx.compose.material3.lightColorScheme(
    primary = Color(0xFF075CC4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E8FF),
    onPrimaryContainer = Color(0xFF001B3A),
    secondary = Color(0xFF315E8D),
    secondaryContainer = Color(0xFFD8E8FA),
    tertiary = Color(0xFF00657F),
    tertiaryContainer = Color(0xFFC1EEFF),
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF17202B),
    surface = Color(0xFFF7F9FC),
    onSurface = Color(0xFF17202B),
    surfaceVariant = Color(0xFFDEE7F1),
    onSurfaceVariant = Color(0xFF414A56)
)

@Composable
private fun SongSearchScreen(darkTheme: Boolean, onToggleTheme: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val store = remember { SongStore(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var queryError by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<Track>>(emptyList()) }
    var selectedTrack by remember { mutableStateOf<Track?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var favorites by remember { mutableStateOf(store.loadFavorites()) }
    var showFavorites by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf(store.loadHistory()) }
    var lyricsState by remember { mutableStateOf<LyricsUiState?>(null) }

    fun search() {
        val term = query.trim()
        if (term.isBlank()) {
            queryError = true
            error = null
            return
        }
        queryError = false
        history = store.addHistory(term)
        scope.launch {
            isLoading = true
            error = null
            results = emptyList()
            selectedTrack = null
            try {
                results = ITunesApi.service.search(term).results
                selectedTrack = results.firstOrNull()
                if (results.isEmpty()) error = "No songs found. Try another search."
            } catch (_: Exception) {
                error = "Could not reach iTunes. Check your internet connection and try again."
            } finally {
                isLoading = false
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("  iTunes Song Search", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onToggleTheme) {
                    Icon(if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode, contentDescription = null)
                    Text(if (darkTheme) " Light" else " Dark")
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    if (it.isNotBlank()) queryError = false
                },
                label = { Text("Song title and/or artist") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = queryError,
                supportingText = {
                    if (queryError) Text("Please enter a song title or artist.")
                }
            )
            Button(onClick = { search() }, enabled = !isLoading, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Search, contentDescription = null)
                Text("  Search")
            }
            OutlinedButton(
                onClick = {
                    query = ""
                    queryError = false
                    results = emptyList()
                    selectedTrack = null
                    error = null
                    lyricsState = null
                },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Text("  Reset search")
            }
            TextButton(onClick = { showFavorites = !showFavorites }) {
                Icon(if (showFavorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = null)
                Text(if (showFavorites) " Hide favorites" else " Favorites (${favorites.size})")
            }
        }

        if (history.isNotEmpty()) {
            item {
                Text("Recent searches", fontWeight = FontWeight.SemiBold)
                Row {
                    history.take(3).forEach { term ->
                        TextButton(onClick = { query = term; search() }) { Text(term) }
                    }
                }
            }
        }

        if (isLoading) item { CircularProgressIndicator(modifier = Modifier.padding(24.dp)) }
        if (error != null) item { Text(error!!, color = MaterialTheme.colorScheme.error) }

        selectedTrack?.let { track ->
            item {
                Text("Selected song", fontWeight = FontWeight.SemiBold)
                SongCard(
                    track = track,
                    isFavorite = favorites.any { it.trackId == track.trackId },
                    onFavorite = {
                        favorites = store.toggleFavorite(track)
                    },
                    isLyricsVisible = lyricsState?.title == track.trackName && lyricsState?.artist == track.artistName,
                    onLoadLyrics = {
                        val artist = track.artistName
                        val title = track.trackName
                        if (artist == null || title == null) {
                            lyricsState = LyricsUiState(error = "Artist or song title is unavailable.")
                        } else {
                            lyricsState = LyricsUiState(isLoading = true, title = title, artist = artist)
                            scope.launch {
                                try {
                                    val lyrics = LyricsApi.service.getLyrics(artist, title).lyrics
                                    lyricsState = if (lyrics.isNullOrBlank()) {
                                        LyricsUiState(title = title, artist = artist, error = "Lyrics were not found for this song.")
                                    } else {
                                        LyricsUiState(title = title, artist = artist, lyrics = lyrics)
                                    }
                                } catch (_: Exception) {
                                    lyricsState = LyricsUiState(title = title, artist = artist, error = "Lyrics are unavailable for this song.")
                                }
                            }
                        }
                    },
                    onHideLyrics = {
                        lyricsState = null
                    }
                )
            }
        }

        lyricsState?.let { state ->
            item { LyricsCard(state) }
        }

        if (showFavorites) {
            item { Text("Your favorites (${favorites.size})", fontWeight = FontWeight.SemiBold) }
            if (favorites.isEmpty()) {
                item { Text("No favorites saved yet. Tap Save on a song you like.") }
            } else {
                items(favorites, key = { "favorite-${it.trackId ?: it.trackName.orEmpty()}" }) { track ->
                    ResultRow(track = track, selected = track.trackId == selectedTrack?.trackId) {
                        selectedTrack = track
                        lyricsState = null
                    }
                }
            }
        }

        if (results.isNotEmpty()) {
            item { Text("Results (${results.size})", fontWeight = FontWeight.SemiBold) }
            items(results, key = { it.trackId ?: it.trackName.orEmpty() }) { track ->
                ResultRow(track = track, selected = track.trackId == selectedTrack?.trackId) {
                    selectedTrack = track
                    lyricsState = null
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SongCard(
    track: Track,
    isFavorite: Boolean,
    onFavorite: () -> Unit,
    isLyricsVisible: Boolean,
    onLoadLyrics: () -> Unit,
    onHideLyrics: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val previewUrl = track.previewUrl
    var isPreviewPlaying by remember(previewUrl) { mutableStateOf(false) }
    val player = remember(previewUrl) { ExoPlayer.Builder(context).build() }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { isPreviewPlaying = isPlaying }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            track.artworkUrl100?.replace("100x100bb", "600x600bb")?.let { imageUrl ->
                AsyncImage(
                    model = imageUrl,
                    contentDescription = "Album cover for ${track.trackName}",
                    modifier = Modifier.size(220.dp),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.height(12.dp))
            }
            Text(track.trackName ?: "Unknown Title", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(track.artistName ?: "Unknown Artist")
            Text("${track.collectionName ?: "Unknown Album"} • ${track.releaseDate?.take(10) ?: "Unknown Date"}")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (previewUrl != null) {
                    Button(onClick = {
                        if (player.isPlaying) player.pause() else {
                            if (player.currentMediaItem == null || player.playbackState == Player.STATE_ENDED) {
                                player.setMediaItem(MediaItem.fromUri(previewUrl))
                                player.prepare()
                            }
                            player.play()
                        }
                    }) {
                        Icon(if (isPreviewPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                        Text(if (isPreviewPlaying) " Pause" else " Play preview")
                    }
                }
                Button(onClick = onFavorite) {
                    Icon(if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = null)
                    Text(if (isFavorite) " Saved" else " Save")
                }
            }
            Row {
                TextButton(onClick = if (isLyricsVisible) onHideLyrics else onLoadLyrics) {
                    Icon(Icons.Filled.LibraryMusic, contentDescription = null)
                    Text(if (isLyricsVisible) " Hide lyrics" else " Lyrics")
                }
                if (track.trackViewUrl != null) {
                    TextButton(onClick = { openUrl(context, track.trackViewUrl) }) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null)
                        Text(" iTunes")
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricsCard(state: LyricsUiState) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Lyrics", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (state.title != null) Text("${state.title} — ${state.artist}")
            Spacer(Modifier.height(8.dp))
            when {
                state.isLoading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    Text("  Loading lyrics...")
                }
                state.error != null -> Text(state.error, color = MaterialTheme.colorScheme.error)
                state.lyrics != null -> Text(state.lyrics)
            }
        }
    }
}

@Composable
private fun ResultRow(track: Track, selected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = track.artworkUrl100,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                contentScale = ContentScale.Crop
            )
            Icon(
                Icons.Filled.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 8.dp)
            )
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(track.trackName ?: "Unknown Title", fontWeight = FontWeight.SemiBold)
                Text(track.artistName ?: "Unknown Artist")
                Text(track.collectionName ?: "Unknown Album", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun openUrl(context: Context, url: String) {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

class SongStore(context: Context) {
    private val preferences = context.getSharedPreferences("song_finder", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val favoritesType = object : TypeToken<List<Track>>() {}.type
    private val historyType = object : TypeToken<List<String>>() {}.type

    fun loadFavorites(): List<Track> = read("favorites", favoritesType)
    fun loadHistory(): List<String> = read("history", historyType)

    fun toggleFavorite(track: Track): List<Track> {
        val current = loadFavorites().toMutableList()
        val existing = current.indexOfFirst { it.trackId == track.trackId }
        if (existing >= 0) current.removeAt(existing) else current.add(0, track)
        save("favorites", current)
        return current
    }

    fun addHistory(query: String): List<String> {
        val updated = (listOf(query) + loadHistory().filterNot { it.equals(query, ignoreCase = true) }).take(5)
        save("history", updated)
        return updated
    }

    private fun <T> read(key: String, type: java.lang.reflect.Type): T {
        val json = preferences.getString(key, null) ?: return gson.fromJson("[]", type)
        return gson.fromJson(json, type)
    }

    private fun save(key: String, value: Any) {
        preferences.edit().putString(key, gson.toJson(value)).apply()
    }
}

data class SearchResponse(val results: List<Track> = emptyList())
data class LyricsResponse(val lyrics: String?)
data class LyricsUiState(
    val isLoading: Boolean = false,
    val title: String? = null,
    val artist: String? = null,
    val lyrics: String? = null,
    val error: String? = null
)

data class Track(
    val trackId: Long?,
    val trackName: String?,
    val artistName: String?,
    val collectionName: String?,
    val releaseDate: String?,
    val artworkUrl100: String?,
    val previewUrl: String?,
    val trackViewUrl: String?
)

interface ITunesService {
    @GET("search")
    suspend fun search(
        @Query("term") term: String,
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 10
    ): SearchResponse
}

interface LyricsService {
    @GET("v1/{artist}/{title}")
    suspend fun getLyrics(
        @retrofit2.http.Path("artist") artist: String,
        @retrofit2.http.Path("title") title: String
    ): LyricsResponse
}

object ITunesApi {
    val service: ITunesService by lazy {
        Retrofit.Builder()
            .baseUrl("https://itunes.apple.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ITunesService::class.java)
    }
}

object LyricsApi {
    val service: LyricsService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.lyrics.ovh/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(LyricsService::class.java)
    }
}
