package org.matirelire.android

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

internal val AppControlShape = RoundedCornerShape(6.dp)

/** A drawn chevron keeps the same stroke and alignment at every font scale. */
@Composable
internal fun AppDropdownChevron(expanded: Boolean = false) {
    val ink = LocalContentColor.current
    Canvas(Modifier.size(20.dp)) {
        val path = Path().apply {
            moveTo(size.width * .28f, size.height * if (expanded) .58f else .42f)
            lineTo(size.width * .5f, size.height * if (expanded) .36f else .64f)
            lineTo(size.width * .72f, size.height * if (expanded) .58f else .42f)
        }
        drawPath(path, ink, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** Shared 36 dp visible frame inside a 48 dp target; grows with multiline content. */
@Composable
internal fun AppControlFrame(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Box(modifier.heightIn(min = 48.dp)) {
        Surface(Modifier.matchParentSize().padding(vertical = 6.dp), shape = AppControlShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            color = MaterialTheme.colorScheme.surface) {}
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 48.dp).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

/** Compact visible frames live inside a 48 dp minimum touch target. */
@Composable
internal fun AppRectangle(label: String, modifier: Modifier = Modifier, leadingIcon: Int? = null,
    dropdown: Boolean = false, onClick: () -> Unit) {
    AppControlFrame(modifier.clickable(role = Role.Button, onClick = onClick)) {
        if (leadingIcon != null) {
            Icon(androidx.compose.ui.res.painterResource(leadingIcon), null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, Modifier.weight(1f).padding(vertical = 6.dp), style = MaterialTheme.typography.bodyMedium)
        if (dropdown) AppDropdownChevron()
    }
}

/** A single outlined group, with no internal dividers or pill-shaped options. */
@Composable
internal fun <T> AppSegments(values: List<T>, selectedValue: T, label: @Composable (T) -> String,
    tag: String, enabled: (T) -> Boolean = { true }, onSelect: (T) -> Unit) {
    val shape = AppControlShape
    Box(Modifier.fillMaxWidth().testTag(tag)) {
        Surface(Modifier.matchParentSize().padding(vertical = 6.dp), shape = shape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            color = MaterialTheme.colorScheme.surface) {}
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 48.dp).selectableGroup(),
            verticalAlignment = Alignment.CenterVertically) {
            values.forEach { value ->
                val selected = selectedValue == value
                Box(Modifier.weight(1f).fillMaxHeight()
                    .selectable(selected, enabled = enabled(value), role = Role.RadioButton, onClick = { onSelect(value) })
                    .testTag("$tag-$value").padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxSize().clip(shape)
                        .background(if (selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent)
                        .padding(horizontal = 6.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
                        Text(label(value), style = MaterialTheme.typography.labelLarge,
                            color = if (!enabled(value)) MaterialTheme.colorScheme.onSurface.copy(alpha = .38f)
                                else if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
        }
    }
}

/** Icon and label share the same rectangular selection background. */
@Composable
internal fun AppNavigationItem(destination: Int, label: String, selected: Boolean,
    onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.padding(4.dp).clip(AppControlShape)
        .background(if (selected) AppPalette.Sage else MaterialTheme.colorScheme.surface)
        .selectable(selected, role = Role.Tab, onClick = onClick)
        .heightIn(min = 56.dp).padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        AppNavigationIcon(destination)
        Text(label, style = MaterialTheme.typography.labelMedium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}
