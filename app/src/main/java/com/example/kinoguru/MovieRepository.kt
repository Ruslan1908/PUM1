package com.example.kinoguru

import java.util.concurrent.ConcurrentHashMap

/**
 * Model danych reprezentujący film
 * @param id Identyfikator IMDb (np. tt0133093)
 * @param title Tytuł filmu
 * @param year Rok produkcji
 * @param rating Ocena filmu (0.0 - 10.0)
 * @param posterUrl URL plakatu z IMDb
 */
data class Movie(
    val id: String,
    val title: String,
    val year: Int,
    val rating: Double,
    val posterUrl: String,
    val genre: String
)

enum class YearSortOrder {
    NONE,
    YEAR_ASC,
    YEAR_DESC
}

enum class MovieVideoType {
    TRAILER,
    FULL_MOVIE,
    OFFICIAL_WATCH_OR_BUY
}

/**
 * Link wideo lub legalnego wynajmu / zakupu filmu.
 */
data class MovieVideoLink(
    val label: String,
    val url: String,
    val type: MovieVideoType
)

/**
 * Model danych zawierający szczegółowe informacje o filmie
 */
data class MovieDetails(
    val title: String,
    val director: String,
    val year: Int,
    val genre: String,
    val description: String,
    val videoLinks: List<MovieVideoLink> = emptyList()
)

/**
 * Model danych reprezentujący recenzję użytkownika
 */
data class Review(
    val author: String,
    val rating: Int,
    val comment: String
)

/**
 * Repozytorium pobierające dane z [imdbapi.dev](https://imdbapi.dev/).
 */
class MovieRepository(
    private val api: ImdbApiClient = ImdbApiClient()
) {
    private val cache = ConcurrentHashMap<String, Movie>()

    suspend fun fetchPopularMovies(): List<Movie> {
        val movies = api.fetchPopularMovies()
        cacheMovies(movies)
        return movies
    }

    suspend fun searchMovies(query: String): List<Movie> {
        val movies = api.searchMovies(query)
        cacheMovies(movies)
        return movies
    }

    fun getMovieById(movieId: String): Movie? = cache[movieId]

    suspend fun fetchMovieById(movieId: String): Movie? {
        cache[movieId]?.let { return it }
        return try {
            val json = api.fetchTitleDetails(movieId)
            val movie = Movie(
                id = json.optString("id"),
                title = json.optString("primaryTitle").ifBlank { json.optString("originalTitle") },
                year = json.optInt("startYear", 0),
                rating = json.optJSONObject("rating")?.optDouble("aggregateRating", 0.0) ?: 0.0,
                posterUrl = json.optJSONObject("primaryImage")?.optString("url").orEmpty(),
                genre = json.optJSONArray("genres")?.let { array ->
                    if (array.length() > 0) array.optString(0) else "Film"
                } ?: "Film"
            )
            cache[movie.id] = movie
            movie
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchMoviesByIds(ids: Set<String>): List<Movie> {
        val validIds = ids.filter(::isValidImdbId)
        val missing = validIds.filter { !cache.containsKey(it) }
        if (missing.isNotEmpty()) {
            try {
                cacheMovies(api.fetchMoviesByIds(missing))
            } catch (_: Exception) {
                missing.forEach { id -> fetchMovieById(id) }
            }
        }
        return validIds.mapNotNull { cache[it] }
    }

    suspend fun fetchMovieDetails(movieId: String): MovieDetails {
        val json = api.fetchTitleDetails(movieId)
        val videos = api.fetchVideos(movieId)
        val base = MovieDetails(
            title = json.optString("primaryTitle"),
            director = "Nieznany",
            year = json.optInt("startYear", 0),
            genre = "Film",
            description = "Brak opisu."
        )
        return base.fromImdbTitle(json, videos)
    }

    suspend fun fetchMovieReviews(movieId: String): List<Review> {
        val json = api.fetchTitleDetails(movieId)
        val rating = json.optJSONObject("rating")
        val aggregate = rating?.optDouble("aggregateRating", 0.0) ?: 0.0
        val voteCount = rating?.optInt("voteCount", 0) ?: 0
        val metacritic = json.optJSONObject("metacritic")
        val metaScore = metacritic?.optInt("score", 0) ?: 0

        val reviews = mutableListOf<Review>()
        if (aggregate > 0) {
            reviews += Review(
                author = "IMDb",
                rating = aggregate.toStars(),
                comment = "Ocena użytkowników IMDb: $aggregate / 10 ($voteCount głosów)."
            )
        }
        if (metaScore > 0) {
            reviews += Review(
                author = "Metacritic",
                rating = (metaScore / 20.0).toInt().coerceIn(1, 5),
                comment = "Wynik Metacritic: $metaScore / 100."
            )
        }
        return reviews
    }

    suspend fun fetchSimilarMovies(movieId: String): List<Movie> {
        val movies = api.fetchSimilarMovies(movieId)
        cacheMovies(movies)
        return movies
    }

    private fun cacheMovies(movies: List<Movie>) {
        movies.forEach { cache[it.id] = it }
    }

    private fun Double.toStars(): Int = when {
        this >= 9.0 -> 5
        this >= 7.5 -> 4
        this >= 6.0 -> 3
        this >= 4.0 -> 2
        else -> 1
    }
}
