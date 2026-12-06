package io.github.lejw0925.virtualscreen.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.lejw0925.virtualscreen.backend.BackendKind
import io.github.lejw0925.virtualscreen.core.ActivityLog
import io.github.lejw0925.virtualscreen.mcp.McpServerState

@Composable
internal fun McpHome(
    server: McpServerState,
    changing: Boolean,
    wanted: Boolean,
    address: String,
    backend: BackendKind,
    backendReady: Boolean,
    accessibilityConnected: Boolean,
    activityLog: ActivityLog,
    onToggle: (Boolean) -> Unit,
    onConnect: () -> Unit,
    onSettings: () -> Unit,
    onBackend: () -> Unit,
    onAccessibility: (Boolean) -> Unit,
    onLogs: () -> Unit,
    onCopy: () -> Unit,
    onCopyAddress: () -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val status = when {
        changing && wanted -> "Starting"
        changing -> "Stopping"
        server.running -> "Running"
        else -> "Off"
    }
    Box(modifier.fillMaxSize().navigationBarsPadding()) {
        val availableWidth = currentContentWidth().cap(640.dp)
        Column(
            Modifier.widthIn(max = availableWidth).fillMaxSize().align(Alignment.TopCenter),
        ) {
            McpTopBar(
                backend = backend,
                backendReady = backendReady,
                accessibilityConnected = accessibilityConnected,
                onBackend = onBackend,
                onAccessibility = onAccessibility,
                onSettings = onSettings,
            )
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Server") },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Activity log") },
                )
            }
            if (selectedTab == 0) {
                Column(
                    Modifier.fillMaxWidth().weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    error?.let {
                        Surface(
                            Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ) {
                            Text(it, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    McpServiceCard(
                        running = server.running,
                        changing = changing,
                        status = status,
                        address = address,
                        onToggle = onToggle,
                        onCopyAddress = onCopyAddress,
                    )
                    McpConnectionsCard(
                        server = server,
                        onConnect = onConnect,
                        onCopy = onCopy,
                    )
                }
            } else {
                Box(
                    Modifier.fillMaxWidth().weight(1f)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    HomeActivityLogs(activityLog, onLogs, Modifier.fillMaxSize())
                }
            }
        }
    }
}

/** Backend status on the left, device-level actions on the right. */
@Composable
private fun McpTopBar(
    backend: BackendKind,
    backendReady: Boolean,
    accessibilityConnected: Boolean,
    onBackend: () -> Unit,
    onAccessibility: (Boolean) -> Unit,
    onSettings: () -> Unit,
) {
    val backendStatus = if (backendReady) "Active" else "Inactive"
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AssistChip(
            onClick = onBackend,
            modifier = Modifier.semantics { stateDescription = backendStatus },
            label = {
                Text(
                    backend.wireName.replaceFirstChar(Char::uppercase),
                    style = MaterialTheme.typography.labelLarge,
                )
            },
            leadingIcon = {
                Icon(
                    if (backendReady) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                    null,
                    Modifier.size(AssistChipDefaults.IconSize),
                )
            },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = if (backendReady) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                labelColor = if (backendReady) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                leadingIconContentColor = if (backendReady) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
            ),
            border = null,
        )
        Spacer(Modifier.weight(1f))
        FilledTonalIconToggleButton(
            checked = accessibilityConnected,
            onCheckedChange = onAccessibility,
            modifier = Modifier.size(48.dp),
            colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
        ) {
            Icon(Icons.Default.AccessibilityNew, "Accessibility permission")
        }
        FilledTonalIconButton(
            onClick = onSettings,
            modifier = Modifier.size(48.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        ) {
            Icon(Icons.Default.Settings, "Settings")
        }
    }
}

@Composable
private fun McpServiceCard(
    running: Boolean,
    changing: Boolean,
    status: String,
    address: String,
    onToggle: (Boolean) -> Unit,
    onCopyAddress: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("MCP server", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                StatusChip(status, if (running) StatusTone.Positive else StatusTone.Neutral)
            }
            OutlinedTextField(
                value = address,
                onValueChange = {},
                readOnly = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("MCP endpoint") },
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                maxLines = 2,
                trailingIcon = {
                    IconButton(onClick = onCopyAddress, enabled = running, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.ContentCopy, "Copy address")
                    }
                },
            )
            Button(
                onClick = { onToggle(!running) },
                enabled = !changing,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).semantics {
                    contentDescription = if (running) "Turn off MCP" else "Turn on MCP"
                    stateDescription = status
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (running) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primary,
                    contentColor = if (running) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Icon(Icons.Default.PowerSettingsNew, null, Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (running) "Turn off service" else "Turn on service")
            }
        }
    }
}

@Composable
private fun McpConnectionsCard(
    server: McpServerState,
    onConnect: () -> Unit,
    onCopy: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Connections", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onConnect, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Link, "Connection settings")
                }
            }
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                McpStat(server.sessionCount, "Clients", Modifier.weight(1f))
                VerticalDivider(Modifier.height(44.dp), color = MaterialTheme.colorScheme.outlineVariant)
                McpStat(server.clients.count { it.initialized }, "Initialized", Modifier.weight(1f))
            }
            if (server.clients.isNotEmpty()) {
                Text(
                    "Recent clients",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                server.clients.take(2).forEach { client ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            Modifier.size(8.dp).background(
                                if (client.initialized) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline,
                                CircleShape,
                            )
                        )
                        Text(
                            client.name,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onCopy,
                    enabled = server.running,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Default.ContentCopy, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy config", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onConnect,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("Connection", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun McpStat(value: Int, label: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value.coerceAtLeast(0).toString(), style = MaterialTheme.typography.headlineMedium)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
