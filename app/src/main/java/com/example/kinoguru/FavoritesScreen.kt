package com.example.kinoguru

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry

@Composable
fun FavoritesScreen(
    onMovieClick: (String) -> Unit,
    userData: UserDataRepository,
    viewModel: FavoritesViewModel
) {
    val movies by viewModel.movies.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val favorites by userData.favorites.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenSectionTitle("Ulubione")

        when {
            loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            movies.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Brak ulubionych filmów.\nKliknij ♥ w bibliotece lub w szczegółach filmu.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(movies, key = { it.id }) { movie ->
                    MovieItem(
                        movie = movie,
                        onClick = { onMovieClick(movie.id) },
                        isFavorite = movie.id in favorites,
                        onFavoriteClick = { userData.toggleFavorite(movie.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun favoritesViewModel(
    backStackEntry: NavBackStackEntry,
    userData: UserDataRepository
): FavoritesViewModel = viewModel(
    viewModelStoreOwner = backStackEntry,
    factory = FavoritesViewModel.factory(userData)
)
