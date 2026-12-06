package io.github.lejw0925.virtualscreen.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lejw0925.virtualscreen.VirtualScreenApplication
import io.github.lejw0925.virtualscreen.core.ActivityLog
import io.github.lejw0925.virtualscreen.core.ActivityLogEntry
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.IdentityHashMap

internal enum class LogSeverity { ALL, ERROR, WARNING }

internal fun logSeverity(entry: ActivityLogEntry): LogSeverity {
    val status = entry.status.lowercase()
    return when {
        listOf("error", "fail", "denied", "rejected", "unauthorized").any { it in status } -> LogSeverity.ERROR
        listOf("warning", "reconnect", "pending", "retry").any { it in status } -> LogSeverity.WARNING
        else -> LogSeverity.ALL
    }
}

/** Dynamic palettes fall back to the neutral foreground when needed for small text. */
internal fun readableLogColor(preferred: Color, background: Color, fallback: Color): Color {
    val a = preferred.luminance()
    val b = background.luminance()
    return if ((maxOf(a, b) + .05f) / (minOf(a, b) + .05f) >= 4.5f) preferred else fallback
}

private class LogItemKeys {
    private var next = 0L
    private val keys = IdentityHashMap<ActivityLogEntry, Long>()
    fun items(entries: List<ActivityLogEntry>): List<Pair<Long, ActivityLogEntry>> {
        val present = IdentityHashMap<ActivityLogEntry, Boolean>()
        entries.forEach { present[it] = true }
        keys.keys.retainAll(present.keys)
        return entries.map { entry -> keys.getOrPut(entry) { next++ } to entry }
    }
}

@Composable
internal fun ActivityLogs(app: VirtualScreenApplication) {
    Section("Activity log") {
        LogPanel(app.activityLog, modifier = Modifier.fillMaxWidth().height(600.dp), detailed = true)
    }
}

@Composable
internal fun HomeActivityLogs(log: ActivityLog, onOpenLogs: () -> Unit, modifier: Modifier = Modifier) {
    LogPanel(log, modifier, onOpenLogs = onOpenLogs)
}

@Composable
private fun LogPanel(
    log: ActivityLog,
    modifier: Modifier = Modifier,
    detailed: Boolean = false,
    onOpenLogs: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val app = context.applicationContext as VirtualScreenApplication
    val entries by log.entries.collectAsStateWithLifecycle()
    val writeError by log.writeError.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var paused by remember { mutableStateOf(false) }
    var frozen by remember { mutableStateOf(emptyList<ActivityLogEntry>()) }
    var severity by remember { mutableStateOf(LogSeverity.ALL) }
    var category by remember { mutableIntStateOf(0) }
    var confirmClear by remember { mutableStateOf(false) }
    val source = if (paused) frozen else entries
    val categories = listOf(null, "runtime", "mcp", "tunnel")
    val visible = remember(source, severity, category) {
        source.filter {
            (severity == LogSeverity.ALL || logSeverity(it) == severity) &&
                (categories[category] == null || it.category == categories[category])
        }
    }
    val keys = remember(log) { LogItemKeys() }
    val logItems = remember(visible) { keys.items(visible).asReversed() }
    val listState = rememberLazyListState()
    LaunchedEffect(severity, category) { listState.scrollToItem(0) }
    val time = remember(detailed) {
        DateTimeFormatter.ofPattern(if (detailed) "MM-dd HH:mm:ss" else "HH:mm:ss").withZone(ZoneId.systemDefault())
    }
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    val entrySurface = MaterialTheme.colorScheme.surfaceContainerHigh

    Surface(modifier, shape = MaterialTheme.shapes.large, color = surface) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onOpenLogs != null) {
                    TextButton(onClick = onOpenLogs, modifier = Modifier.weight(1f)) {
                        Text("Activity log", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.weight(1f))
                    }
                } else {
                    Text("Activity log", Modifier.weight(1f).padding(horizontal = 4.dp), style = MaterialTheme.typography.titleSmall)
                }
                IconButton(onClick = { if (!paused) frozen = entries; paused = !paused }, modifier = Modifier.size(44.dp)) {
                    Icon(
                        if (paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        if (paused) "Resume logs" else "Pause logs",
                    )
                }
                IconButton(onClick = { confirmClear = true }, enabled = entries.isNotEmpty(), modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Default.DeleteOutline, "Clear logs")
                }
                IconButton(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, app.diagnosticReport(visible))
                        context.startActivity(Intent.createChooser(send, "Share logs"))
                    },
                    enabled = visible.isNotEmpty(),
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(Icons.Default.Share, "Share logs")
                }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LogSeverity.entries.forEach { value ->
                    FilterChip(
                        selected = severity == value,
                        onClick = { severity = value },
                        label = {
                            Text(
                                when (value) {
                                    LogSeverity.ALL -> "All"
                                    LogSeverity.ERROR -> "Errors"
                                    LogSeverity.WARNING -> "Warnings"
                                }
                            )
                        },
                        leadingIcon = when (value) {
                            LogSeverity.ERROR -> { { Icon(Icons.Default.ErrorOutline, null, Modifier.size(FilterChipDefaults.IconSize)) } }
                            LogSeverity.WARNING -> { { Icon(Icons.Default.WarningAmber, null, Modifier.size(FilterChipDefaults.IconSize)) } }
                            LogSeverity.ALL -> null
                        },
                    )
                }
            }
            if (detailed) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("All sources", "App", "MCP", "Tunnels").forEachIndexed { index, label ->
                        FilterChip(selected = category == index, onClick = { category = index }, label = { Text(label) })
                    }
                }
            }
            if (paused) {
                Text(
                    "Display paused; new entries are still recorded.",
                    Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (writeError) {
                Text(
                    "Log storage is unavailable; session entries remain visible.",
                    Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (logItems.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f).padding(16.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.DeleteOutline, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("No logs", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxWidth().weight(1f).clipToBounds(),
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(logItems, key = { it.first }, contentType = { "log" }) { (_, entry) ->
                        LogEntryCard(entry, time, entrySurface)
                    }
                }
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear logs?") },
            text = { Text("Delete the activity history saved on this device.") },
            confirmButton = {
                TextButton(onClick = { scope.launch { log.clear(); frozen = emptyList() }; confirmClear = false }) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun LogEntryCard(entry: ActivityLogEntry, time: DateTimeFormatter, surface: Color) {
    val colors = MaterialTheme.colorScheme
    val statusColors = LocalStatusColors.current
    val level = logSeverity(entry)
    val accent = when (level) {
        LogSeverity.ERROR -> colors.error
        LogSeverity.WARNING -> statusColors.warning
        LogSeverity.ALL -> colors.primary
    }
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = surface) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    entry.operation,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    time.format(Instant.ofEpochMilli(entry.time)),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = colors.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(7.dp).background(accent, CircleShape))
                val meta = buildString {
                    append(entry.category.uppercase())
                    append(" · ")
                    append(entry.status)
                    entry.client?.let { append(" · ").append(it) }
                }
                Text(
                    meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (level == LogSeverity.ERROR) colors.error else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val details = listOfNotNull(
                entry.peerIp?.let { "IP: $it" },
                entry.forwardedIp?.let { "Proxy IP: $it" },
                entry.detail,
            ).joinToString(" · ")
            if (details.isNotEmpty()) {
                Text(
                    details,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
