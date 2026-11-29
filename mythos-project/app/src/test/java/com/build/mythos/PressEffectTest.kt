package com.build.mythos

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PressEffectTest {
    @Test fun compactButtonsUseCrispScaleAndPush() {
        val spec = pressSpecForWidthDp(44)
        assertTrue(spec.scale in 0.88f..0.95f)
        assertTrue(spec.pushDp > 1.0f)
        assertTrue(spec.downMs in 40L..100L)
        assertTrue(spec.upMs in 100L..220L)
    }

    @Test fun wideRowsUseSubtleScaleSoCardsDoNotDistort() {
        val compact = pressSpecForWidthDp(80)
        val wide = pressSpecForWidthDp(320)
        assertTrue(wide.scale > compact.scale)
        assertTrue(wide.scale < 1.0f)
        assertTrue(wide.pushDp > 0f)
    }

    @Test fun unknownWidthDefaultsToCompactButtonSpec() {
        val spec = pressSpecForWidthDp(0)
        assertTrue(spec.scale < 0.95f)
        assertTrue(spec.pushDp >= 1.5f)
    }

    @Test fun buttonLikeTextExcludesChatMessagesAndMultilineBody() {
        assertTrue(isButtonLikeText("Kirim"))
        assertTrue(isButtonLikeText("Ya, selalu"))
        assertTrue(isButtonLikeText(null))
        assertFalse(isButtonLikeText("Baris satu\nBaris dua"))
        assertFalse(isButtonLikeText("A".repeat(80)))
    }
}
