package ir.iraniyaragh.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import coil3.request.ImageRequest
import ir.iraniyaragh.core.designsystem.designScale

@Composable
fun RemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
) {
    val displayUrl = ImageUrls.forDisplay(url)
    val description = contentDescription?.takeIf { it.isNotBlank() }
        ?: stringResource(ir.iraniyaragh.core.designsystem.R.string.image_content_description)
    var retryToken by remember(displayUrl) { mutableIntStateOf(0) }

    if (displayUrl == null) {
        ImageFallback(description, failed = true, onRetry = null, modifier = modifier)
        return
    }

    val context = LocalContext.current
    val request = remember(displayUrl, retryToken, context) {
        ImageRequest.Builder(context).data(displayUrl).build()
    }
    key(retryToken) {
        SubcomposeAsyncImage(
            model = request,
            contentDescription = description,
            modifier = modifier,
            contentScale = contentScale,
            alignment = alignment,
            loading = { ImageLoading(modifier = Modifier.fillMaxSize()) },
            success = { SubcomposeAsyncImageContent() },
            error = {
                ImageFallback(
                    description = description,
                    failed = true,
                    onRetry = { retryToken++ },
                    modifier = Modifier.fillMaxSize(),
                )
            },
        )
    }
}

@Composable
private fun ImageLoading(modifier: Modifier = Modifier) {
    val scale = designScale()
    Box(modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            modifier = Modifier.size(scale.spaceLg),
            strokeWidth = scale.spaceXxs,
        )
    }
}

@Composable
private fun ImageFallback(
    description: String,
    failed: Boolean,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    Box(
        modifier = modifier.semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(scale.spaceXs),
        ) {
            Image(
                painter = painterResource(if (failed) R.drawable.ic_image_error else R.drawable.ic_image_placeholder),
                contentDescription = null,
                modifier = Modifier.size(scale.spaceXl),
            )
            Text(
                text = stringResource(ir.iraniyaragh.core.designsystem.R.string.image_failed),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (onRetry != null) {
                TextButton(onClick = onRetry) {
                    Text(stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry))
                }
            }
        }
    }
}
