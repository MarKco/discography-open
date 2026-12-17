package com.ilsecondodasinistra.discography.core.data.sync

import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.model.UserPreferences
import java.lang.reflect.Proxy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSyncSourceTest {

    /** Only what the source uses: the preferences flow and `restore`. */
    private fun repository(state: MutableStateFlow<UserPreferences>): UserPreferencesRepository =
        Proxy.newProxyInstance(javaClass.classLoader, arrayOf(UserPreferencesRepository::class.java)) { _, method, args ->
            when (method.name) {
                "getPreferences" -> state
                "restore" -> { state.value = args[0] as UserPreferences; Unit }
                else -> error("unexpected ${method.name}")
            }
        } as UserPreferencesRepository

    @Test
    fun onlyTheSettingsThatDifferFromTheDefaultAreEntities() = runTest {
        val state = MutableStateFlow(UserPreferences())
        val source = SettingsSyncSource(repository(state))
        assertTrue(source.snapshot().isEmpty())
        state.value = UserPreferences(birthYear = 1990, hideRipOffs = true)
        assertEquals(setOf("birthYear", "hideRipOffs"), source.snapshot().keys)
        assertEquals("1990", source.snapshot().getValue("birthYear"))
    }

    @Test
    fun anIncomingSettingChangesOnlyThatOne() = runTest {
        val state = MutableStateFlow(UserPreferences(birthYear = 1990))
        val source = SettingsSyncSource(repository(state))
        source.apply(mapOf("hideRipOffs" to "true"), emptySet())
        assertTrue(state.value.hideRipOffs)
        assertEquals(1990, state.value.birthYear)
    }

    @Test
    fun aDeletionPutsTheSettingBackToItsDefault() = runTest {
        val state = MutableStateFlow(UserPreferences(birthYear = 1990, hideRipOffs = true))
        val source = SettingsSyncSource(repository(state))
        source.apply(emptyMap(), setOf("hideRipOffs"))
        assertEquals(UserPreferences().hideRipOffs, state.value.hideRipOffs)
        assertEquals(1990, state.value.birthYear)
    }

    @Test
    fun whatAnApplyWritesIsWhatTheSnapshotThenReads() = runTest {
        val state = MutableStateFlow(UserPreferences())
        val source = SettingsSyncSource(repository(state))
        source.apply(mapOf("birthYear" to "1975", "quizReported" to "[\"a\",\"b\"]"), emptySet())
        val snapshot = source.snapshot()
        assertEquals(setOf("birthYear", "quizReported"), snapshot.keys)
        assertEquals(setOf("a", "b"), state.value.quizReported)
    }

    @Test
    fun whatADeviceKeepsForItselfNeverTravelsAndWhatOlderVersionsSendIsIgnored() = runTest {
        val state = MutableStateFlow(UserPreferences(birthYear = 1990, crateHaptics = false, collapsedCards = setOf("genre")))
        val source = SettingsSyncSource(repository(state))
        assertEquals(setOf("birthYear"), source.snapshot().keys)
        // An older device still sends them (and may send their deletion): nothing changes here, and they are forgotten without a tombstone.
        source.apply(mapOf("collapsedCards" to "\"style\"", "crateHaptics" to "true"), setOf("radarCards"))
        assertEquals(setOf("genre"), state.value.collapsedCards)
        assertFalse(state.value.crateHaptics)
        assertTrue(source.retired("collapsedCards"))
        assertFalse(source.retired("birthYear"))
    }
}
