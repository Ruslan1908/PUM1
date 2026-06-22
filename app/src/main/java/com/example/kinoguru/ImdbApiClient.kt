package com.example.kinoguru

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Klient HTTP dla darmowego API [imdbapi.dev](https://imdbapi.dev/).
 */
class ImdbApiClient(
    private val baseUrl: String = "https://api.imdbapi.dev"
) {
    fun fetchPopularMovies(limit: Int = 50): List<Movie> {
        val json = get("/titles?types=MOVIE&sortBy=SORT_BY_POPULARITY&limit=$limit")
        return parseTitlesArray(json.optJSONArray("titles"))
    }

    fun searchMovies(query: String, limit: Int = 50): List<Movie> {
        val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8.name())
        val json = get("/search/titles?query=$encoded&limit=$limit")
        return parseTitlesArray(json.optJSONArray("titles"))
    }

    fun fetchTitleDetails(titleId: String): JSONObject =
        get("/titles/$titleId")

    fun fetchSimilarMovies(titleId: String, limit: Int = 5): List<Movie> {
        val details = fetchTitleDetails(titleId)
        val genres = details.optJSONArray("genres")?.toStringList().orEmpty()
        if (genres.isEmpty()) {
            return fetchPopularMovies(limit + 1).filter { it.id != titleId }.take(limit)
        }
        val genreParam = genres.first()
        val encodedGenre = URLEncoder.encode(genreParam, Charsets.UTF_8.name())
        val json = get("/titles?types=MOVIE&genres=$encodedGenre&sortBy=SORT_BY_POPULARITY&limit=${limit + 3}")
        return parseTitlesArray(json.optJSONArray("titles"))
            .filter { it.id != titleId }
            .take(limit)
    }

    fun fetchVideos(titleId: String, limit: Int = 5): List<MovieVideoLink> {
        val json = get("/titles/$titleId/videos?pageSize=$limit")
        val videos = json.optJSONArray("videos") ?: return emptyList()
        val links = mutableListOf<MovieVideoLink>()
        for (index in 0 until videos.length()) {
            val video = videos.optJSONObject(index) ?: continue
            val videoId = video.optString("id")
            if (videoId.isBlank()) continue
            val name = video.optString("name").ifBlank { "Wideo IMDb" }
            val type = video.optString("type", "other")
            val linkType = when {
                type.contains("trailer", ignoreCase = true) -> MovieVideoType.TRAILER
                else -> MovieVideoType.TRAILER
            }
            links += MovieVideoLink(
                label = name,
                url = "https://www.imdb.com/video/$videoId/",
                type = linkType
            )
        }
        return links
    }

    fun fetchMoviesByIds(ids: List<String>): List<Movie> {
        if (ids.isEmpty()) return emptyList()
        return ids.chunked(5).flatMap { chunk ->
            val params = chunk.joinToString("&") { id ->
                "titleIds=${URLEncoder.encode(id, Charsets.UTF_8.name())}"
            }
            val json = get("/titles:batchGet?$params")
            parseTitlesArray(json.optJSONArray("titles"))
        }
    }

    private fun parseTitlesArray(array: JSONArray?): List<Movie> {
        if (array == null) return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                array.optJSONObject(index)?.let { title ->
                    parseMovie(title)?.let(::add)
                }
            }
        }
    }

    private fun parseMovie(json: JSONObject): Movie? {
        val id = json.optString("id")
        if (id.isBlank()) return null

        val title = json.optString("primaryTitle")
            .ifBlank { json.optString("originalTitle") }
            .ifBlank { return null }

        val year = json.optInt("startYear", 0)
        val rating = json.optJSONObject("rating")?.optDouble("aggregateRating", 0.0) ?: 0.0
        val posterUrl = json.optJSONObject("primaryImage")?.optString("url").orEmpty()
        val genre = json.optJSONArray("genres")?.toStringList()?.firstOrNull() ?: "Film"

        return Movie(
            id = id,
            title = title,
            year = year,
            rating = rating,
            posterUrl = posterUrl,
            genre = genre
        )
    }

    private fun get(path: String): JSONObject {
        val connection = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
        }

        return try {
            val code = connection.responseCode
            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream ?: connection.inputStream
            }
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw ImdbApiException("Błąd API ($code): $body")
            }
            if (body.isBlank()) JSONObject() else JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun JSONArray.toStringList(): List<String> = buildList {
        for (index in 0 until length()) {
            optString(index).takeIf { it.isNotBlank() }?.let(::add)
        }
    }
}

class ImdbApiException(message: String) : Exception(message)

fun MovieDetails.fromImdbTitle(json: JSONObject, videoLinks: List<MovieVideoLink>): MovieDetails {
    val title = json.optString("primaryTitle")
        .ifBlank { json.optString("originalTitle") }
        .ifBlank { title }

    val director = json.optJSONArray("directors")
        ?.optJSONObject(0)
        ?.optString("displayName")
        ?.ifBlank { "Nieznany" }
        ?: "Nieznany"

    val year = json.optInt("startYear", year)
    val genre = json.optJSONArray("genres")?.let { array ->
        buildList {
            for (index in 0 until array.length()) {
                array.optString(index).takeIf { it.isNotBlank() }?.let(::add)
            }
        }.joinToString(", ")
    }.orEmpty().ifBlank { genre }

    val description = json.optString("plot").ifBlank { description }

    val imdbLink = MovieVideoLink(
        label = "Strona filmu na IMDb",
        url = "https://www.imdb.com/title/${json.optString("id")}/",
        type = MovieVideoType.OFFICIAL_WATCH_OR_BUY
    )

    val allLinks = (videoLinks + imdbLink).distinctBy { it.url }

    return copy(
        title = title,
        director = director,
        year = year,
        genre = genre,
        description = description,
        videoLinks = allLinks
    )
}
