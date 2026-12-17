package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeightEstimateTest {
    @Test
    fun discogsFigureWinsOverTheFormat() {
        assertEquals(300, WeightEstimate.grams(300, FormatCategory.SingleLp))
        assertEquals(230, WeightEstimate.grams(null, FormatCategory.SingleLp))
        assertEquals(460, WeightEstimate.grams(0, FormatCategory.DoubleLp))
    }

    @Test
    fun unknownFormatHasNoWeight() {
        assertNull(WeightEstimate.grams(null, FormatCategory.Other))
        assertEquals(150, WeightEstimate.grams(150, FormatCategory.Other))
    }
}
