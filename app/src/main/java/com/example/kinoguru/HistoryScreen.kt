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
fun HistoryScreen(
    onMovieClick: (String) -> Unit,
    userData: UserDataRepository,
    viewModel: HistoryViewModel
) {
    val entries by viewModel.resolvedHistory.collectAsState()
    val loading by viewModel.loading.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenSectionTitle("Historia oglądania")

        when {
            loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            entries.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Historia jest pusta.\nOtwórz szczegóły filmu, aby dodać wpis.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(entries, key = { it.movie.id }) { entry ->
                    MovieItem(
                        movie = entry.movie,
                        onClick = { onMovieClick(entry.movie.id) },
                        subtitle = "Oglądano: ${formatWatchDate(entry.watchedAt)}"
                    )
                }
            }
        }
    }
}

@Composable
fun historyViewModel(
    backStackEntry: NavBackStackEntry,
    userData: UserDataRepository
): HistoryViewModel = viewModel(
    viewModelStoreOwner = backStackEntry,
    factory = HistoryViewModel.factory(userData)
)

data class HistoryMovieItem(
    val movie: Movie,
    val watchedAt: Long
)
