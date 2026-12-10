package eu.kanade.tachiyomi.ui.player.media3

import android.text.Layout
import androidx.media3.common.text.Cue
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class Media3SubtitleUtilsTest {
    @Test
    fun `deoverlapCues returns input list unchanged when zero or one cue`() {
        val empty = emptyList<Cue>()
        assertSame(empty, Media3SubtitleUtils.deoverlapCues(empty))

        val single = listOf(bottomCenterCue("Hello"))
        assertSame(single, Media3SubtitleUtils.deoverlapCues(single))
    }

    @Test
    fun `deoverlapCues merges simultaneous bottom-center cues into stacked lines`() {
        val speech = bottomCenterCue("Did you hear that?")
        val innerThought = bottomCenterCue("(Keep calm...)")

        val result = Media3SubtitleUtils.deoverlapCues(listOf(speech, innerThought))

        assertEquals(1, result.size)
        assertEquals("Did you hear that?\n(Keep calm...)", result[0].text.toString())
        assertEquals(0.95f, result[0].line)
        assertEquals(Cue.ANCHOR_TYPE_END, result[0].lineAnchor)
    }

    @Test
    fun `deoverlapCues avoids double newline when first cue already ends with newline`() {
        val first = bottomCenterCue("Line one\n")
        val second = bottomCenterCue("Line two")

        val result = Media3SubtitleUtils.deoverlapCues(listOf(first, second))

        assertEquals(1, result.size)
        assertEquals("Line one\nLine two", result[0].text.toString())
    }

    @Test
    fun `deoverlapCues keeps top and positioned cues separate from bottom dialogue`() {
        val bottom1 = bottomCenterCue("Dialogue 1")
        val topSign = Cue.Builder()
            .setText("Episode Title")
            .setLine(0.05f, Cue.LINE_TYPE_FRACTION)
            .setLineAnchor(Cue.ANCHOR_TYPE_START)
            .setPosition(0.5f)
            .setPositionAnchor(Cue.ANCHOR_TYPE_MIDDLE)
            .setTextAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        val bottom2 = bottomCenterCue("(Inner thought)")
        val customPos = Cue.Builder()
            .setText("Signboard")
            .setLine(0.30f, Cue.LINE_TYPE_FRACTION)
            .setLineAnchor(Cue.ANCHOR_TYPE_MIDDLE)
            .setPosition(0.20f)
            .setPositionAnchor(Cue.ANCHOR_TYPE_MIDDLE)
            .setTextAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()

        val result = Media3SubtitleUtils.deoverlapCues(listOf(bottom1, topSign, bottom2, customPos))

        assertEquals(3, result.size)
        assertEquals("Dialogue 1\n(Inner thought)", result[0].text.toString())
        assertEquals("Episode Title", result[1].text.toString())
        assertEquals("Signboard", result[2].text.toString())
    }

    @Test
    fun `deoverlapCues merges cues with unset line and position`() {
        val first = Cue.Builder().setText("First").build()
        val second = Cue.Builder().setText("Second").build()

        val result = Media3SubtitleUtils.deoverlapCues(listOf(first, second))

        assertEquals(1, result.size)
        assertEquals("First\nSecond", result[0].text.toString())
    }

    private fun bottomCenterCue(text: String): Cue = Cue.Builder()
        .setText(text)
        .setLine(0.95f, Cue.LINE_TYPE_FRACTION)
        .setLineAnchor(Cue.ANCHOR_TYPE_END)
        .setPosition(0.5f)
        .setPositionAnchor(Cue.ANCHOR_TYPE_MIDDLE)
        .setTextAlignment(Layout.Alignment.ALIGN_CENTER)
        .build()
}
