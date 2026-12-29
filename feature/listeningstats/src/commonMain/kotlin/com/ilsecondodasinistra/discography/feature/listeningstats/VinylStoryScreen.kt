package com.ilsecondodasinistra.discography.feature.listeningstats

import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_arrivals
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_arrivals_count
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_arrivals_favourite
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_arrivals_listened
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_arrivals_listened_one
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_arrivals_one
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_artist
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_bargain
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_bargain_paid
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_bargain_saved
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_close
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_copied
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_copy
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_intro_bottom
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_intro_top
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_intro_until
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_moments
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_moments_day
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_moments_month
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_moments_usual
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_next
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_none
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_numbers
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_numbers_days
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_numbers_hours
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_numbers_listens
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_numbers_records
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_numbers_streak
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_previous
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_record
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_share
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_streaming
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_streaming_estimated
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_streaming_share
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_streaming_stream
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_streaming_vinyl
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_summary
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_summary_artist
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_summary_decade
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_summary_genre
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_summary_numbers
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_summary_record
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_tastes
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_tastes_decade
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_then
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_intro_last
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_intro_months
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_intro_all_top
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_intro_all
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_intro_range
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_range
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_record_span
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_artist_span
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_tastes_span
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_bargain_span
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_moments_year
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_summary_months
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_summary_all
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_summary_range
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylDisc
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.StorySlide
import com.ilsecondodasinistra.discography.core.model.StorySpan
import com.ilsecondodasinistra.discography.core.model.formatEuro
import com.ilsecondodasinistra.discography.core.ui.CatalogImage
import com.ilsecondodasinistra.discography.core.ui.ImmersiveSystemBars
import com.ilsecondodasinistra.discography.core.ui.formatHours
import com.ilsecondodasinistra.discography.core.ui.fullLabel
import com.ilsecondodasinistra.discography.core.ui.listenCountText
import com.ilsecondodasinistra.discography.core.ui.rememberImageSharer
import com.ilsecondodasinistra.discography.core.ui.rememberMessageShower
import com.ilsecondodasinistra.discography.core.ui.title
import com.ilsecondodasinistra.discography.core.ui.toPngBytes
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Every screen is laid out in 360 × 640 dp at 3 px per dp: the picture that is shared is 1080 × 1920, whatever the phone, and is what was on screen. */
private const val SLIDE_DENSITY = 3f
private val SLIDE_WIDTH = 360.dp
private val SLIDE_HEIGHT = 640.dp

private const val SLIDE_MS = 7_000
private const val APPEAR_MS = 1_100

/** One flat colour per screen, also around it when the phone is taller than the picture: no seam. */
private val StorySlide.color: Color
    get() = when (this) {
        is StorySlide.Intro -> Color(0xFF1D1B20)
        is StorySlide.Numbers -> Color(0xFFB3412B)
        is StorySlide.TopRecord -> Color(0xFF1F3A5F)
        is StorySlide.TopArtist -> Color(0xFF4A2545)
        is StorySlide.Tastes -> Color(0xFF1F5A4C)
        is StorySlide.Moments -> Color(0xFFE3B04B)
        is StorySlide.Arrivals -> Color(0xFF2B4C7E)
        is StorySlide.Bargain -> Color(0xFF39603D)
        is StorySlide.Streaming -> Color(0xFF7A2333)
        is StorySlide.Summary -> Color(0xFFF1E7D0)
    }

private val StorySlide.ink: Color get() = if (color.luminance() > 0.35f) Color(0xFF1D1B20) else Color(0xFFFFF8EC)

/**
 * The story: a screen every [SLIDE_MS], bars on top telling how many there are. Tap on the right goes on, on the left goes back, a finger held down stops the time;
 * every screen can be shared as a picture. [still] = opened on one screen, which stays.
 */
@Composable
internal fun VinylStoryScreen(viewModel: VinylStoryViewModel, still: Int?, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ImmersiveSystemBars(true)
    val slides = state.slides
    if (slides.isNullOrEmpty()) {
        Box(Modifier.fillMaxSize().background(Color(0xFF1D1B20)), contentAlignment = Alignment.Center) {
            if (slides == null) VinylDisc(Modifier.size(120.dp), spinning = true)
            else Text(stringResource(Res.string.feature_listeningstats_story_none), color = Color.White)
            IconButton(onClick = onBack, Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.displayCutout).padding(8.dp)) {
                Icon(Icons.Rounded.Close, stringResource(Res.string.feature_listeningstats_story_close), tint = Color.White)
            }
        }
        return
    }
    Story(state.span, slides, still, onBack)
}

@Composable
private fun Story(span: StorySpan, slides: List<StorySlide>, still: Int?, onBack: () -> Unit) {
    var index by rememberSaveable { mutableStateOf((still ?: 0).coerceIn(slides.indices)) }
    var held by remember { mutableStateOf(false) }
    // Stopped until the next tap: the share sheet is open, or the story was opened on one screen.
    var stopped by rememberSaveable { mutableStateOf(still != null) }
    val slide = slides[index.coerceIn(slides.indices)]
    val ink = slide.ink
    // How much of the time of this screen has gone, and how far in its entrance is.
    val elapsed = remember(index) { Animatable(0f) }
    val appear = remember(index) { Animatable(0f) }
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val sharer = rememberImageSharer()
    val message = rememberMessageShower()
    val copied = stringResource(Res.string.feature_listeningstats_story_copied)
    val shareText = span.title(slides)

    fun go(step: Int) {
        stopped = false
        index = (index + step).coerceIn(slides.indices)
    }
    val latestGo by rememberUpdatedState(::go)

    LaunchedEffect(index) { appear.animateTo(1f, tween(APPEAR_MS, easing = LinearEasing)) }
    LaunchedEffect(index, held, stopped) {
        if (held || stopped) return@LaunchedEffect
        // Goes on from where the finger stopped it.
        elapsed.animateTo(1f, tween((SLIDE_MS * (1f - elapsed.value)).roundToInt(), easing = LinearEasing))
        if (index < slides.lastIndex) index++
    }

    val next = stringResource(Res.string.feature_listeningstats_story_next)
    val previous = stringResource(Res.string.feature_listeningstats_story_previous)
    CompositionLocalProvider(LocalContentColor provides ink) {
        Box(Modifier.fillMaxSize().background(slide.color)) {
            BoxWithConstraints(
                Modifier.fillMaxSize()
                    .semantics {
                        customActions = listOf(
                            CustomAccessibilityAction(next) { latestGo(1); true },
                            CustomAccessibilityAction(previous) { latestGo(-1); true },
                        )
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                held = true
                                tryAwaitRelease()
                                held = false
                            },
                            // Only stops the time: without this a long press would count as a tap.
                            onLongPress = {},
                            onTap = { latestGo(if (it.x < size.width / 3f) -1 else 1) },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                val fit = minOf(maxWidth / SLIDE_WIDTH, maxHeight / SLIDE_HEIGHT)
                val screen = LocalDensity.current
                Box(Modifier.size(SLIDE_WIDTH * fit, SLIDE_HEIGHT * fit)) {
                    val scale = fit * screen.density / SLIDE_DENSITY
                    CompositionLocalProvider(LocalDensity provides Density(SLIDE_DENSITY, 1f)) {
                        Box(
                            Modifier
                                .wrapContentSize(Alignment.TopStart, unbounded = true)
                                .graphicsLayer { scaleX = scale; scaleY = scale; transformOrigin = TransformOrigin(0f, 0f) }
                                .drawWithContent {
                                    layer.record { this@drawWithContent.drawContent() }
                                    drawLayer(layer)
                                },
                        ) {
                            Box(Modifier.size(SLIDE_WIDTH, SLIDE_HEIGHT).background(slide.color)) {
                                SlideContent(span, slides, slide) { appear.value }
                            }
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.displayCutout).padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    slides.indices.forEach { i ->
                        Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(ink.copy(alpha = 0.3f))) {
                            Box(
                                Modifier.fillMaxSize().graphicsLayer {
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                    scaleX = if (i < index) 1f else if (i == index) elapsed.value else 0f
                                }.background(ink),
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = {
                        stopped = true
                        scope.launch {
                            // The picture shows the screen complete, also when it is asked for while things are still coming in.
                            appear.snapTo(1f)
                            repeat(2) { withFrameNanos { } }
                            sharer.share(layer.toImageBitmap().toPngBytes(), "vinile-${span.encode()}-${index + 1}.png", shareText)
                            if (sharer.copiesToClipboard) message(copied)
                        }
                    }) {
                        Icon(
                            Icons.Rounded.IosShare,
                            stringResource(if (sharer.copiesToClipboard) Res.string.feature_listeningstats_story_copy else Res.string.feature_listeningstats_story_share),
                        )
                    }
                    IconButton(onClick = onBack) { Icon(Icons.Rounded.Close, stringResource(Res.string.feature_listeningstats_story_close)) }
                }
            }
        }
    }
}

/** The [order]-th thing to come in: it rises and fades in, each a little after the one before. */
private fun Modifier.enter(order: Int, progress: () -> Float) = graphicsLayer {
    val start = (order * 0.12f).coerceAtMost(0.6f)
    val t = FastOutSlowInEasing.transform(((progress() - start) / 0.4f).coerceIn(0f, 1f))
    alpha = t
    translationY = (1f - t) * 28.dp.toPx()
}

@Composable
private fun SlideContent(span: StorySpan, slides: List<StorySlide>, slide: StorySlide, progress: () -> Float) {
    val year = span is StorySpan.Year
    // Room on top for the bars and the buttons when the picture fills the screen.
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp).padding(top = 72.dp, bottom = 22.dp)) {
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center) {
            when (slide) {
                is StorySlide.Intro -> Intro(span, slide, progress)
                is StorySlide.Numbers -> Numbers(slide, progress)
                is StorySlide.TopRecord -> Podium(
                    stringResource(if (year) Res.string.feature_listeningstats_story_record else Res.string.feature_listeningstats_story_record_span), slide.top.record, slide.top.record.title, slide.top.record.artist,
                    listenCountText(slide.top.listens), slide.others.map { Triple(it.record.title, listenCountText(it.listens), it.record) }, progress,
                )
                is StorySlide.TopArtist -> Podium(
                    stringResource(if (year) Res.string.feature_listeningstats_story_artist else Res.string.feature_listeningstats_story_artist_span), slide.record, slide.top.artist.name, null,
                    listenCountText(slide.top.listens), slide.others.map { Triple(it.artist.name, listenCountText(it.listens), null) }, progress,
                )
                is StorySlide.Tastes -> Tastes(year, slide, progress)
                is StorySlide.Moments -> Moments(year, slide, progress)
                is StorySlide.Arrivals -> Arrivals(slide, progress)
                is StorySlide.Bargain -> Bargain(year, slide, progress)
                is StorySlide.Streaming -> Streaming(slide, progress)
                is StorySlide.Summary -> Summary(span.title(slides), slide, progress)
            }
        }
        val footer = "DISCOGRAPHY  ·  " + span.shortText(slides).uppercase()
        Text(
            footer, color = LocalContentColor.current.copy(alpha = 0.45f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
            // Two dates of different years only fit with the letters closer together.
            letterSpacing = if (footer.length > 34) 1.sp else 2.5.sp, maxLines = 1, modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

@Composable
private fun Kicker(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, style = MaterialTheme.typography.titleMedium, color = LocalContentColor.current.copy(alpha = 0.8f))

/** A line in the display face, smaller when it is long so that it is never cut mid-word by the edge. */
@Composable
private fun Big(text: String, modifier: Modifier = Modifier, maxLines: Int = 3) {
    val size = when {
        text.length <= 10 -> 52.sp
        text.length <= 18 -> 42.sp
        text.length <= 34 -> 32.sp
        else -> 25.sp
    }
    Text(text, modifier, style = display(size.value), maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun display(size: Float): TextStyle = MaterialTheme.typography.displayMedium.copy(fontSize = size.sp, lineHeight = (size * 1.08f).sp, fontWeight = FontWeight.SemiBold)

@Composable
private fun Cover(record: RecordSummary?, size: Dp, modifier: Modifier = Modifier) =
    CatalogImage(record?.cover?.path, null, modifier.size(size).shadow(10.dp, RoundedCornerShape(6.dp)).clip(RoundedCornerShape(6.dp)), crossfade = false)

/** The sleeve with its record half out. */
@Composable
private fun Sleeve(record: RecordSummary?, size: Dp, modifier: Modifier = Modifier) = Box(modifier.width(size * 1.38f).height(size)) {
    VinylDisc(Modifier.size(size * 0.96f).align(Alignment.CenterEnd))
    Cover(record, size, Modifier.align(Alignment.CenterStart))
}

@Composable
private fun ColumnScope.Intro(span: StorySpan, slide: StorySlide.Intro, progress: () -> Float) {
    // A fan of sleeves, the best one in front.
    Box(Modifier.fillMaxWidth().height(220.dp).enter(0, progress), contentAlignment = Alignment.Center) {
        val shown = slide.covers.take(5)
        val places = listOf(0, -1, 1, -2, 2)
        shown.indices.reversed().forEach { i ->
            val place = places[i]
            val far = kotlin.math.abs(place)
            Cover(shown[i], (150 - far * 18).dp, Modifier.offset(x = (place * 52).dp, y = (far * 8).dp).graphicsLayer { rotationZ = place * 7f })
        }
        if (shown.isEmpty()) VinylDisc(Modifier.size(180.dp))
    }
    Spacer(Modifier.height(36.dp))
    val top = when (span) {
        is StorySpan.Year, is StorySpan.Between -> Res.string.feature_listeningstats_story_intro_top
        is StorySpan.LastMonths -> Res.string.feature_listeningstats_story_intro_last
        StorySpan.Everything -> Res.string.feature_listeningstats_story_intro_all_top
    }
    val big = when (span) {
        is StorySpan.Year -> "${span.year}"
        is StorySpan.LastMonths -> stringResource(Res.string.feature_listeningstats_story_intro_months, span.months)
        StorySpan.Everything -> stringResource(Res.string.feature_listeningstats_story_intro_all)
        is StorySpan.Between -> stringResource(Res.string.feature_listeningstats_story_intro_range)
    }
    Text(stringResource(top), Modifier.enter(1, progress), style = display(34f))
    Text(big, Modifier.enter(2, progress), style = display(if (span is StorySpan.Year) 104f else 76f), color = Color(0xFFE8704A), maxLines = 1)
    if (span !is StorySpan.Between) Text(stringResource(Res.string.feature_listeningstats_story_intro_bottom), Modifier.enter(3, progress), style = display(34f))
    val days = if (span is StorySpan.Year) slide.until?.let { stringResource(Res.string.feature_listeningstats_story_intro_until, it.dayText()) } else rangeText(slide.from, slide.to)
    days?.let { Kicker(it, Modifier.padding(top = 14.dp).enter(4, progress)) }
}

@Composable
private fun ColumnScope.Numbers(slide: StorySlide.Numbers, progress: () -> Float) {
    Kicker(stringResource(Res.string.feature_listeningstats_story_numbers), Modifier.enter(0, progress))
    Row(Modifier.enter(1, progress), verticalAlignment = Alignment.Bottom) {
        Text("${slide.hours.roundToInt()}", style = display(110f), modifier = Modifier.alignByBaseline())
        Text(" " + stringResource(Res.string.feature_listeningstats_story_numbers_hours), style = display(34f), modifier = Modifier.alignByBaseline())
    }
    Spacer(Modifier.height(28.dp))
    listOf(
        slide.listens.countText() to stringResource(Res.string.feature_listeningstats_story_numbers_listens),
        "${slide.records}" to stringResource(Res.string.feature_listeningstats_story_numbers_records),
        "${slide.days}" to stringResource(Res.string.feature_listeningstats_story_numbers_days),
        "${slide.streak}" to stringResource(Res.string.feature_listeningstats_story_numbers_streak),
    ).forEachIndexed { i, (value, label) ->
        Row(Modifier.padding(vertical = 5.dp).enter(2 + i, progress)) {
            Text(value, Modifier.width(96.dp).alignByBaseline(), style = display(36f), maxLines = 1)
            Text(label, Modifier.alignByBaseline(), style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** First place with its picture, then the runners-up. */
@Composable
private fun ColumnScope.Podium(title: String, record: RecordSummary?, first: String, detail: String?, count: String, others: List<Triple<String, String, RecordSummary?>>, progress: () -> Float) {
    Kicker(title, Modifier.enter(0, progress))
    Spacer(Modifier.height(14.dp))
    Sleeve(record, 190.dp, Modifier.enter(1, progress))
    Spacer(Modifier.height(18.dp))
    Big(first, Modifier.enter(2, progress), maxLines = 2)
    Text(listOfNotNull(detail, count).joinToString("  ·  "), Modifier.padding(top = 4.dp).enter(2, progress), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    if (others.isEmpty()) return
    Spacer(Modifier.height(18.dp))
    others.forEachIndexed { i, (name, listens, cover) ->
        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).enter(3 + i, progress), verticalAlignment = Alignment.CenterVertically) {
            Text("${i + 2}", Modifier.width(22.dp), style = MaterialTheme.typography.titleMedium, color = LocalContentColor.current.copy(alpha = 0.6f))
            if (cover != null) CatalogImage(cover.cover?.thumbPath, null, Modifier.padding(end = 10.dp).size(28.dp).clip(RoundedCornerShape(3.dp)), crossfade = false)
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listens, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodyMedium, color = LocalContentColor.current.copy(alpha = 0.75f))
        }
    }
}

@Composable
private fun ColumnScope.Tastes(year: Boolean, slide: StorySlide.Tastes, progress: () -> Float) {
    Kicker(stringResource(if (year) Res.string.feature_listeningstats_story_tastes else Res.string.feature_listeningstats_story_tastes_span), Modifier.enter(0, progress))
    Big(slide.genres.first().label, Modifier.padding(top = 4.dp).enter(1, progress), maxLines = 2)
    Spacer(Modifier.height(24.dp))
    val max = slide.genres.first().value
    slide.genres.forEachIndexed { i, genre ->
        Column(Modifier.padding(vertical = 7.dp).enter(2 + i, progress)) {
            Row(Modifier.fillMaxWidth()) {
                Text(genre.label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(listenCountText(genre.value), style = MaterialTheme.typography.bodyMedium)
            }
            Bar(genre.value / max)
        }
    }
    slide.decade?.let {
        Spacer(Modifier.height(26.dp))
        Kicker(stringResource(Res.string.feature_listeningstats_story_tastes_decade), Modifier.enter(5, progress))
        Text(decadeText(it).replaceFirstChar(Char::lowercase), Modifier.enter(5, progress), style = display(44f))
    }
}

@Composable
private fun Bar(share: Float) = Box(Modifier.padding(top = 5.dp).fillMaxWidth().height(10.dp).clip(CircleShape).background(LocalContentColor.current.copy(alpha = 0.18f))) {
    Box(Modifier.fillMaxWidth(share.coerceIn(0.02f, 1f)).fillMaxHeight().clip(CircleShape).background(LocalContentColor.current))
}

@Composable
private fun ColumnScope.Moments(year: Boolean, slide: StorySlide.Moments, progress: () -> Float) {
    Kicker(stringResource(Res.string.feature_listeningstats_story_moments_usual), Modifier.enter(0, progress))
    val moment = listOfNotNull(slide.day?.fullLabel(), slide.part?.title()?.lowercase()).joinToString(", ")
    Big(moment, Modifier.padding(top = 4.dp).enter(1, progress), maxLines = 2)
    Spacer(Modifier.height(30.dp))
    val best = slide.columns.maxBy { it.value }
    // One column alone compares nothing.
    if (slide.columns.size > 1) {
        Row(Modifier.fillMaxWidth().height(150.dp).enter(2, progress), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
            slide.columns.forEach { column ->
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                        Box(
                            Modifier.fillMaxWidth().fillMaxHeight((column.value / best.value).coerceAtLeast(0.015f)).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(if (column == best) Color(0xFFB3412B) else LocalContentColor.current.copy(alpha = 0.75f)),
                        )
                    }
                    Text(
                        when {
                            !slide.byYear -> column.start.monthName().take(if (slide.columns.size > 6) 1 else 3)
                            slide.columns.size > 6 -> "'%02d".format(column.start.year % 100)
                            else -> "${column.start.year}"
                        }.uppercase(),
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    )
                }
            }
        }
        Text(
            if (slide.byYear) stringResource(Res.string.feature_listeningstats_story_moments_year, "${best.start.year}")
            else stringResource(Res.string.feature_listeningstats_story_moments_month, best.start.monthName()),
            Modifier.padding(top = 8.dp).enter(3, progress), style = MaterialTheme.typography.titleMedium,
        )
    }
    Spacer(Modifier.height(28.dp))
    Kicker(stringResource(Res.string.feature_listeningstats_story_moments_day), Modifier.enter(4, progress))
    Text(if (year) slide.recordDay.dayText() else slide.recordDay.format(DAY_YEAR), Modifier.enter(4, progress), style = display(34f))
    Text(listenCountText(slide.recordDayListens), Modifier.enter(4, progress), style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun ColumnScope.Arrivals(slide: StorySlide.Arrivals, progress: () -> Float) {
    Kicker(stringResource(Res.string.feature_listeningstats_story_arrivals), Modifier.enter(0, progress))
    Text("${slide.count}", Modifier.enter(1, progress), style = display(96f))
    Text(stringResource(if (slide.count == 1) Res.string.feature_listeningstats_story_arrivals_one else Res.string.feature_listeningstats_story_arrivals_count), Modifier.enter(1, progress), style = MaterialTheme.typography.titleLarge)
    if (slide.listened > 0) Kicker(
        if (slide.listened == 1) stringResource(Res.string.feature_listeningstats_story_arrivals_listened_one) else stringResource(Res.string.feature_listeningstats_story_arrivals_listened, slide.listened),
        Modifier.padding(top = 4.dp).enter(2, progress),
    )
    slide.favourite?.let {
        Spacer(Modifier.height(28.dp))
        Kicker(stringResource(Res.string.feature_listeningstats_story_arrivals_favourite), Modifier.enter(3, progress))
        Sleeve(it.record, 140.dp, Modifier.padding(vertical = 12.dp).enter(3, progress))
        RecordLines(it.record, Modifier.enter(4, progress))
    }
}

@Composable
private fun RecordLines(record: RecordSummary, modifier: Modifier) = Column(modifier) {
    Text(record.title, style = display(24f), maxLines = 2, overflow = TextOverflow.Ellipsis)
    Text(record.artist, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun ColumnScope.Bargain(year: Boolean, slide: StorySlide.Bargain, progress: () -> Float) {
    Kicker(stringResource(if (year) Res.string.feature_listeningstats_story_bargain else Res.string.feature_listeningstats_story_bargain_span), Modifier.enter(0, progress))
    Sleeve(slide.record, 190.dp, Modifier.padding(vertical = 16.dp).enter(1, progress))
    RecordLines(slide.record, Modifier.enter(2, progress))
    Spacer(Modifier.height(24.dp))
    Text(formatEuro(slide.savedCents), Modifier.enter(3, progress), style = display(56f), maxLines = 1)
    Text(stringResource(Res.string.feature_listeningstats_story_bargain_saved), Modifier.enter(3, progress), style = MaterialTheme.typography.titleLarge)
    Kicker(stringResource(Res.string.feature_listeningstats_story_bargain_paid, formatEuro(slide.paidCents), formatEuro(slide.valueCents)), Modifier.padding(top = 10.dp).enter(4, progress))
}

@Composable
private fun ColumnScope.Streaming(slide: StorySlide.Streaming, progress: () -> Float) {
    val versus = slide.versus
    val share = versus.vinylShare ?: 0f
    Kicker(stringResource(Res.string.feature_listeningstats_story_streaming), Modifier.enter(0, progress))
    Text("${(share * 100).roundToInt()}%", Modifier.enter(1, progress), style = display(110f))
    Text(stringResource(Res.string.feature_listeningstats_story_streaming_share), Modifier.enter(1, progress), style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(34.dp))
    listOf(
        Triple(stringResource(Res.string.feature_listeningstats_story_streaming_vinyl), versus.vinylSeconds, versus.vinylListens),
        Triple(stringResource(Res.string.feature_listeningstats_story_streaming_stream), versus.streamSeconds, versus.streamListens),
    ).forEachIndexed { i, (name, seconds, listens) ->
        Column(Modifier.padding(vertical = 8.dp).enter(2 + i, progress)) {
            Row(Modifier.fillMaxWidth()) {
                Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text((if (i == 1 && versus.estimated) "≈ " else "") + formatHours(seconds / 3600f) + "  ·  " + listenCountText(listens), style = MaterialTheme.typography.bodyMedium)
            }
            Bar(seconds.toFloat() / maxOf(versus.vinylSeconds, versus.streamSeconds))
        }
    }
    if (versus.estimated) Text(stringResource(Res.string.feature_listeningstats_story_streaming_estimated), Modifier.padding(top = 10.dp).enter(4, progress), style = MaterialTheme.typography.bodySmall, color = LocalContentColor.current.copy(alpha = 0.7f))
}

@Composable
private fun ColumnScope.Summary(title: String, slide: StorySlide.Summary, progress: () -> Float) {
    Text(title, Modifier.enter(0, progress), style = display(if (title.length > 24) 27f else 36f), maxLines = 3)
    Text(
        stringResource(Res.string.feature_listeningstats_story_summary_numbers, listenCountText(slide.numbers.listens), formatHours(slide.numbers.hours), slide.numbers.records),
        Modifier.padding(top = 6.dp).enter(1, progress), style = MaterialTheme.typography.titleMedium,
    )
    slide.record?.let { Sleeve(it, 180.dp, Modifier.padding(vertical = 22.dp).enter(2, progress)) }
    listOfNotNull(
        slide.record?.let { stringResource(Res.string.feature_listeningstats_story_summary_record) to it.title },
        slide.artist?.let { stringResource(Res.string.feature_listeningstats_story_summary_artist) to it },
        slide.genre?.let { stringResource(Res.string.feature_listeningstats_story_summary_genre) to it },
        slide.decade?.let { stringResource(Res.string.feature_listeningstats_story_summary_decade) to decadeText(it) },
    ).forEachIndexed { i, (label, value) ->
        Row(Modifier.padding(vertical = 4.dp).enter(3 + i, progress)) {
            Text(label, Modifier.width(92.dp).alignByBaseline(), style = MaterialTheme.typography.bodyLarge, color = LocalContentColor.current.copy(alpha = 0.65f))
            Text(value, Modifier.weight(1f).alignByBaseline(), style = display(21f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

private val DAY = DateTimeFormatter.ofPattern("d MMMM", Locale.ITALIAN)
private val DAY_YEAR = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ITALIAN)
private val SHORT_DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ITALIAN)
private val SHORT_DAY_YEAR = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ITALIAN)

/** "11 gen – 2 feb 2026"; the first year only when it is another one; a single day alone. */
@Composable
internal fun rangeText(from: LocalDate, to: LocalDate): String = if (from == to) to.format(SHORT_DAY_YEAR) else
    stringResource(Res.string.feature_listeningstats_story_range, from.format(if (from.year == to.year) SHORT_DAY else SHORT_DAY_YEAR), to.format(SHORT_DAY_YEAR))

/** The days told about, as the first screen has them. */
@Composable
private fun List<StorySlide>.rangeText(): String = filterIsInstance<StorySlide.Intro>().firstOrNull()?.let { rangeText(it.from, it.to) }.orEmpty()

/** "2026" or "30 set – 29 dic 2026": a shared picture says which days it is about, "the last 3 months" would mean nothing later. */
@Composable
private fun StorySpan.shortText(slides: List<StorySlide>): String = if (this is StorySpan.Year) "$year" else slides.rangeText()

/** "Il mio 2026 in vinile": title of the last screen and text that goes with a shared picture. */
@Composable
private fun StorySpan.title(slides: List<StorySlide>): String = when (this) {
    is StorySpan.Year -> stringResource(Res.string.feature_listeningstats_story_summary, year)
    is StorySpan.LastMonths -> stringResource(Res.string.feature_listeningstats_story_summary_months, months)
    StorySpan.Everything -> stringResource(Res.string.feature_listeningstats_story_summary_all)
    is StorySpan.Between -> stringResource(Res.string.feature_listeningstats_story_summary_range, slides.rangeText())
}

/** "29 dicembre". */
private fun LocalDate.dayText(): String = format(DAY)

private fun LocalDate.monthName(): String = month.getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, Locale.ITALIAN)

/** "128" or "128,5". */
private fun Float.countText(): String = if (this % 1f == 0f) "${toInt()}" else String.format(Locale.ITALIAN, "%.1f", this)
