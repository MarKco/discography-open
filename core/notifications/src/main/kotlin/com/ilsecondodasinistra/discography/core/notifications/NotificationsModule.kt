package com.ilsecondodasinistra.discography.core.notifications

import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingListener
import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingRefresher
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.binds
import org.koin.dsl.module

/** The "Metti su" notification listens to the turntable. */
fun notificationsModule() = module {
    singleOf(::NowPlayingNotifier) binds arrayOf(NowPlayingListener::class, NowPlayingRefresher::class)
}
