package app.astat.irc.core.designsystem.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AstatWindowMetricsTest {

    @Test
    fun classifiesExtraSmallCompactMediumAndExpandedScreens() {
        val tiny = AstatWindowMetrics.fromDimensions(320, 568)
        assertEquals(AstatWidthSizeClass.EXTRA_SMALL, tiny.widthSizeClass)
        assertTrue(tiny.isExtraSmallWidth)
        assertTrue(tiny.isTightHeader)
        assertFalse(tiny.useDualPane)
        assertEquals(8, tiny.horizontalOuterPaddingDp)
        assertEquals(244, tiny.maxBubbleWidthDp)

        val phone = AstatWindowMetrics.fromDimensions(411, 915)
        assertEquals(AstatWidthSizeClass.COMPACT, phone.widthSizeClass)
        assertFalse(phone.isExtraSmallWidth)
        assertFalse(phone.isTightHeader)
        assertEquals(318, phone.maxBubbleWidthDp)

        val foldableUnfolded = AstatWindowMetrics.fromDimensions(700, 840)
        assertEquals(AstatWidthSizeClass.MEDIUM, foldableUnfolded.widthSizeClass)
        assertTrue(foldableUnfolded.isMediumOrLarger)
        assertFalse(foldableUnfolded.useDualPane)
        assertEquals(680, foldableUnfolded.maxContentWidthDp)
        assertEquals(440, foldableUnfolded.maxBubbleWidthDp)

        val tabletLandscape = AstatWindowMetrics.fromDimensions(1024, 720)
        assertEquals(AstatWidthSizeClass.EXPANDED, tabletLandscape.widthSizeClass)
        assertTrue(tabletLandscape.useDualPane)
        assertEquals(348, tabletLandscape.dualPaneMasterWidthDp)
        assertEquals(760, tabletLandscape.maxContentWidthDp)
        assertEquals(480, tabletLandscape.maxBubbleWidthDp)
    }

    @Test
    fun adaptsLandscapeShortHeightsAndLargeAccessibilityFontScale() {
        val landscapePhone = AstatWindowMetrics.fromDimensions(860, 390)
        assertTrue(landscapePhone.isShortHeight)
        assertFalse(landscapePhone.useDualPane)
        assertEquals(218, landscapePhone.maxDialogHeightDp)

        val largeFontPhone = AstatWindowMetrics.fromDimensions(390, 844, fontScale = 1.4f)
        assertFalse(largeFontPhone.isExtraSmallWidth)
        assertTrue(largeFontPhone.isTightHeader)
    }
}
