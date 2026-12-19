package app.astat.irc.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NickColorHarmonizeTest {

    @Test
    fun `harmonizeColor preserves alpha and shifts distinct hue gently toward primary`() {
        val base = Color(0xFF34D399) // Emerald green
        val primary = Color(0xFF0056D2) // Cobalt blue

        val harmonized = harmonizeColor(base, primary)
        assertEquals(base.alpha, harmonized.alpha, 0.001f)
        assertNotEquals(base, harmonized)
        // Same color stays unchanged
        val same = harmonizeColor(primary, primary)
        assertEquals(primary.red, same.red, 0.01f)
        assertEquals(primary.green, same.green, 0.01f)
        assertEquals(primary.blue, same.blue, 0.01f)
    }

    @Test
    fun `softenColorForDarkText lifts luminance toward frost ink`() {
        val darkBlue = Color(0xFF1D4ED8)
        val softened = softenColorForDarkText(darkBlue)
        assertTrue(softened.red > darkBlue.red)
        assertTrue(softened.green > darkBlue.green)
        assertTrue(softened.blue > darkBlue.blue)
    }

    @Test
    fun `nickAccentColor toggles harmonization cleanly`() {
        val plain = nickAccentColor(seed = 42, isDark = true, harmonizeWithPrimary = null)
        val harmonized = nickAccentColor(seed = 42, isDark = true, harmonizeWithPrimary = Color(0xFF0056D2))
        assertNotEquals(plain, harmonized)
    }
}
