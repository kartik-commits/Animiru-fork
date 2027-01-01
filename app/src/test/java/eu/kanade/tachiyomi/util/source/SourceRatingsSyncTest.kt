package eu.kanade.tachiyomi.util.source

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SourceRatingsSyncTest {

    @Test
    fun `optimistic episode vote handles add toggle and switch`() {
        val initial = RemoteEpisodeRating(up = 10, down = 2, total = 12, userRating = "none")

        val liked = initial.applyOptimisticVote("up")
        assertEquals(RemoteEpisodeRating(up = 11, down = 2, total = 13, userRating = "up"), liked)

        val unliked = liked.applyOptimisticVote("up")
        assertEquals(initial, unliked)

        val switched = liked.applyOptimisticVote("down")
        assertEquals(RemoteEpisodeRating(up = 10, down = 3, total = 13, userRating = "down"), switched)

        val cleared = switched.applyOptimisticVote("down")
        assertEquals(initial, cleared)
    }

    @Test
    fun `formatCount formats compact numbers`() {
        assertEquals("0", SourceRatingsSync.formatCount(-5))
        assertEquals("842", SourceRatingsSync.formatCount(842))
        assertEquals("1K", SourceRatingsSync.formatCount(1_000))
        assertEquals("12.4K", SourceRatingsSync.formatCount(12_400))
        assertEquals("1.5M", SourceRatingsSync.formatCount(1_500_000))
        assertEquals("2B", SourceRatingsSync.formatCount(2_000_000_000))
    }

    @Test
    fun `parseContentRating and parseEpisodeRating decode normalized json`() {
        assertEquals(
            RemoteContentRating(average = 4.8f, total = 12400L, userRating = 5),
            SourceRatingsSync.parseContentRating("""{"average":4.8,"total":12400,"userRating":5}"""),
        )
        assertEquals(
            RemoteEpisodeRating(up = 1200L, down = 45L, total = 1245L, userRating = "down"),
            SourceRatingsSync.parseEpisodeRating("""{"up":1200,"down":45,"total":1245,"userRating":"down"}"""),
        )
    }
}
