package org.lineageos.pctexteditor.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The family look shared with Files: content on large rounded surfaces over the surface container
 * background, tonal icons and quiet hover highlights.
 */

val PanelShape = RoundedCornerShape(24.dp)
val RowShape = RoundedCornerShape(14.dp)
val PillShape = RoundedCornerShape(percent = 50)

/** An icon on a tonal shape: a dialog header (rounded square) or a row icon (circle). */
@Composable
fun IconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    shape: Shape = CircleShape,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    Box(modifier.size(size).clip(shape).background(container), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(size * 0.5f))
    }
}

/** The icon at the top of a dialog: a tonal rounded square. */
@Composable
fun DialogIcon(
    icon: ImageVector,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    content: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    IconBadge(icon, size = 56.dp, shape = RoundedCornerShape(18.dp), container = container, content = content)
}

/** The background of a row: transparent, a quiet tone under the pointer, a stronger one when selected. */
@Composable
fun hoverColor(isHovered: Boolean, isSelected: Boolean = false, rest: Color = Color.Transparent): Color {
    val colors = MaterialTheme.colorScheme
    val target = listOf(isSelected to colors.secondaryContainer, isHovered to colors.surfaceContainerHigh)
        .firstOrNull { it.first }?.second ?: rest
    return animateColorAsState(target, label = "hover").value
}

/** Nothing to show: a large icon in a tinted circle, a title, a line of help and an optional action. */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    iconSize: Dp = 96.dp,
    action: (@Composable () -> Unit)? = null,
) {
    Column(modifier.padding(horizontal = 24.dp, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        IconBadge(icon, size = iconSize)
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        body?.let {
            Spacer(Modifier.height(6.dp))
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 420.dp),
            )
        }
        action?.let {
            Spacer(Modifier.height(20.dp))
            it()
        }
    }
}
