package com.kurs.epubreader.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kurs.epubreader.core.resources.R as CoreR
import com.kurs.epubreader.domain.model.ReaderContentItem

@Composable
internal fun ReaderPage(
    pageItems: List<ReaderContentItem>,
    bodyStyle: TextStyle,
    imageMaxHeight: Dp,
    imageRequestForBytes: (ByteArray) -> ImageRequest,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    if (pageItems.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(id = CoreR.string.reader_no_text),
                color = colors.onSurfaceVariant,
            )
        }
        return
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top),
    ) {
        for (item in pageItems) {
            when (item) {
                is ReaderContentItem.Text -> {
                    Text(text = item.value, style = bodyStyle)
                }

                is ReaderContentItem.Image -> {
                    AsyncImage(
                        model = imageRequestForBytes(item.bytes),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = imageMaxHeight)
                            .wrapContentHeight()
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderBottomSlider(
    sliderPage: Float,
    pageLabel: String,
    lastPage: Int,
    sliderIsDragged: Boolean,
    interactionSource: MutableInteractionSource,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(vertical = 4.dp),
    ) {
        if (sliderIsDragged) {
            val targetPage = sliderPage.toInt().coerceIn(0, lastPage) + 1
            Text(
                text = stringResource(id = CoreR.string.reader_go_to_page, targetPage),
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary,
                modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Slider(
                value = sliderPage,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = 0f..lastPage.toFloat().coerceAtLeast(0f),
                interactionSource = interactionSource,
                thumb = {
                    SliderDefaults.Thumb(
                        interactionSource = interactionSource,
                        thumbSize = DpSize(10.dp, 10.dp),
                    )
                },
                track = { sliderState ->
                    SliderDefaults.Track(
                        sliderState = sliderState,
                        modifier = Modifier.height(2.dp),
                        drawStopIndicator = {},
                        thumbTrackGapSize = 0.dp,
                    )
                },
                modifier = Modifier.weight(1f),
            )
            Text(
                text = pageLabel,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onBackground,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(end = 4.dp),
            )
        }
    }
}

internal fun chapterIndexForPage(globalPage: Int, chapterStartPages: List<Int>): Int {
    if (chapterStartPages.isEmpty()) return 0
    var idx = 0
    for (i in chapterStartPages.indices) {
        if (globalPage >= chapterStartPages[i]) idx = i
    }
    return idx
}
