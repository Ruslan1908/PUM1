package com.example.kinoguru

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    onMovieClick: (String) -> Unit,
    userData: UserDataRepository,
    viewModel: LibraryViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val favorites by userData.favorites.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedGenre by viewModel.selectedGenre.collectAsState()
    val yearSort by viewModel.yearSort.collectAsState()
    var genreExpanded by remember { mutableStateOf(false) }
    var sortExpanded by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        cursorColor = MaterialTheme.colorScheme.primary
    )

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenSectionTitle("Biblioteka")

        OutlinedTextField(
            value = searchQuery,
            onValueChange = viewModel::setSearchQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            placeholder = { Text("Szukaj filmów w IMDb…") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExposedDropdownMenuBox(
                expanded = genreExpanded,
                onExpandedChange = { genreExpanded = it },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = selectedGenre ?: "Wszystkie gatunki",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Gatunek") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(genreExpanded) },
                    modifier = Modifier.menuAnchor(),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )
                ExposedDropdownMenu(expanded = genreExpanded, onDismissRequest = { genreExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Wszystkie gatunki") },
                        onClick = {
                            viewModel.setGenre(null)
                            genreExpanded = false
                        }
                    )
                    viewModel.availableGenres.forEach { genre ->
                        DropdownMenuItem(
                            text = { Text(genre) },
                            onClick = {
                                viewModel.setGenre(genre)
                                genreExpanded = false
                            }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = sortExpanded,
                onExpandedChange = { sortExpanded = it },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = when (yearSort) {
                        YearSortOrder.YEAR_ASC -> "Rok rosnąco"
                        YearSortOrder.YEAR_DESC -> "Rok malejąco"
                        YearSortOrder.NONE -> "Bez sortowania"
                    },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Sortowanie") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(sortExpanded) },
                    modifier = Modifier.menuAnchor(),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )
                ExposedDropdownMenu(expanded = sortExpanded, onDismissRequest = { sortExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Bez sortowania") },
                        onClick = {
                            viewModel.setYearSort(YearSortOrder.NONE)
                            sortExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Rok rosnąco") },
                        onClick = {
                            viewModel.setYearSort(YearSortOrder.YEAR_ASC)
                            sortExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Rok malejąco") },
                        onClick = {
                            viewModel.setYearSort(YearSortOrder.YEAR_DESC)
                            sortExpanded = false
                        }
                    )
                }
            }
        }

        when (val current = state) {
            is LibraryState.Loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            is LibraryState.Error -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Błąd: ${current.message}", color = MaterialTheme.colorScheme.error)
            }
            is LibraryState.Success -> {
                if (current.movies.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Brak filmów dla wybranych filtrów",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(current.movies, key = { it.id }) { movie ->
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
    }
}
