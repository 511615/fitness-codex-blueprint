package com.example.workoutapp.core.designsystem.component

import android.content.Context
import android.util.TypedValue
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.xmlpull.v1.XmlPullParser

@Composable
fun CatalogImage(
    imageAssetName: String?,
    placeholderLabel: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    aspectRatio: Float = 1.25f,
) {
    val context = LocalContext.current
    val resourceId =
        remember(context, imageAssetName) {
            resolveCatalogResourceId(
                context = context,
                imageAssetName = imageAssetName,
            )
        }

    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(20.dp))
                .aspectRatio(aspectRatio),
        contentAlignment = Alignment.Center,
    ) {
        if (resourceId != null) {
            Image(
                painter = painterResource(id = resourceId),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            CatalogPlaceholder(
                placeholderLabel = placeholderLabel,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private fun resolveCatalogResourceId(
    context: Context,
    imageAssetName: String?,
): Int? {
    val resourceId =
        imageAssetName
            ?.takeIf { it.isNotBlank() }
            ?.let { name ->
                context.resources.getIdentifier(name, "drawable", context.packageName)
            }
            ?.takeIf { it != 0 }
            ?: return null

    return if (context.isSupportedCatalogDrawable(resourceId)) {
        resourceId
    } else {
        null
    }
}

private fun Context.isSupportedCatalogDrawable(resourceId: Int): Boolean {
    val typedValue = TypedValue()
    resources.getValue(resourceId, typedValue, true)
    val path = typedValue.string?.toString().orEmpty()

    if (path.endsWith(".png", ignoreCase = true) ||
        path.endsWith(".jpg", ignoreCase = true) ||
        path.endsWith(".jpeg", ignoreCase = true) ||
        path.endsWith(".webp", ignoreCase = true)
    ) {
        return true
    }

    if (!path.endsWith(".xml", ignoreCase = true)) {
        return false
    }

    return runCatching {
        val parser = resources.getXml(resourceId)
        while (parser.eventType != XmlPullParser.START_TAG && parser.eventType != XmlPullParser.END_DOCUMENT) {
            parser.next()
        }
        parser.name == "vector"
    }.getOrDefault(false)
}

@Composable
private fun CatalogPlaceholder(
    placeholderLabel: String,
    modifier: Modifier = Modifier,
) {
    val colors =
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f),
        )
    Box(
        modifier =
            modifier.background(
                brush = Brush.linearGradient(colors = colors),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = placeholderLabel.ifBlank { "Catalog" }.take(1).uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
            )
            Text(
                text = placeholderLabel.ifBlank { "Catalog image coming soon" },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.92f),
                textAlign = TextAlign.Center,
            )
        }
    }
}
