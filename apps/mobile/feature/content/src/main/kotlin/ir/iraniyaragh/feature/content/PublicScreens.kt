package ir.iraniyaragh.feature.content

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.designsystem.EmptyState
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.NoticeCard
import ir.iraniyaragh.core.designsystem.SectionHeader
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel
import ir.iraniyaragh.core.model.ContactLink

@Composable
fun AboutRoute(
    onCategoriesClick: () -> Unit,
    onDoorsClick: () -> Unit,
    onContactClick: () -> Unit,
    onTermsClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AboutScreen(
        onCategoriesClick = onCategoriesClick,
        onDoorsClick = onDoorsClick,
        onContactClick = onContactClick,
        onTermsClick = onTermsClick,
        onPrivacyClick = onPrivacyClick,
        modifier = modifier,
    )
}

@Composable
fun AboutScreen(
    onCategoriesClick: () -> Unit,
    onDoorsClick: () -> Unit,
    onContactClick: () -> Unit,
    onTermsClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ArticlePage(
        title = stringResource(R.string.about_title),
        intro = stringResource(R.string.about_intro),
        modifier = modifier,
    ) {
        ArticleSection(
            title = stringResource(R.string.about_catalog_title),
            paragraphs = listOf(stringResource(R.string.about_catalog_body)),
            actionLabel = stringResource(R.string.about_catalog_action),
            onAction = onCategoriesClick,
        )
        ArticleSection(
            title = stringResource(R.string.about_doors_title),
            paragraphs = listOf(stringResource(R.string.about_doors_body)),
            actionLabel = stringResource(R.string.about_doors_action),
            onAction = onDoorsClick,
        )
        ArticleSection(
            title = stringResource(R.string.about_before_buy_title),
            paragraphs = listOf(stringResource(R.string.about_before_buy_body)),
            actionLabel = stringResource(R.string.about_terms_action),
            onAction = onTermsClick,
            secondaryActionLabel = stringResource(R.string.about_privacy_action),
            onSecondaryAction = onPrivacyClick,
        )
        ArticleSection(
            title = stringResource(R.string.about_contact_title),
            paragraphs = listOf(stringResource(R.string.about_contact_body)),
            actionLabel = stringResource(R.string.about_contact_action),
            onAction = onContactClick,
        )
    }
}

@Composable
fun ContactRoute(
    onLinkClick: (ContactLink) -> Unit,
    onHelpClick: () -> Unit,
    onOrdersClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: ContactViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ContactScreen(
        state = state,
        onReload = viewModel::load,
        onLinkClick = onLinkClick,
        onHelpClick = onHelpClick,
        onOrdersClick = onOrdersClick,
        modifier = modifier,
    )
}

@Composable
fun ContactScreen(
    state: PublicSupportUiState,
    onReload: () -> Unit,
    onLinkClick: (ContactLink) -> Unit,
    onHelpClick: () -> Unit,
    onOrdersClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ArticlePage(
        title = stringResource(R.string.contact_title),
        intro = stringResource(R.string.contact_intro),
        modifier = modifier,
    ) {
        if (state.isLoading && state.config == null) {
            LoadingRow()
        }
        state.error?.let { error ->
            ErrorRow(
                message = errorLabel(error, stringResource(R.string.contact_error)),
                onRetry = onReload,
            )
        }
        val links = state.config?.links.orEmpty()
        if (links.isEmpty() && !state.isLoading && state.error == null) {
            EmptyState(
                title = stringResource(R.string.contact_empty),
                message = stringResource(R.string.contact_empty_body),
            )
        } else if (links.isNotEmpty()) {
            ArticleSection(title = stringResource(R.string.contact_channels_title)) {
                links.forEach { link ->
                    ContactLinkCard(link = link, onClick = { onLinkClick(link) })
                }
            }
        }
        state.config?.let { config ->
            if (!config.helperEnabled) {
                NoticeCard(stringResource(R.string.contact_helper_off))
            }
            if (!config.returnsEnabled) {
                NoticeCard(stringResource(R.string.contact_returns_off))
            }
        }
        ArticleSection(
            title = stringResource(R.string.contact_help_title),
            paragraphs = listOf(stringResource(R.string.contact_help_body)),
            actionLabel = stringResource(R.string.contact_help_action),
            onAction = onHelpClick,
        )
        ArticleSection(
            title = stringResource(R.string.contact_orders_title),
            paragraphs = listOf(stringResource(R.string.contact_orders_body)),
            actionLabel = stringResource(R.string.contact_orders_action),
            onAction = onOrdersClick,
        )
    }
}

@Composable
fun HelpRoute(
    onContactClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HelpScreen(onContactClick = onContactClick, modifier = modifier)
}

@Composable
fun HelpScreen(
    onContactClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    ArticlePage(
        title = stringResource(R.string.help_title),
        intro = stringResource(R.string.help_intro),
        modifier = modifier,
    ) {
        helpTopics.forEachIndexed { index, topic ->
            HelpTopicCard(
                index = index + 1,
                topic = topic,
                expanded = expanded == topic.slug,
                onToggle = { expanded = if (expanded == topic.slug) null else topic.slug },
            )
        }
        ArticleSection(
            title = stringResource(R.string.help_contact_title),
            paragraphs = listOf(stringResource(R.string.help_contact_body)),
            actionLabel = stringResource(R.string.help_contact_action),
            onAction = onContactClick,
        )
    }
}

@Composable
fun PrivacyRoute(
    onContactClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PrivacyScreen(onContactClick = onContactClick, modifier = modifier)
}

@Composable
fun PrivacyScreen(
    onContactClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ArticlePage(
        title = stringResource(R.string.privacy_title),
        intro = stringResource(R.string.privacy_intro),
        modifier = modifier,
    ) {
        ArticleSection(
            title = stringResource(R.string.privacy_collected_title),
            bullets = listOf(
                stringResource(R.string.privacy_collected_mobile),
                stringResource(R.string.privacy_collected_delivery),
                stringResource(R.string.privacy_collected_orders),
            ),
        )
        ArticleSection(
            title = stringResource(R.string.privacy_storage_title),
            bullets = listOf(
                stringResource(R.string.privacy_storage_guest),
                stringResource(R.string.privacy_storage_session),
            ),
        )
        ArticleSection(
            title = stringResource(R.string.privacy_sharing_title),
            paragraphs = listOf(stringResource(R.string.privacy_sharing_body)),
        )
        ArticleSection(
            title = stringResource(R.string.privacy_rights_title),
            paragraphs = listOf(stringResource(R.string.privacy_rights_body)),
        )
        ArticleSection(
            title = stringResource(R.string.privacy_terms_title),
            paragraphs = listOf(stringResource(R.string.privacy_terms_body)),
            actionLabel = stringResource(R.string.privacy_contact_action),
            onAction = onContactClick,
        )
    }
}

@Composable
fun TermsRoute(
    onContactClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: ContactViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    TermsScreen(
        returnsEnabled = state.config?.returnsEnabled == true,
        onRetry = viewModel::load,
        error = state.error,
        onContactClick = onContactClick,
        modifier = modifier,
    )
}

@Composable
fun TermsScreen(
    returnsEnabled: Boolean,
    onRetry: () -> Unit,
    error: ir.iraniyaragh.core.common.AppError?,
    onContactClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ArticlePage(
        title = stringResource(R.string.terms_title),
        intro = stringResource(R.string.terms_intro),
        modifier = modifier,
    ) {
        error?.let {
            ErrorRow(
                message = errorLabel(it, stringResource(R.string.contact_error)),
                onRetry = onRetry,
            )
        }
        ArticleSection(
            title = stringResource(R.string.terms_identity_title),
            paragraphs = listOf(stringResource(R.string.terms_identity_body)),
        )
        ArticleSection(
            title = stringResource(R.string.terms_payment_title),
            bullets = listOf(
                stringResource(R.string.terms_payment_gateway),
                stringResource(R.string.terms_payment_server),
                stringResource(R.string.terms_payment_confirmation),
            ),
        )
        ArticleSection(
            title = stringResource(R.string.terms_delivery_title),
            bullets = listOf(
                stringResource(R.string.terms_delivery_options),
                stringResource(R.string.terms_delivery_cost),
            ),
        )
        ArticleSection(
            title = stringResource(R.string.terms_validity_title),
            paragraphs = listOf(stringResource(R.string.terms_validity_body)),
        )
        ArticleSection(
            title = stringResource(R.string.terms_returns_title),
            paragraphs = listOf(
                if (returnsEnabled) {
                    stringResource(R.string.terms_returns_body)
                } else {
                    stringResource(R.string.terms_returns_pending)
                },
            ),
        )
        ArticleSection(
            title = stringResource(R.string.terms_privacy_title),
            paragraphs = listOf(stringResource(R.string.terms_privacy_body)),
            actionLabel = stringResource(R.string.terms_contact_action),
            onAction = onContactClick,
        )
    }
}

@Composable
private fun ArticlePage(
    title: String,
    intro: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scale = designScale()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineMedium)
        Text(
            text = intro,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

@Composable
private fun ArticleSection(
    title: String,
    paragraphs: List<String> = emptyList(),
    bullets: List<String> = emptyList(),
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val scale = designScale()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(scale.spaceMd),
            verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
        ) {
            SectionHeader(title = title)
            paragraphs.forEach { paragraph ->
                Text(text = paragraph, style = MaterialTheme.typography.bodyMedium)
            }
            bullets.forEach { bullet ->
                Row(horizontalArrangement = Arrangement.spacedBy(scale.spaceXs)) {
                    Text("•", style = MaterialTheme.typography.bodyMedium)
                    Text(text = bullet, style = MaterialTheme.typography.bodyMedium)
                }
            }
            content?.invoke()
            if (actionLabel != null && onAction != null) {
                OutlinedButton(onClick = onAction, modifier = Modifier.fillMaxWidth()) {
                    Text(actionLabel)
                    Icon(
                        Icons.Filled.ChevronLeft,
                        contentDescription = null,
                        modifier = Modifier.padding(start = scale.spaceXxs),
                    )
                }
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                OutlinedButton(onClick = onSecondaryAction, modifier = Modifier.fillMaxWidth()) {
                    Text(secondaryActionLabel)
                }
            }
        }
    }
}

@Composable
private fun ContactLinkCard(link: ContactLink, onClick: () -> Unit) {
    val scale = designScale()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(scale.spaceSm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(scale.spaceSm),
        ) {
            Icon(
                imageVector = when (link.channel.lowercase()) {
                    "email", "mailto" -> Icons.Filled.Email
                    else -> Icons.Filled.Phone
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(link.label, style = MaterialTheme.typography.titleSmall)
                Text(
                    link.value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.Filled.ChevronLeft, contentDescription = null)
        }
    }
}

@Composable
private fun HelpTopicCard(
    index: Int,
    topic: HelpTopic,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val scale = designScale()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
    ) {
        Column(
            modifier = Modifier.padding(scale.spaceMd),
            verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = index.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = scale.spaceSm),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(topic.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        topic.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                )
            }
            if (expanded) {
                topic.sections.forEach { section ->
                    HelpSectionContent(section)
                }
                topic.faq.forEach { faq ->
                    Text(faq.question, style = MaterialTheme.typography.titleSmall)
                    Text(faq.answer, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun HelpSectionContent(section: HelpSection) {
    val scale = designScale()
    Text(section.heading, style = MaterialTheme.typography.titleSmall)
    section.paragraphs.forEach { paragraph ->
        Text(paragraph, style = MaterialTheme.typography.bodyMedium)
    }
    section.steps.forEachIndexed { index, step ->
        Row(horizontalArrangement = Arrangement.spacedBy(scale.spaceXs)) {
            Text("${index + 1}.", style = MaterialTheme.typography.bodyMedium)
            Text(step, style = MaterialTheme.typography.bodyMedium)
        }
    }
    section.bullets.forEach { bullet ->
        Row(horizontalArrangement = Arrangement.spacedBy(scale.spaceXs)) {
            Text("•", style = MaterialTheme.typography.bodyMedium)
            Text(bullet, style = MaterialTheme.typography.bodyMedium)
        }
    }
    section.note?.let { note ->
        NoticeCard(
            text = when (note.kind) {
                HelpNoteKind.Tip -> stringResource(R.string.help_note_tip, note.text)
                HelpNoteKind.Warning -> stringResource(R.string.help_note_warning, note.text)
                HelpNoteKind.Pending -> stringResource(R.string.help_note_pending, note.text)
            },
        )
    }
}
