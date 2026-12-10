package eu.kanade.tachiyomi.ui.player.media3

import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import androidx.media3.common.text.Cue
import kotlin.math.roundToInt

// AM (MEDIA3_DRM_PLAYER) -->
internal object Media3SubtitleUtils {
    private data class CueSlotKey(
        val lineType: Int,
        val quantizedLine: Int,
        val lineAnchor: Int,
        val quantizedPosition: Int,
        val positionAnchor: Int,
        val textAlignment: Layout.Alignment?,
        val verticalType: Int,
    )

    /**
     * Media3's CanvasSubtitleOutput draws each Cue independently, so simultaneous ASS/VTT cues
     * that share the same anchor/position (e.g. two bottom-center `\an2` lines without `\pos`)
     * render directly on top of each other. Group colliding text cues into a single multi-line
     * Cue so SubtitlePainter stacks them cleanly while preserving Spanned formatting.
     */
    fun deoverlapCues(cues: List<Cue>): List<Cue> {
        if (cues.size <= 1) return cues

        val slotOrder = LinkedHashMap<CueSlotKey, MutableList<Cue>>()
        val resultSlots = ArrayList<Any>(cues.size)

        for (cue in cues) {
            val text = cue.text
            if (cue.bitmap != null || text.isNullOrBlank()) {
                resultSlots.add(cue)
                continue
            }
            val key = CueSlotKey(
                lineType = cue.lineType,
                quantizedLine = quantize(cue.line),
                lineAnchor = cue.lineAnchor,
                quantizedPosition = quantize(cue.position),
                positionAnchor = cue.positionAnchor,
                textAlignment = cue.textAlignment,
                verticalType = cue.verticalType,
            )
            val bucket = slotOrder[key]
            if (bucket == null) {
                val newBucket = mutableListOf(cue)
                slotOrder[key] = newBucket
                resultSlots.add(newBucket)
            } else {
                bucket.add(cue)
            }
        }

        return resultSlots.map { entry ->
            when (entry) {
                is Cue -> entry
                else -> {
                    @Suppress("UNCHECKED_CAST")
                    val bucket = entry as List<Cue>
                    if (bucket.size == 1) {
                        bucket.first()
                    } else {
                        val mergedText = joinCueTexts(bucket.mapNotNull { it.text })
                        bucket.first().buildUpon().setText(mergedText).build()
                    }
                }
            }
        }
    }

    private fun quantize(value: Float): Int =
        if (value == Cue.DIMEN_UNSET) Int.MIN_VALUE else (value * 1000f).roundToInt()

    private fun joinCueTexts(texts: List<CharSequence>): CharSequence {
        if (texts.size == 1) return texts.first()
        if (texts.none { it is Spanned }) {
            return buildString {
                texts.forEachIndexed { index, text ->
                    if (index > 0 && isNotEmpty() && last() != '\n') {
                        append('\n')
                    }
                    append(text)
                }
            }
        }
        val builder = SpannableStringBuilder()
        texts.forEachIndexed { index, text ->
            if (index > 0 && builder.isNotEmpty() && builder[builder.length - 1] != '\n') {
                builder.append('\n')
            }
            builder.append(text)
        }
        return builder
    }
}
// <-- AM (MEDIA3_DRM_PLAYER)
