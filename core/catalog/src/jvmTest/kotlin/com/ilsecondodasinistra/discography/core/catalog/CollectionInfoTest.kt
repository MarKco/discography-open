package com.ilsecondodasinistra.discography.core.catalog

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

class CollectionInfoTest {
    private fun release(json: String) = Json.parseToJsonElement(json).jsonObject

    @Test
    fun doubleLpLooksLikeTheExport() {
        val info = CollectionInfo.forNewRelease(
            release(
                """{"formats":[{"name":"Vinyl","qty":"2","descriptions":["LP","Album","Reissue","Remastered"]}],
                    "labels":[{"name":"[pias]","catno":"PIASC1062DLP"},{"name":"Roadrunner (2)","catno":"none"}]}""",
            ),
            dateAdded = "2026-10-03 10:00:00",
        )
        assertEquals("2xLP, Album, RE, RM", info.formatDisplay)
        assertEquals("PIASC1062DLP", info.catalogNumber)
        assertEquals("[pias], Roadrunner", info.labelDisplay)
        assertEquals("Uncategorized", info.folder)
    }

    @Test
    fun singleSevenInch() {
        val info = CollectionInfo.forNewRelease(
            release("""{"formats":[{"name":"Vinyl","qty":"1","descriptions":["7\"","45 RPM","Single"]}],"labels":[]}"""),
            dateAdded = "",
        )
        assertEquals("7\", 45 RPM, Single", info.formatDisplay)
        assertEquals("", info.catalogNumber)
    }
}
