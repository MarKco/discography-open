package com.ilsecondodasinistra.discography.feature.artist

import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_separation
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_records
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_real_name
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_more
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_members
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_main
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_less
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_groups
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_credits
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_back
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.Res
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylDisc
import com.ilsecondodasinistra.discography.core.model.ArtistAppearance
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.ui.CatalogImage
import com.ilsecondodasinistra.discography.core.ui.CreditRecordsSheet
import com.ilsecondodasinistra.discography.core.ui.RecordCover
import com.ilsecondodasinistra.discography.core.ui.SectionTitle
import com.ilsecondodasinistra.discography.core.ui.sharedCover

@Composable
internal fun ArtistScreen(
    viewModel: ArtistViewModel,
    onBack: () -> Unit,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    onKpiSettings: () -> Unit,
    onSeparationClick: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // The records behind a tapped role or collaborator.
    var sheet by remember { mutableStateOf<CreditSheet?>(null) }
    val artist = state.artist
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val mainTitle = stringResource(Res.string.feature_artist_main)
    val creditsTitle = stringResource(Res.string.feature_artist_credits)
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        artist?.imagePath?.let { path ->
            CatalogImage(
                path, null,
                Modifier.fillMaxWidth().aspectRatio(1f).graphicsLayer { alpha = 0.45f }.blur(56.dp),
            )
            Box(
                Modifier.fillMaxWidth().aspectRatio(1f).background(
                    Brush.verticalGradient(0f to Color.Transparent, 1f to MaterialTheme.colorScheme.background),
                ),
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 56.dp, bottom = bottom + 24.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "header") {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    val imageModifier = Modifier.size(168.dp).shadow(20.dp, CircleShape).clip(CircleShape)
                    if (artist?.imagePath != null) {
                        CatalogImage(artist.imagePath, artist.name, imageModifier)
                    } else {
                        VinylDisc(Modifier.size(168.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(artist?.name.orEmpty(), style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
                    artist?.realName?.takeIf { it != artist.name }?.let {
                        Text(
                            stringResource(Res.string.feature_artist_real_name, it),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val count = state.asMainArtist.size + state.inCredits.size
                    if (!state.loading) {
                        Text(
                            pluralStringResource(Res.plurals.feature_artist_records, count, count),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    ArtistListeningSummary(state.listening)
                    artist?.profile?.let { Profile(it) }
                    artist?.members?.takeIf { it.isNotEmpty() }?.let {
                        Info(stringResource(Res.string.feature_artist_members), it.joinToString(", "))
                    }
                    artist?.groups?.takeIf { it.isNotEmpty() }?.let {
                        Info(stringResource(Res.string.feature_artist_groups), it.joinToString(", "))
                    }
                    FilledTonalButton(onClick = { artist?.let { onSeparationClick(it.id) } }, modifier = Modifier.padding(top = 16.dp)) {
                        Icon(Icons.Rounded.Hub, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.feature_artist_separation))
                    }
                    ArtistKpiSection(state, onKpiSettings)
                    ArtistCollectionCard(
                        records = (state.asMainArtist + state.inCredits).distinctBy { it.record.key }.size,
                        collectionSize = state.collectionSize,
                    )
                    ArtistDecadesCard(state.asMainArtist)
                    ArtistListeningCard(state.listening, onRecordClick)
                }
            }
            appearances(mainTitle, state.asMainArtist, onRecordClick)
            appearances(creditsTitle, state.inCredits, onRecordClick)
            // After the records: the roles and collaborators are a closer look, not the first thing to see.
            item(span = { GridItemSpan(maxLineSpan) }, key = "roles") {
                ArtistRolesCard(state.roles) { title, records -> sheet = CreditSheet(title, records) }
            }
            item(span = { GridItemSpan(maxLineSpan) }, key = "collaborators") {
                ArtistCollaboratorsCard(
                    state.collaborators,
                    onNameClick = onArtistClick,
                    onOpen = { sheet = CreditSheet(it.person.name, it.records, it.person.id) },
                )
            }
        }
        FilledTonalIconButton(
            onClick = onBack,
            modifier = Modifier.statusBarsPadding().padding(12.dp).size(44.dp),
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.feature_artist_back))
        }
    }
    sheet?.let { current ->
        CreditRecordsSheet(
            title = current.title,
            records = current.records,
            artistId = current.artistId,
            onDismiss = { sheet = null },
            onArtistClick = { sheet = null; onArtistClick(it) },
            onSeparationClick = { sheet = null; onSeparationClick(it) },
            onRecordClick = { sheet = null; onRecordClick(it) },
        )
    }
}

/** What the sheet of a tapped role or collaborator shows; [artistId] > 0 adds the buttons to that person's page and separation. */
private data class CreditSheet(val title: String, val records: List<RecordSummary>, val artistId: Long = 0)

@Composable
private fun Profile(text: String) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.padding(top = 16.dp).animateContentSize().clickable { expanded = !expanded }) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = if (expanded) Int.MAX_VALUE else 4,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            stringResource(if (expanded) Res.string.feature_artist_less else Res.string.feature_artist_more),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun Info(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun LazyGridScope.appearances(title: String, items: List<ArtistAppearance>, onRecordClick: (String) -> Unit) {
    if (items.isEmpty()) return
    item(span = { GridItemSpan(maxLineSpan) }, key = "title-$title") {
        SectionTitle(title, Modifier.padding(start = 0.dp), top = 20.dp)
    }
    items(items, key = { "$title-${it.record.key}" }) { appearance ->
        val record = appearance.record
        Column(Modifier.clip(RoundedCornerShape(16.dp)).clickable { onRecordClick(record.key) }) {
            RecordCover(
                record.cover, null,
                Modifier.fillMaxWidth().aspectRatio(1f).sharedCover(record.key).clip(RoundedCornerShape(16.dp)),
            )
            Text(
                record.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                listOfNotNull((record.originalYear ?: record.year)?.toString(), record.artist.takeIf { !appearance.isMainArtist })
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (appearance.roles.isNotEmpty()) {
                Text(
                    appearance.roles.joinToString(", "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
