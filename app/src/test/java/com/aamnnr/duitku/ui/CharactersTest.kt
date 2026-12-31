package com.aamnnr.duitku.ui

import com.aamnnr.duitku.ui.components.Mood
import com.aamnnr.duitku.ui.components.characterKeys
import com.aamnnr.duitku.ui.components.goalMood
import org.junit.Assert.assertEquals
import org.junit.Test

class CharactersTest {
    @Test
    fun everyPickableIconHasACharacter() {
        assertEquals(emptySet<String>(), (AppIcons.categoryKeys + AppIcons.walletKeys).toSet() - characterKeys)
    }

    @Test
    fun goalsWakeUpAsTheyGrow() {
        assertEquals(Mood.SLEEPY, goalMood(0f))
        assertEquals(Mood.CALM, goalMood(0.18f))
        assertEquals(Mood.HAPPY, goalMood(0.62f))
        assertEquals(Mood.WOW, goalMood(0.91f))
    }
}
