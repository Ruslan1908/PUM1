package com.example.kinoguru

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.core.net.toUri
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri

/**
 * Główny ekran szczegółów filmu
 * Wyświetla szczegóły filmu, recenzje i podobne filmy
 * Obsługuje stany: Loading, Success, Error
 * 
 * @param movieId ID wybranego filmu
 * @param onBackClick Callback wywoływany przy kliknięciu przycisku wstecz
 * @param viewModel ViewModel zarządzający stanem ekranu
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieDetailsScreen(
    movieId: String,
    onBackClick: () -> Unit,
    onRecommendedMovieClick: (String) -> Unit,
    userData: UserDataRepository,
    viewModel: MovieDetailsViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val favorites by userData.favorites.collectAsState()
    val notes by userData.notes.collectAsState()
    val isFavorite = movieId in favorites
    val currentNote = notes[movieId] ?: ""

    LaunchedEffect(movieId) {
        viewModel.loadMovieDetails(movieId)
        userData.recordWatch(movieId)
    }
    
    val screenTitle = when (val currentState = state) {
        is MovieDetailsState.Success -> currentState.details.title
        else -> "Szczegóły filmu"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AppLogoBar()

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text(screenTitle, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Wstecz")
                        }
                    },
                    actions = {
                        IconButton(onClick = { userData.toggleFavorite(movieId) }) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isFavorite) "Usuń z ulubionych" else "Dodaj do ulubionych",
                                tint = if (isFavorite) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
            when (state) {
                // Stan ładowania - wyświetlany wskaznik postępu
                is MovieDetailsState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(64.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Ładowanie danych...")
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Pobieranie szczegółów, recenzji i polecanych filmów...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
                
                // Stan sukcesu - wyświetlane wszystkie dane
                is MovieDetailsState.Success -> {
                    val successState = state as MovieDetailsState.Success
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item(key = "details") {
                            DetailsSection(details = successState.details)
                        }

                        item(key = "notes") {
                            UserNoteSection(
                                initialNote = currentNote,
                                onSaveNote = { note -> userData.saveNote(movieId, note) }
                            )
                        }

                        item(key = "video") {
                            VideoSection(details = successState.details)
                        }

                        if (successState.reviews.isEmpty()) {
                            item(key = "reviews_empty") {
                                Text(
                                    "Brak dostępnych ocen.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            item(key = "reviews_header") {
                                ReviewsSectionHeader()
                            }
                            items(successState.reviews, key = { it.author }) { review ->
                                ReviewItem(review = review)
                            }
                        }

                        if (successState.similarMovies.isNotEmpty()) {
                            item(key = "similar") {
                                SimilarMoviesSection(
                                    movies = successState.similarMovies,
                                    onMovieClick = onRecommendedMovieClick
                                )
                            }
                        }
                    }
                }
                
                // Stan błędu - wyświetlany komunikat
                is MovieDetailsState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "Błąd: ${(state as MovieDetailsState.Error).message}",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }
        }
    }
}


/**
 * Sekcja wyświetlająca szczegóły filmu (reżyser, rok, gatunek, opis)
 */
@Composable
fun DetailsSection(details: MovieDetails) {
    KinoCard(modifier = Modifier) {
        Text(
            text = "Opis",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(12.dp))
        InfoRow(label = "Reżyser:", value = details.director)
        InfoRow(label = "Rok produkcji:", value = details.year.toString())
        InfoRow(label = "Gatunek:", value = details.genre)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = details.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Sekcja notatki użytkownika
 */
@Composable
fun UserNoteSection(
    initialNote: String,
    onSaveNote: (String) -> Unit
) {
    var noteText by remember(initialNote) { mutableStateOf(initialNote) }
    var isEditing by remember { mutableStateOf(false) }

    KinoCard(modifier = Modifier) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Moja notatka",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = {
                    if (isEditing) {
                        onSaveNote(noteText)
                    }
                    isEditing = !isEditing
                }) {
                    Icon(
                        imageVector = if (isEditing) Icons.Default.Save else Icons.Default.Edit,
                        contentDescription = if (isEditing) "Zapisz" else "Edytuj",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (isEditing) {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Wpisz tutaj swoją notatkę...") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            } else {
                Text(
                    text = noteText.ifBlank { "Brak notatki dla tego filmu. Kliknij ikonę edycji, aby ją dodać." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (noteText.isBlank()) {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
}

private fun openExternalLink(context: android.content.Context, url: String, chooserTitle: String) {
    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}

/**
 * Sekcja z zwiastunem, pełnym filmem (YouTube) lub legalnym wynajmem / zakupem.
 */
@Composable
fun VideoSection(details: MovieDetails) {
    val context = LocalContext.current

    if (details.videoLinks.isEmpty()) return

    KinoCard(modifier = Modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "🎬 ${details.title}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Zwiastuny na YouTube. Gdy brak pełnego filmu — wynajem i zakup u legalnych dystrybutorów (JustWatch).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            details.videoLinks.forEach { link ->
                when (link.type) {
                    MovieVideoType.OFFICIAL_WATCH_OR_BUY -> VideoButton(
                        label = link.label,
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Default.ShoppingCart,
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        onClick = {
                            openExternalLink(
                                context,
                                link.url,
                                "Gdzie legalnie obejrzeć lub kupić?"
                            )
                        }
                    )
                    else -> VideoButton(
                        label = link.label,
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Default.PlayArrow,
                        onClick = {
                            openExternalLink(context, link.url, "Oglądaj na YouTube")
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun VideoButton(
    label: String,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Default.PlayArrow,
    containerColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    contentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onPrimary,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = contentColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Wiersz informacji - wyświetla etykietę i wartość
 */
@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(120.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
        )
    }
}

@Composable
fun SectionLoadingCard(message: String) {
    KinoCard(modifier = Modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = MaterialTheme.colorScheme.primary
            )
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun ReviewsSectionHeader() {
    Text(
        text = "Recenzje",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}

/**
 * Element pojedynczej recenzji
 */
@Composable
fun ReviewItem(review: Review) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                RoundedCornerShape(8.dp)
            )
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = review.author,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "⭐", fontSize = 14.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${review.rating}/5",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = review.comment,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SimilarMoviesSection(
    movies: List<Movie>,
    onMovieClick: (String) -> Unit
) {
    if (movies.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { movies.size })

    KinoCard(modifier = Modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Polecane",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Przesuń palcem · kliknij kartę, aby przejść do filmu",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
                pageSpacing = 12.dp,
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) { page ->
                SimilarMovieItem(
                    movie = movies[page],
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onMovieClick(movies[page].id) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(movies.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .size(if (selected) 10.dp else 7.dp)
                            .background(
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                                },
                                shape = CircleShape
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun SimilarMovieItem(
    movie: Movie,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PosterImage(
                posterUrl = movie.posterUrl,
                contentDescription = "Plakat filmu ${movie.title}",
                modifier = Modifier.background(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    RoundedCornerShape(8.dp)
                ),
                sizeDp = 100.dp
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Rok: ${movie.year}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "⭐", fontSize = 14.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = movie.rating.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
