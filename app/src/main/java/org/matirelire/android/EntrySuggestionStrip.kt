package org.matirelire.android

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

internal data class SuggestionContent(val choices: List<Pair<String, String>>, val tag: String,
    val anchor: Rect, val select: (Int) -> Unit)
internal class SuggestionHostState {
    var content by mutableStateOf<SuggestionContent?>(null)
}
internal val LocalSuggestionHost = staticCompositionLocalOf<SuggestionHostState?> { null }

/** Reserves space below the complete field row, so expanding never covers a neighbouring field. */
@Composable
internal fun EntrySuggestionHost(content: @Composable () -> Unit) {
    val host = remember { SuggestionHostState() }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    Column(Modifier.fillMaxWidth().onGloballyPositioned { bounds = Rect(it.positionInRoot(), it.size.toSize()) }) {
        CompositionLocalProvider(LocalSuggestionHost provides host) { content() }
        host.content?.let { current ->
            key(current.tag) {
                val scroll = rememberScrollState()
                val density = LocalDensity.current
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val available = with(density) { maxWidth.toPx() }
                    val anchorWidth = current.anchor.width.coerceIn(1f, available.coerceAtLeast(1f))
                    val width = (anchorWidth + scroll.value).coerceAtMost(available)
                    val x = (current.anchor.left - bounds.left - scroll.value)
                        .coerceIn(0f, (available - width).coerceAtLeast(0f))
                    EntrySuggestionStrip(current.choices, current.tag, current.select,
                        Modifier.offset { IntOffset(x.roundToInt(), 0) }.width(with(density) { width.toDp() }), scroll)
                }
            }
        }
    }
}

/** Falls back to an inline strip when used outside a financial-field host. */
@Composable
internal fun EntrySuggestions(visible: Boolean, choices: List<Pair<String, String>>, tag: String,
    anchor: Rect, select: (Int) -> Unit) {
    val host = LocalSuggestionHost.current
    val currentSelect = rememberUpdatedState(select)
    val stableSelect: (Int) -> Unit = remember { { currentSelect.value(it) } }
    if (host == null) {
        if (visible && choices.isNotEmpty()) EntrySuggestionStrip(choices, tag, stableSelect)
    } else {
        SideEffect {
            if (visible && choices.isNotEmpty()) host.content = SuggestionContent(choices, tag, anchor, stableSelect)
            else if (host.content?.tag == tag) host.content = null
        }
        DisposableEffect(host, tag) {
            onDispose { if (host.content?.tag == tag) host.content = null }
        }
    }
}

/** Rectangular suggestions stay in the scrollable form, above the IME. Long text scrolls intact. */
@Composable
internal fun EntrySuggestionStrip(choices: List<Pair<String, String>>, tag: String, select: (Int) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    scroll: androidx.compose.foundation.ScrollState = rememberScrollState()) {
    Row(modifier.horizontalScroll(scroll).testTag(tag), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        choices.forEachIndexed { index, (text, itemTag) ->
            OutlinedButton(onClick = { select(index) }, shape = RoundedCornerShape(4.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag(itemTag)) {
                Text(text, maxLines = 1)
            }
        }
    }
}
