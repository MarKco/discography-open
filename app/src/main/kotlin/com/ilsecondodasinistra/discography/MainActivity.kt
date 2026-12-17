package com.ilsecondodasinistra.discography

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.ilsecondodasinistra.discography.core.designsystem.theme.DiscographyTheme
import com.ilsecondodasinistra.discography.feature.widget.WidgetDeepLink
import com.ilsecondodasinistra.discography.navigation.DiscographyApp
import com.ilsecondodasinistra.discography.core.data.sync.SyncController
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModel()

    private val sync: SyncController by inject()


    // Pending requests live in the ViewModel: a rotation during the first launch's splash must not lose them.
    private val deepLink get() = viewModel.deepLink
    private val importRequest get() = viewModel.importRequest
    private val addRequest get() = viewModel.addRequest

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { !viewModel.ready.value }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Reopened from Recents: Android hands back the intent that first started the task (a file, a
        // shared link), already handled back then.
        val fromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromHistory) {
            deepLink.value = WidgetDeepLink.parse(intent)
            importRequest.value = importUri(intent)
            addRequest.value = sharedText(intent)
        }
        setContent {
            DiscographyTheme {
                if (viewModel.ready.collectAsStateValue()) {
                    DiscographyApp(
                        deepLink = deepLink,
                        onDeepLinkHandled = { deepLink.value = null },
                        importRequest = importRequest,
                        onImportHandled = { importRequest.value = null },
                        addRequest = addRequest,
                        onAddHandled = { addRequest.value = null },
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // The folder sync, if the user wants it when the app opens (and not more often than they chose).
        sync.onAppOpened()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        WidgetDeepLink.parse(intent)?.let { deepLink.value = it }
        importUri(intent)?.let { importRequest.value = it }
        sharedText(intent)?.let { addRequest.value = it }
    }

    private fun sharedText(intent: Intent?): String? = intent
        ?.takeIf { it.action == Intent.ACTION_SEND && it.type?.startsWith("text/") == true }
        ?.getStringExtra(Intent.EXTRA_TEXT)
        ?.takeIf { it.isNotBlank() }

    private fun importUri(intent: Intent?): String? = intent
        ?.takeIf { it.action == Intent.ACTION_VIEW }
        ?.data
        ?.takeIf { it.scheme == "content" || it.scheme == "file" }
        ?.toString()
}
