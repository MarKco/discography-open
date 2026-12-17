package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingListener
import com.ilsecondodasinistra.discography.core.model.NowPlaying
import org.junit.Assert.assertEquals
import org.junit.Test
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.koinApplication
import org.koin.dsl.module

/**
 * The notification and the widgets are both [NowPlayingListener]s declared in different Koin modules: the controller must get all of them
 * (it was a Hilt multibinding; Koin only warns that the second `bind` overrides the type index, but `getAll` still returns every definition).
 */
class NowPlayingListenersWiringTest {
    private class First : NowPlayingListener {
        override suspend fun onNowPlayingChanged(nowPlaying: NowPlaying?) = Unit
    }

    private class Second : NowPlayingListener {
        override suspend fun onNowPlayingChanged(nowPlaying: NowPlaying?) = Unit
    }

    @Test
    fun everyListenerBoundInAnyModuleIsCollected() {
        val koin = koinApplication {
            modules(
                module { singleOf(::First) bind NowPlayingListener::class },
                module { singleOf(::Second) bind NowPlayingListener::class },
                module { single<Set<NowPlayingListener>> { getAll<NowPlayingListener>().toSet() } },
            )
        }.koin
        assertEquals(setOf("First", "Second"), koin.get<Set<NowPlayingListener>>().map { it::class.simpleName }.toSet())
    }

    @Test
    fun noListenerIsFine() {
        val koin = koinApplication { modules(module { single<Set<NowPlayingListener>> { getAll<NowPlayingListener>().toSet() } }) }.koin
        assertEquals(emptySet<NowPlayingListener>(), koin.get<Set<NowPlayingListener>>())
    }
}
