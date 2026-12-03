package ir.iraniyaragh.feature.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.Persian
import ir.iraniyaragh.core.designsystem.EmptyState
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.SectionHeader
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel
import ir.iraniyaragh.core.ui.ImageUrls
import ir.iraniyaragh.core.ui.RemoteImage
import java.util.Locale

private val htmlCommentRegex = Regex("<!--[\\s\\S]*?-->")
private val unsafeHtmlBlockRegex = Regex(
    "<(script|style|iframe|object|embed|svg|video|audio|form)\\b[^>]*>[\\s\\S]*?</\\s*\\1\\s*>",
    RegexOption.IGNORE_CASE,
)
private val htmlTagRegex = Regex("</?\\s*([a-zA-Z][a-zA-Z0-9]*)\\b[^>]*>", RegexOption.IGNORE_CASE)
private val htmlTagAllowlist = setOf(
    "b", "strong", "i", "em", "u", "br", "p", "div", "blockquote", "code", "pre",
    "ul", "ol", "li", "h1", "h2", "h3", "h4", "h5", "h6", "table", "thead", "tbody", "tr", "td", "th",
)

@Composable
fun BlogListRoute(
    onPostClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: BlogListViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    BlogListScreen(
        state = state,
        onReload = { viewModel.load(state.page?.page ?: 1) },
        onNextPage = { state.page?.let { if (it.page < it.pages) viewModel.load(it.page + 1) } },
        onPostClick = onPostClick,
        modifier = modifier,
    )
}

@Composable
fun BlogDetailRoute(
    slug: String,
    modifier: Modifier = Modifier,
) {
    val viewModel: BlogDetailViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(slug) { viewModel.load(slug) }
    BlogDetailScreen(
        state = state,
        onReload = { viewModel.load(slug) },
        modifier = modifier,
    )
}

@Composable
fun ReviewsRoute(
    slug: String,
    modifier: Modifier = Modifier,
) {
    val viewModel: ReviewsViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(slug) { viewModel.load(slug) }
    ReviewsScreen(
        state = state,
        onSubmit = { viewModel.submit(slug) },
        onRating = viewModel::setRating,
        onTitle = viewModel::setTitle,
        onBody = viewModel::setBody,
        onReload = { viewModel.load(slug) },
        onDismissMessage = viewModel::dismissMessage,
        modifier = modifier,
    )
}

@Composable
fun BlogListScreen(
    state: BlogListUiState,
    onReload: () -> Unit,
    onNextPage: () -> Unit,
    onPostClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    Column(
        modifier = modifier.fillMaxSize().padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        Text(stringResource(R.string.blog_title), style = MaterialTheme.typography.headlineMedium)
        if (state.isLoading) LoadingRow()
        state.error?.let {
            ErrorRow(
                message = errorLabel(it, stringResource(R.string.content_error)),
                onRetry = onReload,
            )
        }
        val items = state.page?.items.orEmpty()
        if (items.isEmpty() && !state.isLoading && state.error == null) {
            EmptyState(
                title = stringResource(R.string.blog_empty),
                actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry),
                onAction = onReload,
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
            ) {
                items(items, key = { it.slug }) { post ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(scale.spaceMd),
                            verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
                        ) {
                            post.cover?.let { cover ->
                                RemoteImage(
                                    url = ImageUrls.forDisplay(cover.url),
                                    contentDescription = cover.alt,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(scale.cardImageHeight)
                                        .clip(RoundedCornerShape(scale.radiusSm)),
                                )
                            }
                            Text(post.title, style = MaterialTheme.typography.titleMedium)
                            Text(post.excerpt, style = MaterialTheme.typography.bodyMedium)
                            Text(Persian.toPersianDigits(post.publishedAt), style = MaterialTheme.typography.bodySmall)
                            Button(onClick = { onPostClick(post.slug) }, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.blog_read))
                            }
                        }
                    }
                }
            }
            val page = state.page
            if (page != null && page.page < page.pages) {
                OutlinedButton(onClick = onNextPage, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.content_next_page))
                }
            }
        }
    }
}

@Composable
fun BlogDetailScreen(
    state: BlogDetailUiState,
    onReload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        if (state.isLoading) LoadingRow()
        state.error?.let {
            ErrorRow(
                message = errorLabel(it, stringResource(R.string.content_error)),
                onRetry = onReload,
            )
        }
        val post = state.post
        if (post == null) {
            if (!state.isLoading && state.error == null) {
                EmptyState(
                    title = stringResource(R.string.blog_empty),
                    actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry),
                    onAction = onReload,
                )
            }
        } else {
            Text(post.post.title, style = MaterialTheme.typography.headlineMedium)
            post.post.cover?.let { cover ->
                RemoteImage(
                    url = ImageUrls.forDisplay(cover.url),
                    contentDescription = cover.alt,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(scale.heroHeight)
                        .clip(RoundedCornerShape(scale.radiusLg)),
                )
            }
            Text(Persian.toPersianDigits(post.post.publishedAt), style = MaterialTheme.typography.bodySmall)
            post.redirectSlug?.let {
                Text(stringResource(R.string.blog_redirect_notice, it))
            }
            Text(
                text = AnnotatedString.fromHtml(sanitizeHtml(post.bodyHtml)),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (post.sources.isNotEmpty()) {
                SectionHeader(title = stringResource(R.string.blog_sources))
                post.sources.forEach { source ->
                    Text("${source.title}: ${source.url}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun ReviewsScreen(
    state: ReviewsUiState,
    onSubmit: () -> Unit,
    onRating: (Int) -> Unit,
    onTitle: (String) -> Unit,
    onBody: (String) -> Unit,
    onReload: () -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        Text(stringResource(R.string.reviews_title), style = MaterialTheme.typography.headlineMedium)
        val page = state.page
        if (page != null) {
            val average = page.summary.average?.let {
                Persian.toPersianDigits(String.format(Locale.US, "%.1f", it))
            } ?: "-"
            Text(stringResource(R.string.reviews_count, page.summary.count, average))
        }
        state.error?.let { error ->
            val validationMessage = state.validationMessageKey?.takeIf { error.kind == AppErrorKind.VALIDATION }
            ErrorRow(
                message = if (validationMessage != null) {
                    stringResource(validationMessage)
                } else {
                    errorLabel(error, stringResource(R.string.reviews_error))
                },
                onRetry = if (validationMessage != null) onSubmit else onReload,
            )
        }
        state.messageKey?.let { key ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(scale.spaceMd)) {
                    Text(stringResource(key))
                    OutlinedButton(onClick = onDismissMessage) {
                        Text(stringResource(R.string.content_ok))
                    }
                }
            }
        }
        val eligibility = state.eligibility
        val ownReview = eligibility?.review
        if (ownReview != null || eligibility?.canReview == true) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(scale.spaceMd),
                    verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
                ) {
                    Text(
                        if (ownReview != null) stringResource(R.string.reviews_form_edit) else stringResource(R.string.reviews_form_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(stringResource(R.string.reviews_rating, state.rating))
                    Row(horizontalArrangement = Arrangement.spacedBy(scale.spaceSm)) {
                        (1..5).forEach { value ->
                            OutlinedButton(onClick = { onRating(value) }, enabled = !state.isSubmitting) {
                                Text(Persian.toPersianDigits(value.toString()))
                            }
                        }
                    }
                    OutlinedTextField(
                        value = state.title,
                        onValueChange = onTitle,
                        label = { Text(stringResource(R.string.reviews_title_field)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !state.isSubmitting,
                    )
                    OutlinedTextField(
                        value = state.body,
                        onValueChange = onBody,
                        label = { Text(stringResource(R.string.reviews_body_field)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        enabled = !state.isSubmitting,
                    )
                    Button(
                        onClick = onSubmit,
                        modifier = Modifier.fillMaxWidth().height(scale.touchTarget),
                        enabled = !state.isSubmitting,
                    ) {
                        Text(stringResource(R.string.reviews_submit))
                    }
                }
            }
        } else if (eligibility != null) {
            Text(stringResource(R.string.reviews_not_eligible, Persian.toPersianDigits(eligibility.reason)))
        }
        val items = page?.items.orEmpty()
        if (items.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.reviews_empty),
                actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry),
                onAction = onReload,
            )
        }
        items.forEach { review ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(scale.spaceMd),
                    verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
                ) {
                    Text("${review.authorName} · ${Persian.toPersianDigits(review.rating.toString())}/5")
                    review.title?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
                    Text(review.body, style = MaterialTheme.typography.bodyMedium)
                    review.staffReply?.let { Text(stringResource(R.string.reviews_staff_reply, it)) }
                    Text(Persian.toPersianDigits(review.publishedAt), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

private fun sanitizeHtml(html: String): String {
    val withoutComments = htmlCommentRegex.replace(html, "")
    val withoutBlocks = unsafeHtmlBlockRegex.replace(withoutComments, "")
    val safe = htmlTagRegex.replace(withoutBlocks) { match ->
        val tag = match.groupValues[1].lowercase()
        if (tag !in htmlTagAllowlist) {
            ""
        } else {
            val name = when (tag) {
                "strong" -> "b"
                "em" -> "i"
                else -> tag
            }
            if (match.value.startsWith("</")) "</$name>" else "<$name>"
        }
    }
    return safe.replace(Regex("""\n[ \t]*\n(?:[ \t]*\n)+"""), "\n\n").trim()
}
