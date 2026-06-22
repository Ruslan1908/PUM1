package com.example.kinoguru

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun isValidImdbId(id: String): Boolean =
    id.startsWith("tt") && id.length > 2

sealed class LibraryState {
    object Loading : LibraryState()
    data class Success(val movies: List<Movie>) : LibraryState()
    data class Error(val message: String) : LibraryState()
}

class LibraryViewModel(
    private val repository: MovieRepository = MovieRepository()
) : ViewModel() {

    private val _allMovies = MutableStateFlow<List<Movie>>(emptyList())
    private val _state = MutableStateFlow<LibraryState>(LibraryState.Loading)
    val state: StateFlow<LibraryState> = _state.asStateFlow()

    val searchQuery = MutableStateFlow("")
    val selectedGenre = MutableStateFlow<String?>(null)
    val yearSort = MutableStateFlow(YearSortOrder.NONE)

    val availableGenres: List<String>
        get() = _allMovies.value.map { it.genre }.distinct().sorted()

    private var catalogLoaded = false
    private var searchJob: Job? = null

    init {
        loadMovies()
        viewModelScope.launch {
            searchQuery
                .debounce(400)
                .distinctUntilChanged()
                .collect { query ->
                    if (query.trim().isNotEmpty()) {
                        searchMovies(query.trim())
                    } else if (catalogLoaded) {
                        applyFilters()
                    }
                }
        }
        viewModelScope.launch {
            combine(selectedGenre, yearSort) { _, _ -> }.collect {
                applyFilters()
            }
        }
    }

    private fun loadMovies() {
        viewModelScope.launch(Dispatchers.Main) {
            try {
                _state.value = LibraryState.Loading
                val movies = async(Dispatchers.IO) { repository.fetchPopularMovies() }.await()
                _allMovies.value = movies
                catalogLoaded = true
                applyFilters()
            } catch (e: Exception) {
                _state.value = LibraryState.Error(e.message ?: "Błąd pobierania filmów")
            }
        }
    }

    private fun searchMovies(query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch(Dispatchers.Main) {
            try {
                _state.value = LibraryState.Loading
                val movies = async(Dispatchers.IO) { repository.searchMovies(query) }.await()
                _allMovies.value = movies
                applyFilters()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _state.value = LibraryState.Error(e.message ?: "Błąd wyszukiwania")
            }
        }
    }

    private fun applyFilters() {
        if (!catalogLoaded && searchQuery.value.isBlank()) return
        var result = _allMovies.value
        selectedGenre.value?.let { genre ->
            result = result.filter { it.genre.equals(genre, ignoreCase = true) }
        }
        result = when (yearSort.value) {
            YearSortOrder.YEAR_ASC -> result.sortedBy { it.year }
            YearSortOrder.YEAR_DESC -> result.sortedByDescending { it.year }
            YearSortOrder.NONE -> result
        }
        _state.value = LibraryState.Success(result)
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
        if (query.isBlank() && catalogLoaded) {
            loadMovies()
        }
    }

    fun setGenre(genre: String?) {
        selectedGenre.value = genre
    }

    fun setYearSort(order: YearSortOrder) {
        yearSort.value = order
    }
}

class FavoritesViewModel(
    private val repository: MovieRepository,
    private val userData: UserDataRepository
) : ViewModel() {

    private val _movies = MutableStateFlow<List<Movie>>(emptyList())
    val movies: StateFlow<List<Movie>> = _movies.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    init {
        viewModelScope.launch {
            userData.favorites.collect { ids ->
                val validIds = ids.filter(::isValidImdbId).toSet()
                if (validIds.isEmpty()) {
                    _movies.value = emptyList()
                    _loading.value = false
                    return@collect
                }
                _loading.value = true
                _movies.value = try {
                    withContext(Dispatchers.IO) {
                        repository.fetchMoviesByIds(validIds)
                    }
                } catch (_: Exception) {
                    emptyList()
                }
                _loading.value = false
            }
        }
    }

    companion object {
        fun factory(userData: UserDataRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                FavoritesViewModel(MovieRepository(), userData) as T
        }
    }
}

class HistoryViewModel(
    private val repository: MovieRepository,
    private val userData: UserDataRepository
) : ViewModel() {

    private val _resolvedHistory = MutableStateFlow<List<HistoryMovieItem>>(emptyList())
    val resolvedHistory: StateFlow<List<HistoryMovieItem>> = _resolvedHistory.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    init {
        viewModelScope.launch {
            userData.history.collect { entries ->
                val validEntries = entries.filter { isValidImdbId(it.movieId) }
                if (validEntries.isEmpty()) {
                    _resolvedHistory.value = emptyList()
                    _loading.value = false
                    return@collect
                }
                _loading.value = true
                val ids = validEntries.map { it.movieId }.toSet()
                val movies = try {
                    withContext(Dispatchers.IO) {
                        repository.fetchMoviesByIds(ids).associateBy { it.id }
                    }
                } catch (_: Exception) {
                    emptyMap()
                }
                _resolvedHistory.value = validEntries.mapNotNull { entry ->
                    movies[entry.movieId]?.let { movie ->
                        HistoryMovieItem(movie, entry.watchedAt)
                    }
                }
                _loading.value = false
            }
        }
    }

    companion object {
        fun factory(userData: UserDataRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                HistoryViewModel(MovieRepository(), userData) as T
        }
    }
}

sealed class MovieDetailsState {
    object Loading : MovieDetailsState()
    data class Success(
        val details: MovieDetails,
        val reviews: List<Review>,
        val similarMovies: List<Movie>
    ) : MovieDetailsState()
    data class Error(val message: String) : MovieDetailsState()
}

class MovieDetailsViewModel(
    private val repository: MovieRepository = MovieRepository()
) : ViewModel() {

    private val _state = MutableStateFlow<MovieDetailsState>(MovieDetailsState.Loading)
    val state: StateFlow<MovieDetailsState> = _state.asStateFlow()

    private var loadJob: Job? = null

    fun loadMovieDetails(movieId: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch(Dispatchers.Main) {
            try {
                _state.value = MovieDetailsState.Loading

                val detailsDeferred = async(Dispatchers.IO) { repository.fetchMovieDetails(movieId) }
                val reviewsDeferred = async(Dispatchers.IO) { repository.fetchMovieReviews(movieId) }
                val similarMoviesDeferred = async(Dispatchers.IO) { repository.fetchSimilarMovies(movieId) }

                val details = detailsDeferred.await()
                val reviews = reviewsDeferred.await()
                val similarMovies = similarMoviesDeferred.await()
                _state.value = MovieDetailsState.Success(details, reviews, similarMovies)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _state.value = MovieDetailsState.Error(e.message ?: "Błąd")
            }
        }
    }
}
