package com.wander.android.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import org.junit.Assert.assertEquals
import org.junit.Test

/** A style left out of the scale falls back to Material's own, in the phone's font, unnoticed. */
class TypeTest {
    @Test
    fun everyStyleIsInOneOfTheAppsOwnFonts() {
        val own = setOf(WandaTypography.titleLarge.fontFamily, WandaTypography.bodyLarge.fontFamily)
        val strays = Typography::class.java.methods
            .filter { it.returnType == TextStyle::class.java && it.parameterCount == 0 }
            .filterNot { (it.invoke(WandaTypography) as TextStyle).fontFamily in own }
            .map { it.name }
        assertEquals(emptyList<String>(), strays)
    }
}
