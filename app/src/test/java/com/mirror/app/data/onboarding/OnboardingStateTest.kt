package com.mirror.app.data.onboarding

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingStateTest {

    @Test
    fun `cannot finish without all three confirmations`() {
        assertFalse(OnboardingState().canFinish)
        assertFalse(
            OnboardingState(
                ageConfirmed = true,
                noticeAccepted = true,
            ).canFinish,
        )
        assertTrue(
            OnboardingState(
                ageConfirmed = true,
                noticeAccepted = true,
                biologyPool = BiologyPool.MALE,
            ).canFinish,
        )
    }
}
