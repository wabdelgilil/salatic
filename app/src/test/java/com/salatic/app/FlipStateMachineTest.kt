package com.salatic.app

import com.salatic.app.service.FlipStateMachine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlipStateMachineTest {

    @Test
    fun triggersOnceWhenUprightPhoneIsFlippedFaceDownAndHeld() {
        val sm = FlipStateMachine(holdDurationMs = 350L)

        // Starts upright (+9.5)
        assertFalse(sm.onSample(9.5f, 0L))
        assertFalse(sm.onSample(9.2f, 100L))

        // Flipped face-down (-9.0)
        assertFalse(sm.onSample(-9.0f, 500L))
        assertFalse(sm.onSample(-9.2f, 700L))
        // Sustained >= 350ms -> triggers!
        assertTrue(sm.onSample(-9.1f, 860L))
        // Subsequent samples do NOT re-trigger
        assertFalse(sm.onSample(-9.3f, 1000L))
    }

    @Test
    fun briefTiltDoesNotTriggerSilence() {
        val sm = FlipStateMachine(holdDurationMs = 350L)

        assertFalse(sm.onSample(9.5f, 0L))
        assertFalse(sm.onSample(-8.5f, 100L))
        assertFalse(sm.onSample(-8.5f, 300L)) // only 200ms
        // Returned upright before 350ms
        assertFalse(sm.onSample(5.0f, 350L))
        assertFalse(sm.onSample(8.0f, 600L))
    }

    @Test
    fun phoneAlreadyFaceDownAtStartDoesNotFalseTriggerUntilLiftedAndFlippedAgain() {
        val sm = FlipStateMachine(holdDurationMs = 350L)

        // Starts already face-down on a desk
        assertFalse(sm.onSample(-9.6f, 0L))
        assertFalse(sm.onSample(-9.5f, 500L))
        assertFalse(sm.onSample(-9.6f, 2000L))

        // User picks phone up
        assertFalse(sm.onSample(4.0f, 2500L))

        // User flips it back face-down to silence
        assertFalse(sm.onSample(-9.0f, 3000L))
        assertTrue(sm.onSample(-9.2f, 3400L))
    }
}
