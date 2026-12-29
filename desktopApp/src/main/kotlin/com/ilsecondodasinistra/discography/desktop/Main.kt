package com.ilsecondodasinistra.discography.desktop

import com.ilsecondodasinistra.discography.desktop.generated.resources.desktop_catalog_missing_text
import com.ilsecondodasinistra.discography.desktop.generated.resources.desktop_catalog_missing_title
import com.ilsecondodasinistra.discography.desktop.generated.resources.desktop_loading
import com.ilsecondodasinistra.discography.desktop.generated.resources.desktop_menu_quit
import com.ilsecondodasinistra.discography.desktop.generated.resources.desktop_menu_settings
import com.ilsecondodasinistra.discography.desktop.generated.resources.desktop_menu_file
import com.ilsecondodasinistra.discography.desktop.generated.resources.desktop_app_name
import com.ilsecondodasinistra.discography.desktop.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableSharedFlow
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import com.ilsecondodasinistra.discography.core.ui.DesktopMessages
import androidx.compose.ui.Alignment
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.ilsecondodasinistra.discography.core.data.DesktopData
import com.ilsecondodasinistra.discography.core.data.ImageTranscoder
import com.ilsecondodasinistra.discography.core.designsystem.theme.DiscographyTheme
import com.ilsecondodasinistra.discography.core.model.DeepLinkTarget
import com.ilsecondodasinistra.discography.core.model.StorySpan
import com.ilsecondodasinistra.discography.feature.addrelease.addreleaseModule
import com.ilsecondodasinistra.discography.feature.artist.artistModule
import com.ilsecondodasinistra.discography.feature.collection.collectionModule
import com.ilsecondodasinistra.discography.feature.detail.detailModule
import com.ilsecondodasinistra.discography.feature.kpis.kpisModule
import com.ilsecondodasinistra.discography.feature.listeningstats.listeningstatsModule
import com.ilsecondodasinistra.discography.feature.overview.overviewModule
import com.ilsecondodasinistra.discography.feature.quiz.CoverCropper
import com.ilsecondodasinistra.discography.feature.quiz.NoCoverCropper
import com.ilsecondodasinistra.discography.feature.quiz.quizModule
import com.ilsecondodasinistra.discography.feature.random.randomModule
import com.ilsecondodasinistra.discography.feature.paths.pathsModule
import com.ilsecondodasinistra.discography.feature.separation.separationModule
import com.ilsecondodasinistra.discography.feature.settings.jvmSettingsModule
import com.ilsecondodasinistra.discography.feature.settings.settingsModule
import com.ilsecondodasinistra.discography.feature.spending.spendingModule
import com.ilsecondodasinistra.discography.navigation.DiscographyApp
import com.ilsecondodasinistra.discography.sharedAppModule
import java.io.File
import java.nio.file.Files
import javax.swing.SwingUtilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image as SkiaImage
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module

/** Where the app keeps its own files (databases, preferences, images of added records): one folder per collection, see [Locations]. */
private fun dataDirectory(): File = Locations.data

/** Where `catalog.json` and `images/` live: same layout as the Android assets. */
private fun catalogDirectory(): File = Locations.catalog

/** WebP files for the images of added records, written with Skia (the data layer doesn't depend on a graphics library). */
private object SkiaTranscoder : ImageTranscoder {
    override fun toWebp(source: File, target: File, thumb: File?, thumbWidth: Int) {
        val image = SkiaImage.makeFromEncoded(source.readBytes())
        target.writeBytes((image.encodeToData(EncodedImageFormat.WEBP, 82) ?: error("WebP encoding failed")).bytes)
        if (thumb != null) {
            val scale = thumbWidth.toFloat() / image.width
            val small = if (scale < 1f) {
                val h = (image.height * scale).toInt().coerceAtLeast(1)
                Surface.makeRasterN32Premul(thumbWidth, h).run {
                    canvas.drawImageRect(image, Rect.makeWH(thumbWidth.toFloat(), h.toFloat()))
                    makeImageSnapshot()
                }
            } else image
            thumb.writeBytes((small.encodeToData(EncodedImageFormat.WEBP, 72) ?: error("WebP encoding failed")).bytes)
        }
    }
}

/** The data layer plus the ViewModels of every shared screen, in one Koin container. */
private fun openData(scope: CoroutineScope, dataDir: File = dataDirectory()): DesktopData =
    DesktopData(dataDir, catalogDirectory(), System.getProperty("user.name") + "'s desktop", SkiaTranscoder, scope).also {
        it.loadModules(
            sharedAppModule(), addreleaseModule(), artistModule(), collectionModule(), detailModule(), kpisModule(), listeningstatsModule(),
            overviewModule(), quizModule(), randomModule(), pathsModule(), separationModule(), settingsModule(), jvmSettingsModule(AppVersion.NAME), spendingModule(),
            // No cover cropper on the desktop yet: the quiz keeps the generator's detail.
            module { single<CoverCropper> { NoCoverCropper } },
        )
    }

@OptIn(ExperimentalComposeUiApi::class)
private fun renderPng(target: File, size: Pair<Int, Int>, open: DeepLinkTarget?) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val data = openData(scope, Files.createTempDirectory("discography-png").toFile())
    if (System.getenv("DISCOGRAPHY_DEMO_LISTENS") != null) addDemoListens(data)
    // Compose's lifecycle wants the Swing event thread: the scene and every frame are made there, the waiting happens outside.
    fun onEdt(block: () -> Unit) = SwingUtilities.invokeAndWait(block)
    lateinit var scene: ImageComposeScene
    onEdt {
        scene = ImageComposeScene(width = size.first, height = size.second, density = Density(1f)) {
            DiscographyTheme(darkTheme = false) { Surface(Modifier.fillMaxSize()) { Shell(data, MutableStateFlow(open), null) } }
        }
    }
    var image: SkiaImage? = null
    repeat(90) { i ->
        onEdt { image = scene.render(i * 100_000_000L) }
        Thread.sleep(100)
    }
    target.writeBytes(image?.encodeToData()?.bytes ?: error("Nothing was rendered"))
    onEdt { scene.close() }
    data.close()
}

/**
 * Only for `--png` with `DISCOGRAPHY_DEMO_LISTENS=1` (or `=streaming`) (the folder is a temporary one): about five hundred listens over three years on a dozen records, to look at the statistics
 * charts, which are empty without a history. The desktop twin of the debug broadcast of the Android app.
 */
private fun addDemoListens(data: DesktopData) = kotlinx.coroutines.runBlocking {
    data.seeder.ensureSeeded()
    // With a Last.fm user and the switch on the pages show what they look like when the streaming counts (an empty history: nothing is added to the figures).
    data.koin.get<com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository>().apply {
        setLastfmUser("demo")
        setLastfmEnabled(true)
        setLastfmInStats(true)
    }
    val random = kotlin.random.Random(7)
    val keys = data.collection.recordKeys().shuffled(kotlin.random.Random(5)).take(14)
    val now = System.currentTimeMillis()
    repeat(500) {
        val key = if (random.nextFloat() < 0.5f) keys.take(5).random(random) else keys.random(random)
        val record = data.collection.observeRecord(key).first() ?: return@repeat
        val daysAgo = random.nextDouble() * random.nextDouble() * 3.2 * 365
        data.listening.addManual(record, now - (daysAgo * 86_400_000).toLong(), 1f)
    }
    if (System.getenv("DISCOGRAPHY_DEMO_LISTENS") != "streaming") return@runBlocking
    // `=streaming`: also a year of plays of invented albums, to look at what compares the two.
    val dao = data.koin.get<com.ilsecondodasinistra.discography.core.database.LastfmDatabase>().lastfmDao()
    val albums = (1..6).map { dao.insertAlbum(com.ilsecondodasinistra.discography.core.database.LastfmAlbumEntity(artist = "Artist $it", album = "Album $it", artistKey = "artist $it", albumKey = "album $it")) }
    dao.insertScrobbles(
        (0 until 150).flatMap { session ->
            val start = now / 1000 - session * 2L * 86_400
            (0 until 9).map { track -> com.ilsecondodasinistra.discography.core.database.LastfmScrobbleEntity(start + track * 240L, albums.random(random), "Track $track") }
        },
    )
    data.koin.get<com.ilsecondodasinistra.discography.core.data.lastfm.LastfmStats>().refresh()
}

/** `--png file WxH recognize[:confirm]`: the "Riconosci il disco" choice sheet over a blank page, with real records of the collection (nothing is recognised: look only). */
private fun renderRecognizePng(target: File, size: Pair<Int, Int>, confirm: Boolean) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val data = openData(scope, Files.createTempDirectory("discography-png").toFile())
    val records = kotlinx.coroutines.runBlocking {
        data.start()
        data.collection.observeSummaries().first().filter { "Mannoia" in it.artist || "Giorgia" in it.artist }
    }
    val choices = records.take(if (confirm) 1 else 3).mapIndexed { i, r ->
        com.ilsecondodasinistra.discography.core.ui.RecognitionChoice(r, r.trackTitles.firstOrNull() ?: "Inevitabilmente", sameAlbum = i == 0)
    }
    val state = com.ilsecondodasinistra.discography.core.ui.RecognitionState.Choose(
        com.ilsecondodasinistra.discography.core.ui.RecognizedSongUi("Inevitabilmente (Lettera dal carcere)", "Fiorella Mannoia", "I Treni a Vapore", "1991"),
        choices,
    )
    fun onEdt(block: () -> Unit) = SwingUtilities.invokeAndWait(block)
    lateinit var scene: ImageComposeScene
    onEdt {
        scene = ImageComposeScene(width = size.first, height = size.second, density = Density(2f)) {
            DiscographyTheme(darkTheme = false) {
                Surface(Modifier.fillMaxSize()) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        com.ilsecondodasinistra.discography.core.ui.LocalRecognition provides com.ilsecondodasinistra.discography.core.ui.RecognitionUi(state),
                    ) { com.ilsecondodasinistra.discography.core.ui.RecognitionHost() }
                }
            }
        }
    }
    var image: SkiaImage? = null
    repeat(60) { i ->
        onEdt { image = scene.render(i * 100_000_000L) }
        Thread.sleep(100)
    }
    target.writeBytes(image?.encodeToData()?.bytes ?: error("Nothing was rendered"))
    onEdt { scene.close() }
    data.close()
}

fun main(args: Array<String>) {
    // `--paths`: where the catalog is and where the data of its collection would be kept (nothing is opened).
    if (args.firstOrNull() == "--paths") {
        println("catalog: ${Locations.catalog.absolutePath}")
        println("collection: ${Locations.collectionName(Locations.catalog) ?: "(no catalog)"}")
        println("data: ${Locations.data.absolutePath}")
        return
    }
    // `--png <file> [<width>x<height>] [record:<key>|artist:<id>|lyrics:<key>[:<position>]|timeline:<collection|spending|listening>|path:<releaseId>|radar:<releaseId>|story:<year|m3|all|from_to>[:<slide>]|stats|wall|trend|settings]`: render one frame off screen (no window), to check the look without a display.
    if (args.size >= 2 && args[0] == "--png") {
        val size = args.getOrNull(2)?.takeIf { 'x' in it }?.split('x')?.let { it[0].toInt() to it[1].toInt() } ?: (1100 to 800)
        args.getOrNull(3)?.takeIf { it.startsWith("recognize") }?.let { return renderRecognizePng(File(args[1]), size, confirm = it.endsWith(":confirm")) }
        val open = args.getOrNull(3)?.let {
            when {
                it.startsWith("record:") -> DeepLinkTarget.Record(it.removePrefix("record:"))
                it.startsWith("artist:") -> DeepLinkTarget.Artist(it.removePrefix("artist:").toLong())
                it.startsWith("lyrics:") -> it.removePrefix("lyrics:").split(":", limit = 2).let { p -> DeepLinkTarget.Lyrics(p[0], p.getOrNull(1)) }
                it.startsWith("timeline:") -> DeepLinkTarget.Timeline(it.removePrefix("timeline:"))
                it.startsWith("radar:") -> DeepLinkTarget.Radar(it.removePrefix("radar:").toLong())
                it.startsWith("path:") -> DeepLinkTarget.Path(it.removePrefix("path:").toLong())
                it.startsWith("story:") -> it.removePrefix("story:").split(":").let { p -> StorySpan.decode(p[0])?.let { span -> DeepLinkTarget.VinylStory(span, p.getOrNull(1)?.toIntOrNull()) } }
                it == "stats" -> DeepLinkTarget.Stats
                it == "wall" -> DeepLinkTarget.Wall
                it == "trend" -> DeepLinkTarget.Trend
                it == "settings" -> DeepLinkTarget.Settings
                else -> null
            }
        }
        return renderPng(File(args[1]), size, open)
    }
    application {
        val scope = remember { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
        val data = remember { openData(scope) }
        val memory = remember { WindowMemory(dataDirectory()) }
        val windowState = rememberWindowState(size = memory.size, position = memory.position)
        val icon = remember { vinylIcon() }
        val deepLink = remember { MutableStateFlow<DeepLinkTarget?>(null) }
        val back = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
        val quit = {
            memory.save(windowState.size, windowState.position)
            data.close()
            exitApplication()
        }
        Window(
            onCloseRequest = quit,
            title = stringResource(Res.string.desktop_app_name),
            icon = icon,
            state = windowState,
            // Escape goes back one screen, like the back button of the phone.
            onPreviewKeyEvent = { event ->
                (event.key == Key.Escape && event.type == KeyEventType.KeyDown).also { if (it) back.tryEmit(Unit) }
            },
        ) {
            LaunchedEffect(Unit) { window.minimumSize = java.awt.Dimension(WindowMemory.MIN_WIDTH.toInt(), WindowMemory.MIN_HEIGHT.toInt()) }
            MenuBar {
                Menu(stringResource(Res.string.desktop_menu_file)) {
                    Item(
                        stringResource(Res.string.desktop_menu_settings),
                        shortcut = KeyShortcut(Key.Comma, meta = isMac, ctrl = !isMac),
                        onClick = { deepLink.value = DeepLinkTarget.Settings },
                    )
                    Separator()
                    Item(stringResource(Res.string.desktop_menu_quit), shortcut = KeyShortcut(Key.Q, meta = isMac, ctrl = !isMac), onClick = quit)
                }
            }
            DiscographyTheme { Surface(Modifier.fillMaxSize()) { Shell(data, deepLink, back) } }
        }
    }
}

private val isMac = System.getProperty("os.name").orEmpty().startsWith("Mac", ignoreCase = true)

/** Seeds the catalog, then shows the shared app shell (the same `DiscographyApp` as Android). */
@Composable
private fun Shell(data: DesktopData, deepLink: MutableStateFlow<DeepLinkTarget?>, back: SharedFlow<Unit>?) {
    val catalog = remember { catalogDirectory() }
    if (!File(catalog, "catalog.json").isFile) {
        Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.desktop_catalog_missing_title), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(Res.string.desktop_catalog_missing_text, catalog.absolutePath))
        }
        return
    }
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(data) {
        data.start()
        ready = true
    }
    if (!ready) {
        Text(stringResource(Res.string.desktop_loading), Modifier.padding(24.dp))
        return
    }
    val importRequest = remember { MutableStateFlow<String?>(null) }
    val addRequest = remember { MutableStateFlow<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(snackbar) { DesktopMessages.flow.collect { snackbar.showSnackbar(it) } }
    KoinIsolatedContext(context = data.koinApp) {
        Box(Modifier.fillMaxSize()) {
            DiscographyApp(
                deepLink = deepLink,
                onDeepLinkHandled = { deepLink.value = null },
                importRequest = importRequest,
                onImportHandled = { importRequest.value = null },
                addRequest = addRequest,
                onAddHandled = { addRequest.value = null },
                backRequests = back,
            )
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
        }
    }
}
