package org.matirelire.android

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal data class SuggestionContent(val choices: List<Pair<String, String>>, val tag: String,
    val anchor: Rect, val select: (Int) -> Unit)
internal class SuggestionHostState {
    var content by mutableStateOf<SuggestionContent?>(null)
}
internal val LocalSuggestionHost = staticCompositionLocalOf<SuggestionHostState?> { null }

/** A fixed full-width viewport below the fields; only its content scrolls. */
@Composable
internal fun EntrySuggestionHost(content: @Composable () -> Unit) {
    val host = remember { SuggestionHostState() }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    Column(Modifier.fillMaxWidth().onGloballyPositioned { bounds = Rect(it.positionInRoot(), it.size.toSize()) }) {
        CompositionLocalProvider(LocalSuggestionHost provides host) { content() }
        host.content?.let { current ->
            key(current.tag, current.choices) {
                val scroll = rememberScrollState()
                val density = LocalDensity.current
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val available = with(density) { maxWidth.toPx() }
                    val leading = (current.anchor.left - bounds.left).coerceIn(0f, available.coerceAtLeast(0f))
                    EntrySuggestionStrip(current.choices, current.tag, current.select,
                        Modifier.fillMaxWidth(), scroll, with(density) { leading.toDp() })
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
    scroll: androidx.compose.foundation.ScrollState = rememberScrollState(), leadingSpace: Dp = 0.dp) {
    Box(modifier.background(androidx.compose.ui.graphics.Color(0xFFDDEBDD), RoundedCornerShape(6.dp)).testTag(tag)
        .padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(scroll).padding(start = leadingSpace),
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            choices.forEachIndexed { index, (text, itemTag) ->
                OutlinedButton(onClick = { select(index) }, shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = AppPalette.Sage, contentColor = AppPalette.Ink),
                    border = BorderStroke(2.dp, AppPalette.Teal),
                    modifier = Modifier.heightIn(min = 48.dp).testTag(itemTag)) {
                    Text(text, maxLines = 1)
                }
            }
        }
    }
}
