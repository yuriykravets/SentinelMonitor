package com.partitionsoft.sentinelmonitor.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.partitionsoft.sentinelmonitor.domain.model.DeviceStatus
import com.partitionsoft.sentinelmonitor.domain.model.DeviceType
import com.partitionsoft.sentinelmonitor.domain.model.SecurityDevice
import com.partitionsoft.sentinelmonitor.domain.model.SecurityEvent
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MonitoringScreen(
    viewModel: MonitoringViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A)),
    ) {
        val compact = maxWidth < 600.dp

        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            HeaderSection(
                compact = compact,
                activeAlarmCount = uiState.activeAlarmCount,
                isMonitoring = uiState.isMonitoring,
                onTriggerAlarm = { viewModel.triggerTestAlarm(1) },
                onTriggerNormal = { viewModel.triggerTestNormal(1) },
            )

            Spacer(modifier = Modifier.height(16.dp))

            SectionTitle("SECURITY ZONES & SENSORS")
            Spacer(modifier = Modifier.height(8.dp))

            DevicesSection(devices = uiState.devices, compact = compact)

            Spacer(modifier = Modifier.height(20.dp))

            SectionTitle("LIVE EVENT LOG (SQLITE SSOT)")
            Spacer(modifier = Modifier.height(8.dp))

            EventsSection(events = uiState.recentEvents, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
        color = Color(0xFF94A3B8), letterSpacing = 1.sp)
}

@Composable
private fun HeaderSection(
    compact: Boolean,
    activeAlarmCount: Int,
    isMonitoring: Boolean,
    onTriggerAlarm: () -> Unit,
    onTriggerNormal: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(12.dp),
    ) {
        if (compact) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HeaderTitle(isMonitoring)
                HeaderActions(activeAlarmCount, onTriggerAlarm, onTriggerNormal, compact = true)
            }
        } else Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeaderTitle(isMonitoring)

            HeaderActions(activeAlarmCount, onTriggerAlarm, onTriggerNormal, compact = false)
        }
    }
}

@Composable
private fun HeaderTitle(isMonitoring: Boolean) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(if (isMonitoring) Color(0xFF22C55E) else Color(0xFFEF4444)))
            Spacer(Modifier.width(8.dp))
            Text("SENTINEL MONITOR", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = Color.White)
        }
        Spacer(Modifier.height(4.dp))
        Text("TIRAS Protocol Simulator • UDP Port 9876", style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
    }
}

@Composable
private fun HeaderActions(
    activeAlarmCount: Int,
    onTriggerAlarm: () -> Unit,
    onTriggerNormal: () -> Unit,
    compact: Boolean,
) {
    if (compact) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onTriggerAlarm, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)), shape = RoundedCornerShape(8.dp)) {
                Text("🔥 Test Fire Alarm", fontWeight = FontWeight.Bold)
            }
            Button(onClick = onTriggerNormal, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155), contentColor = Color.White), shape = RoundedCornerShape(8.dp)) {
                Text("✓ Clear Alarm", fontWeight = FontWeight.Bold)
            }
            AlarmBadge(activeAlarmCount)
        }
    } else Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
                    onClick = onTriggerAlarm,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(text = "🔥 Test Fire Alarm", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

        Button(
                    onClick = onTriggerNormal,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF334155), contentColor = Color.White,
                        disabledContainerColor = Color(0xFF334155).copy(alpha = 0.5f),
                        disabledContentColor = Color.White.copy(alpha = 0.7f)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(text = "✓ Clear Alarm", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

        AlarmBadge(activeAlarmCount)
    }
}

@Composable
private fun AlarmBadge(activeAlarmCount: Int) {
    val hasAlarms = activeAlarmCount > 0
    Surface(
        color = if (hasAlarms) Color(0xFFEF4444) else Color(0xFF15803D),
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = if (hasAlarms) "⚠️ $activeAlarmCount ALARM${if (activeAlarmCount > 1) "S" else ""}" else "✓ ALL ZONES NORMAL",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun DevicesSection(devices: List<SecurityDevice>, compact: Boolean) {
    if (compact) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        devices.forEach { device -> DeviceCard(device, Modifier.fillMaxWidth()) }
    } else Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        devices.forEach { device ->
            DeviceCard(
                device = device,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DeviceCard(
    device: SecurityDevice,
    modifier: Modifier = Modifier,
) {
    val isAlarm = device.status == DeviceStatus.ALARM
    val cardBg = if (isAlarm) Color(0xFF450A0A) else Color(0xFF1E293B)
    val borderColor = if (isAlarm) Color(0xFFEF4444) else Color(0xFF334155)

    Card(
        modifier = modifier.border(
            width = 1.dp,
            color = borderColor,
            shape = RoundedCornerShape(10.dp)
        ),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        shape = RoundedCornerShape(10.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ZONE #${device.id}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF94A3B8),
                )

                val statusColor = if (isAlarm) Color(0xFFEF4444) else Color(0xFF22C55E)
                val statusTitle = if (isAlarm) "ALARM" else "NORMAL"

                Text(
                    text = statusTitle,
                    color = statusColor,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            val typeName = when (device.type) {
                DeviceType.SMOKE -> "🔥 Smoke Detector"
                DeviceType.MOTION -> "🚶 Motion Sensor"
                DeviceType.GLASS_BREAK -> "⚡ Glass Break"
            }

            Text(
                text = typeName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )

            Spacer(modifier = Modifier.height(4.dp))

            val lastSeen = if (device.lastSeenTimestamp == 0L) {
                "Waiting for packet..."
            } else {
                "Active"
            }

            Text(
                text = lastSeen,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B),
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun EventsSection(
    events: List<SecurityEvent>,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(events.firstOrNull()?.id) {
        if (events.isNotEmpty() && listState.firstVisibleItemIndex <= 1) {
            listState.animateScrollToItem(0)
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(12.dp),
    ) {
        if (events.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No events logged yet. Waiting for UDP datagrams on port 9876...",
                    color = Color(0xFF64748B),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(events, key = { it.id }) { event ->
                    EventRow(event = event)
                }
            }
        }
    }
}

@Composable
private fun EventRow(event: SecurityEvent) {
    val isAlarm = event.status == DeviceStatus.ALARM
    val statusColor = if (isAlarm) Color(0xFFEF4444) else Color(0xFF22C55E)
    val rowBg = if (isAlarm) Color(0xFF291518) else Color(0xFF0F172A)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(rowBg)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(statusColor),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Zone #${event.deviceId} • ${event.deviceType.name} -> ${event.status.name}",
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    fontSize = 13.sp,
                )
                Text(
                    text = "ID: ${event.id} | Timestamp: ${event.timestamp} ms",
                    color = Color(0xFF64748B),
                    fontSize = 11.sp,
                )
            }
        }

        // Display Raw Hex Byte representation
        Surface(
            color = Color(0xFF1E293B),
            shape = RoundedCornerShape(4.dp),
        ) {
            Text(
                text = event.rawHex,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF38BDF8),
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            )
        }
    }
}
