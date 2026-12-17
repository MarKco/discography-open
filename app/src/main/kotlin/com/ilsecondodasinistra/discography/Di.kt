package com.ilsecondodasinistra.discography

import com.ilsecondodasinistra.discography.core.data.androidDataModule
import com.ilsecondodasinistra.discography.core.data.dataModule
import com.ilsecondodasinistra.discography.core.database.androidDatabasesModule
import com.ilsecondodasinistra.discography.core.database.databaseDaosModule
import com.ilsecondodasinistra.discography.core.notifications.notificationsModule
import com.ilsecondodasinistra.discography.feature.addrelease.addreleaseModule
import com.ilsecondodasinistra.discography.feature.artist.artistModule
import com.ilsecondodasinistra.discography.feature.collection.collectionModule
import com.ilsecondodasinistra.discography.feature.detail.detailModule
import com.ilsecondodasinistra.discography.feature.kpis.kpisModule
import com.ilsecondodasinistra.discography.feature.listeningstats.listeningstatsModule
import com.ilsecondodasinistra.discography.feature.overview.overviewModule
import com.ilsecondodasinistra.discography.feature.quiz.androidQuizModule
import com.ilsecondodasinistra.discography.feature.quiz.quizModule
import com.ilsecondodasinistra.discography.feature.random.randomModule
import com.ilsecondodasinistra.discography.feature.paths.pathsModule
import com.ilsecondodasinistra.discography.feature.separation.separationModule
import com.ilsecondodasinistra.discography.feature.settings.androidSettingsModule
import com.ilsecondodasinistra.discography.feature.settings.settingsModule
import com.ilsecondodasinistra.discography.feature.spending.spendingModule
import com.ilsecondodasinistra.discography.feature.widget.widgetModule
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** What only the Android app has: the main ViewModel (splash, widgets, intents). */
fun androidAppModule() = module {
    viewModel { MainViewModel(get(), get()) }
}

/**
 * Everything the Android app's Koin container is made of. Functions, not vals: Koin keeps the singletons inside the module objects, so a
 * module instance must not be loaded into two containers.
 */
fun appModules() = listOf(
    androidDatabasesModule(), databaseDaosModule(), androidDataModule(), dataModule(), notificationsModule(), widgetModule(),
    androidAppModule(), sharedAppModule(), addreleaseModule(), artistModule(), collectionModule(), detailModule(), kpisModule(), listeningstatsModule(), overviewModule(),
    quizModule(), androidQuizModule(), randomModule(), pathsModule(), separationModule(), settingsModule(), androidSettingsModule(), spendingModule(),
)
