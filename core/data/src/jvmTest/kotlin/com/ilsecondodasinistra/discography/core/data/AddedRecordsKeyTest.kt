package com.ilsecondodasinistra.discography.core.data

import org.junit.Test
import org.junit.Assert.assertEquals

class AddedRecordsKeyTest {
    @Test
    fun freeReleaseKeepsItsId() {
        assertEquals("123", AddedRecordsRepository.nextKey(123, setOf("456")))
    }

    @Test
    fun secondCopyGetsASuffix() {
        assertEquals("123-2", AddedRecordsRepository.nextKey(123, setOf("123")))
        assertEquals("123-3", AddedRecordsRepository.nextKey(123, setOf("123", "123-2")))
    }
}
