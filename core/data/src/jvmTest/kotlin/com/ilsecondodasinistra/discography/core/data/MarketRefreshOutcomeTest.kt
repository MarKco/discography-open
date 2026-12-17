package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.data.discogs.DiscogsException.Reason
import org.junit.Assert.assertEquals
import org.junit.Test

class MarketRefreshOutcomeTest {
    @Test
    fun noTokenStopsQuietly() {
        assertEquals(RefreshOutcome.Stop, refreshFailureOutcome(Reason.NoToken, 0, 0))
    }

    @Test
    fun aMissingReleaseIsSkipped() {
        assertEquals(RefreshOutcome.Skip, refreshFailureOutcome(Reason.NotFound, 0, 0))
    }

    @Test
    fun rateLimitsAndNetworkProblemsRetryUntilTheCap() {
        assertEquals(RefreshOutcome.Retry, refreshFailureOutcome(Reason.RateLimited, 0, 0))
        assertEquals(RefreshOutcome.Retry, refreshFailureOutcome(Reason.Network, MAX_REFRESH_ATTEMPTS - 2, 0))
        assertEquals(RefreshOutcome.GiveUp, refreshFailureOutcome(Reason.Network, MAX_REFRESH_ATTEMPTS - 1, 0))
        assertEquals(RefreshOutcome.GiveUp, refreshFailureOutcome(Reason.RateLimited, 99, 0))
    }

    @Test
    fun aServerErrorIsAboutOneReleaseUntilItRepeats() {
        assertEquals(RefreshOutcome.Skip, refreshFailureOutcome(Reason.Server, 0, 1))
        assertEquals(RefreshOutcome.Skip, refreshFailureOutcome(Reason.Server, 0, MAX_CONSECUTIVE_SERVER_ERRORS - 1))
        assertEquals(RefreshOutcome.GiveUp, refreshFailureOutcome(Reason.Server, 0, MAX_CONSECUTIVE_SERVER_ERRORS))
    }
}
