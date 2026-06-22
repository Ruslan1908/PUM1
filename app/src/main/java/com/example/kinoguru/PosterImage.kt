package com.example.kinoguru

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Scale

/**
 * Ładuje miniaturę plakatu z ograniczeniem rozmiaru (bez dekodowania pełnego JPG na UI).
 */
@Composable
fun PosterImage(
    posterUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 80.dp
) {
    val context = LocalContext.current
    val canLoadImage = posterUrl.startsWith("file:") || posterUrl.startsWith("http")

    if (!canLoadImage) {
        PosterPlaceholder(modifier = modifier.size(sizeDp))
        return
    }

    val sizePx = (sizeDp.value * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)

    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(posterUrl.replace(" ", "%20"))
            .size(sizePx)
            .scale(Scale.FILL)
            .crossfade(true)
            .build(),
        contentDescription = contentDescription,
        modifier = modifier.size(sizeDp),
        contentScale = ContentScale.Crop
    )
}

@Composable
fun PosterPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
            RoundedCornerShape(8.dp)
        ),
        contentAlignment = Alignment.Center
    ) {
        Text("", style = MaterialTheme.typography.headlineSmall)
    }
}

fun createPosterImageLoader(context: Context) =
    coil.ImageLoader.Builder(context)
        .crossfade(true)
        .build()
