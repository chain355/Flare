package dev.dimension.flare.ui.screen.home

import java.text.BreakIterator
import java.util.Locale

/** 正文里一个「词」的字符区间，[start, end)。 */
internal data class WordRange(
    val start: Int,
    val end: Int,
)

/**
 * 单击选词用的词典切分。
 *
 * 只给「点击」用：横划选字是逐字粒度，但单击时按完整词语切换更符合直觉，
 * 所以这里用 ICU 词典切分把正文切成词。
 */
internal object LocalFilterWords {
    fun wordRanges(text: String): List<WordRange> {
        if (text.isBlank()) return emptyList()
        val iterator = BreakIterator.getWordInstance(Locale.CHINESE)
        iterator.setText(text)
        val result = mutableListOf<WordRange>()
        var start = iterator.first()
        var end = iterator.next()
        while (end != BreakIterator.DONE) {
            val piece = text.substring(start, end)
            // 纯空白、纯标点不成词，点它不下手。
            if (piece.any { it.isLetterOrDigit() }) {
                result += WordRange(start, end)
            }
            start = end
            end = iterator.next()
        }
        return result
    }

    fun rangeAt(
        text: String,
        ranges: List<WordRange>,
        offset: Int,
    ): IntRange {
        val hit = ranges.firstOrNull { offset in it.start until it.end }
        return if (hit != null) hit.start until hit.end else offset..offset
    }
}
