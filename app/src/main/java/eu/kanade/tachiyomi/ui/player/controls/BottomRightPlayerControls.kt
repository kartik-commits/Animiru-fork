/*
 * Copyright 2024 Abdallah Mehiz
 * https://github.com/abdallahmehiz/mpvKt
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsButton
import eu.kanade.tachiyomi.util.source.RemoteEpisodeRating
import eu.kanade.tachiyomi.util.source.SourceRatingsSync
import eu.kanade.tachiyomi.util.system.castIncluded
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.AspectRatio
import mihon.icons.materialsymbols.rounded.PhotoCamera
import mihon.icons.materialsymbols.rounded.PictureInPictureAlt
import mihon.icons.materialsymbols.rounded.ThumbDown
import mihon.icons.materialsymbols.rounded.ThumbUp
import mihon.icons.materialsymbols.roundedfilled.ThumbDown
import mihon.icons.materialsymbols.roundedfilled.ThumbUp
import tachiyomi.cast.CastButton
import tachiyomi.presentation.core.components.material.padding

@Composable
fun BottomRightPlayerControls(
    castEnabled: Boolean,
    castLoading: Boolean,
    castError: Boolean,
    isPipAvailable: Boolean,
    showScreenshot: Boolean = true,
    showAspectRatio: Boolean = true,
    onAspectClick: () -> Unit,
    onPipClick: () -> Unit,
    onScrenshotClick: () -> Unit,
    episodeRating: RemoteEpisodeRating? = null,
    onRateEpisode: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (castIncluded && castEnabled) {
            CastButton(
                loading = castLoading,
                error = castError,
                verticalSpacing = MaterialTheme.padding.small,
            )
        }

        if (showScreenshot) {
            ControlsButton(
                MaterialSymbols.Rounded.PhotoCamera,
                onClick = onScrenshotClick,
                verticalSpacing = MaterialTheme.padding.small,
            )
        }

        if (episodeRating != null) {
            val isLiked = episodeRating.userRating == "up"
            val isDisliked = episodeRating.userRating == "down"
            EpisodeRatingButton(
                icon = if (isLiked) MaterialSymbols.RoundedFilled.ThumbUp else MaterialSymbols.Rounded.ThumbUp,
                count = episodeRating.up,
                active = isLiked,
                contentDescription = "Like episode",
                onClick = { onRateEpisode("up") },
            )
            EpisodeRatingButton(
                icon = if (isDisliked) MaterialSymbols.RoundedFilled.ThumbDown else MaterialSymbols.Rounded.ThumbDown,
                count = episodeRating.down,
                active = isDisliked,
                contentDescription = "Dislike episode",
                onClick = { onRateEpisode("down") },
            )
        }

        if (isPipAvailable) {
            ControlsButton(
                MaterialSymbols.Rounded.PictureInPictureAlt,
                onClick = onPipClick,
                verticalSpacing = MaterialTheme.padding.small,
            )
        }

        if (showAspectRatio) {
            ControlsButton(
                MaterialSymbols.Rounded.AspectRatio,
                onClick = onAspectClick,
                verticalSpacing = MaterialTheme.padding.small,
            )
        }
    }
}

@Composable
private fun EpisodeRatingButton(
    icon: ImageVector,
    count: Long,
    active: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val clickEvent = LocalPlayerButtonsClickEvent.current
    val tint = if (active) MaterialTheme.colorScheme.primary else Color.White
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .combinedClickable(
                onClick = {
                    clickEvent()
                    onClick()
                },
            )
            .padding(
                horizontal = MaterialTheme.padding.small,
                vertical = MaterialTheme.padding.small,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = SourceRatingsSync.formatCount(count),
            color = tint,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
