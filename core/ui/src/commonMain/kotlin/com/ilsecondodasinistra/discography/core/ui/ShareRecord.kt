package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_share_copied
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_share_copy
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_share_listening
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_share_open
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_share_send
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_share_text
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_share_text_track
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_share_title
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylDisc
import com.ilsecondodasinistra.discography.core.designsystem.component.LocalHazeState
import com.ilsecondodasinistra.discography.core.designsystem.component.glass
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.SideTrack
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The card is laid out in dp at 3 px per dp: 360 × 450 dp = a 1080 × 1350 picture, the 4:5 that chats and feeds show whole. */
private const val CARD_DENSITY = 3f
private val CARD_WIDTH = 360.dp
private val CARD_HEIGHT = 450.dp

/**
 * The picture that is shared: the cover with its record peeking out of the sleeve on the cover's own colors, the title, the artist and, when
 * the record is on the turntable, "In ascolto" and the song if it is known ([track]).
 */
@Composable
fun RecordShareCard(record: RecordSummary, playing: Boolean, track: SideTrack?, modifier: Modifier = Modifier) {
    val colors = rememberCoverColors(record.cover?.path)
    // The cover's own colour tints the card; the text colour follows what is behind it.
    val background = lerp(colors.backdrop, colors.accent, 0.35f)
    val bottom = lerp(background, Color.Black, 0.22f)
    val onBackground = if (background.luminance() > 0.45f) Color(0xFF1B1B1F) else Color.White
    Box(
        modifier
            .size(CARD_WIDTH, CARD_HEIGHT)
            .background(Brush.verticalGradient(listOf(background, bottom))),
    ) {
        // Everything in one column. The texts are measured first and the sleeve takes what is left, so a long title or a long artist makes the
        // picture smaller, never cut: nothing runs over the signature at the bottom.
        Column(Modifier.fillMaxSize().padding(horizontal = 28.dp).padding(top = 24.dp, bottom = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                // The sleeve is centred; its record slides out of the right side, over the margin.
                Box(Modifier.heightIn(max = 232.dp).fillMaxHeight().aspectRatio(1f)) {
                    VinylDisc(Modifier.fillMaxHeight().aspectRatio(1f).align(Alignment.CenterEnd).offset(x = 52.dp), labelColor = colors.accent)
                    // Whole, never cropped: a wide or tall cover shows its own proportions inside the square.
                    CatalogImage(
                        record.cover?.path,
                        null,
                        Modifier.fillMaxSize().shadow(14.dp, RoundedCornerShape(6.dp)).clip(RoundedCornerShape(6.dp)),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            if (playing) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Three still bars: a picture doesn't dance.
                    Row(Modifier.height(14.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
                        listOf(0.55f, 1f, 0.75f).forEach { Box(Modifier.size(3.dp, 14.dp * it).clip(CircleShape).background(colors.accent)) }
                    }
                    Text(
                        stringResource(Res.string.core_ui_share_listening).uppercase() + (track?.let { "  ·  ${it.title}" } ?: ""),
                        color = onBackground.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
            // A long title gets a smaller type and up to three lines before it is cut.
            val titleStyle = when {
                record.title.length <= 26 -> MaterialTheme.typography.headlineSmall
                record.title.length <= 54 -> MaterialTheme.typography.titleLarge
                else -> MaterialTheme.typography.titleMedium
            }
            Text(
                record.title,
                style = titleStyle,
                fontWeight = FontWeight.SemiBold,
                color = onBackground,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                record.artist,
                style = if (record.artist.length <= 36) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                color = onBackground.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            val meta = listOfNotNull((record.originalYear ?: record.year)?.toString(), record.label.takeIf { it.isNotBlank() }).joinToString("  ·  ")
            if (meta.isNotEmpty()) {
                Text(meta, style = MaterialTheme.typography.bodyMedium, color = onBackground.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(14.dp))
            // A quiet signature.
            Text("DISCOGRAPHY", color = onBackground.copy(alpha = 0.4f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 3.sp)
        }
    }
}

/** The button that opens the sheet to share [record] (next to the bookmark in the detail's top bar). */
@Composable
fun ShareRecordButton(record: RecordSummary, modifier: Modifier = Modifier, haze: HazeState? = LocalHazeState.current) {
    var open by rememberSaveable { mutableStateOf(false) }
    val playing = rememberIsPlaying(record.releaseId)
    FilledTonalIconButton(
        onClick = { open = true },
        modifier = modifier.size(44.dp).clip(CircleShape).glass(haze, blur = !playing),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (haze != null) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Icon(Icons.Rounded.IosShare, contentDescription = stringResource(Res.string.core_ui_share_open), tint = MaterialTheme.colorScheme.onSurface)
    }
    if (open) ShareRecordSheet(record) { open = false }
}

/**
 * The preview of the card and the button that shares it. The card is drawn once, at its real size (1080 × 1350 px whatever the screen's
 * density), recorded into a layer and shown scaled down; the layer is what is turned into the PNG.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShareRecordSheet(record: RecordSummary, onDismiss: () -> Unit) {
    val playing = rememberIsPlaying(record.releaseId)
    val track by rememberCurrentTrack(record.releaseId)
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val sharer = rememberImageSharer()
    val message = rememberMessageShower()
    val copied = stringResource(Res.string.core_ui_share_copied)
    val text = track?.takeIf { playing }?.let { stringResource(Res.string.core_ui_share_text_track, it.title, record.title, record.artist) }
        ?: stringResource(Res.string.core_ui_share_text, record.title, record.artist)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(Res.string.core_ui_share_title), style = MaterialTheme.typography.titleLarge)
            // Shown at 0.6 of its size on the screen's own density; what is recorded is the card itself.
            val shown = 0.6f
            val screen = LocalDensity.current
            Box(Modifier.padding(vertical = 16.dp).size(CARD_WIDTH * shown, CARD_HEIGHT * shown).clip(RoundedCornerShape(12.dp))) {
                CompositionLocalProvider(LocalDensity provides Density(CARD_DENSITY, 1f)) {
                    // Laid out in the card's own density (so it is 1080 px wide), then scaled to what the screen shows.
                    val scale = with(screen) { (CARD_WIDTH * shown).toPx() } / (CARD_WIDTH.value * CARD_DENSITY)
                    Box(
                        Modifier
                            // Bigger than the preview box: anchored at its top-left corner, not centred.
                            .wrapContentSize(Alignment.TopStart, unbounded = true)
                            .graphicsLayer { scaleX = scale; scaleY = scale; transformOrigin = TransformOrigin(0f, 0f) }
                            .drawWithContent {
                                layer.record { this@drawWithContent.drawContent() }
                                drawLayer(layer)
                            },
                    ) { RecordShareCard(record, playing, track.takeIf { playing }) }
                }
            }
            Button(onClick = {
                scope.launch {
                    sharer.share(layer.toImageBitmap().toPngBytes(), "disco-${record.releaseId}.png", text)
                    if (sharer.copiesToClipboard) message(copied)
                    onDismiss()
                }
            }) {
                Icon(Icons.Rounded.IosShare, null, Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(if (sharer.copiesToClipboard) Res.string.core_ui_share_copy else Res.string.core_ui_share_send))
            }
        }
    }
}
