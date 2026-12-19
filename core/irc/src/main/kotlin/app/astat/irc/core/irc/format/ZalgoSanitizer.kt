package app.astat.irc.core.irc.format

/**
 * Strips Zalgo diacritical mark abuse (stacked Unicode combining marks and
 * combining overlay marks) while preserving normal single accented letters
 * such as `café` or `naïve`.
 */
object ZalgoSanitizer {

    fun sanitize(text: String): String {
        if (text.isEmpty()) return text
        var hasCombining = false
        for (i in text.indices) {
            val ch = text[i]
            if (isCombiningMark(ch)) {
                hasCombining = true
                break
            }
        }
        if (!hasCombining) return text

        val out = StringBuilder(text.length)
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (!isCombiningMark(ch)) {
                out.append(ch)
                i++
                continue
            }
            val start = i
            while (i < text.length && isCombiningMark(text[i])) {
                i++
            }
            val runLen = i - start
            // Single non-overlay combining mark (e.g., decomposed acute/grave accent) is preserved;
            // stacked combining marks (>=2) or Zalgo overlay marks are stripped cleanly.
            if (runLen == 1 && !isZalgoOverlayMark(text[start])) {
                out.append(text[start])
            }
        }
        return out.toString()
    }

    private fun isCombiningMark(ch: Char): Boolean {
        val type = Character.getType(ch)
        if (type == Character.NON_SPACING_MARK.toInt() ||
            type == Character.ENCLOSING_MARK.toInt() ||
            type == Character.COMBINING_SPACING_MARK.toInt()
        ) {
            return true
        }
        val code = ch.code
        return code in 0x0300..0x036F ||
            code in 0x1AB0..0x1AFF ||
            code in 0x1DC0..0x1DFF ||
            code in 0x20D0..0x20FF ||
            code in 0xFE20..0xFE2F
    }

    private fun isZalgoOverlayMark(ch: Char): Boolean {
        val code = ch.code
        return code in 0x0334..0x0338 || code in 0x20D0..0x20FF
    }
}
