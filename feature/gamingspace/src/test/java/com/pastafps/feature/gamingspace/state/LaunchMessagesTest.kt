package com.pastafps.feature.gamingspace.state

import com.pastafps.core.model.FailureCodes
import com.pastafps.core.model.launch.AppAvailability
import com.pastafps.core.model.launch.GameSession
import com.pastafps.core.model.launch.LaunchOutcome
import org.junit.Assert.assertEquals
import org.junit.Test

class LaunchMessagesTest {
    private val session = GameSession("com.example.game", "Example", 1L)

    @Test
    fun started_with_history_maps_to_launched() {
        assertEquals(MessageKind.LAUNCHED, launchMessage(LaunchOutcome.Started(session, true), 7L).kind)
    }

    @Test
    fun started_without_history_is_reported_honestly() {
        assertEquals(MessageKind.HISTORY_NOT_SAVED, launchMessage(LaunchOutcome.Started(session, false), 7L).kind)
    }

    @Test
    fun unavailable_keeps_the_availability_reason() {
        val message = launchMessage(LaunchOutcome.Unavailable(AppAvailability.DISABLED), 7L)
        assertEquals(MessageKind.LAUNCH_UNAVAILABLE, message.kind)
        assertEquals(AppAvailability.DISABLED, message.availability)
    }

    @Test
    fun not_visible_failure_and_other_failures_map_to_different_messages() {
        assertEquals(
            MessageKind.LAUNCH_NOT_VISIBLE,
            launchMessage(LaunchOutcome.Failed(FailureCodes.NOT_VISIBLE), 7L).kind,
        )
        assertEquals(
            MessageKind.LAUNCH_FAILED,
            launchMessage(LaunchOutcome.Failed(FailureCodes.LAUNCH_FAILED), 7L).kind,
        )
    }

    @Test
    fun token_is_carried_through_so_repeated_messages_still_show() {
        assertEquals(42L, launchMessage(LaunchOutcome.Failed(FailureCodes.LAUNCH_FAILED), 42L).token)
    }
}
