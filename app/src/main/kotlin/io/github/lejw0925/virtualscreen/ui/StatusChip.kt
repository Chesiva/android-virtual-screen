package io.github.lejw0925.virtualscreen.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp

internal enum class StatusTone { Positive, Neutral, Negative }

/** Lightweight read-only status pill without per-frame animations. */
@Composable
internal fun StatusChip(text: String, tone: StatusTone, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val colors = MaterialTheme.colorScheme
    val status = LocalStatusColors.current
    val container = when (tone) {
        StatusTone.Positive -> status.successContainer
        StatusTone.Neutral -> colors.surfaceContainerHighest
        StatusTone.Negative -> colors.errorContainer
    }
    val content = when (tone) {
        StatusTone.Positive -> status.onSuccessContainer
        StatusTone.Neutral -> colors.onSurfaceVariant
        StatusTone.Negative -> colors.onErrorContainer
    }
    val glyph = icon ?: when (tone) {
        StatusTone.Positive -> Icons.Default.Check
        StatusTone.Neutral -> Icons.Default.Info
        StatusTone.Negative -> Icons.Default.Error
    }
    Surface(
        modifier = modifier.clearAndSetSemantics { this.text = AnnotatedString(text) },
        shape = CircleShape,
        color = container,
        contentColor = content,
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(glyph, null, Modifier.size(15.dp))
            Text(text, style = MaterialTheme.typography.labelMedium)
        }
    }
}
