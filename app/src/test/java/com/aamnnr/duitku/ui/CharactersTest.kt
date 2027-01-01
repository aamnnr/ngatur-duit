package com.aamnnr.duitku.ui

import com.aamnnr.duitku.ui.components.characterKeys
import org.junit.Assert.assertEquals
import org.junit.Test

class CharactersTest {
    @Test
    fun everyPickableIconHasACharacter() {
        assertEquals(emptySet<String>(), (AppIcons.categoryKeys + AppIcons.walletKeys).toSet() - characterKeys)
    }
}
