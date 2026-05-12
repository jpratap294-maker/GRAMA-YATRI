package com.gramayatri.ui.routes

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gramayatri.data.model.Alert
import com.gramayatri.data.model.Stop
import com.gramayatri.ui.theme.PrimaryGreen
import com.gramayatri.ui.theme.SecondaryOrange
import com.gramayatri.viewmodel.ETAState

@Composable
fun AlertItem(alert: Alert) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        color = Color(0xFFFFF3E0),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, SecondaryOrange)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = SecondaryOrange, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = alert.descriptiveMessage, fontWeight = FontWeight.Bold, color = Color.Black, fontSize = 15.sp)
            }
            
            Text(
                text = "Reported by ${alert.reporterAlias} • ${getRelativeTime(alert.serverTimestamp)}",
                fontSize = 11.sp,
                color = Color.Gray,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
fun TimelineItem(stop: Stop, state: ETAState, isLast: Boolean, isNextApproaching: Boolean = false) {
    val isArriving = state is ETAState.AtStop
    val isPassed = state is ETAState.Passed

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(40.dp)
        ) {
            if (isArriving) {
                PulsingBusDot(color = SecondaryOrange)
            } else {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (isPassed) Color.Gray else PrimaryGreen)
                )
            }
            if (!isLast) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(if (isPassed && !isNextApproaching) Color.LightGray else PrimaryGreen.copy(alpha = 0.3f))
                    )
                    if (isNextApproaching) {
                        PulsingBusDot(color = PrimaryGreen)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 32.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${stop.stopOrder}. ${stop.stopName}",
                    fontWeight = if (isArriving) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = if (isArriving) SecondaryOrange else if (isPassed) Color.Gray else Color.Black,
                    modifier = Modifier.weight(1f)
                )
                if (stop.avgTravelTimeMins > 0) {
                    Text(
                        text = "${stop.avgTravelTimeMins}m",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))

            when (state) {
                is ETAState.Passed -> {
                    Text(text = "Bus has passed", color = Color.Gray, fontSize = 14.sp)
                }
                is ETAState.AtStop -> {
                    Text(text = "Bus is here", color = SecondaryOrange, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Surface(
                        modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
                        color = SecondaryOrange.copy(alpha = 0.1f),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DirectionsBus, contentDescription = "Bus", tint = SecondaryOrange)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(text = "Reported at ${state.reportedStopName}", color = SecondaryOrange, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "Updated ${getTimeAgo(state.lastUpdated)}", color = SecondaryOrange.copy(alpha = 0.8f), fontSize = 12.sp)
                                    state.expectedTime?.let {
                                        Text(text = " • Expected ${formatTime(it)}", color = SecondaryOrange.copy(alpha = 0.8f), fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                is ETAState.Approaching -> {
                    Text(text = "Bus approaching", color = PrimaryGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Surface(
                        modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
                        color = PrimaryGreen.copy(alpha = 0.1f),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DirectionsBus, contentDescription = "Bus", tint = PrimaryGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(text = "Arrives in ${state.minutes} mins", color = PrimaryGreen, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "Just passed ${state.reportedStopName} ${getTimeAgo(state.lastUpdated)}", color = PrimaryGreen.copy(alpha = 0.8f), fontSize = 12.sp)
                                    state.expectedTime?.let {
                                        Text(text = " • Expected ${formatTime(it)}", color = PrimaryGreen.copy(alpha = 0.8f), fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                is ETAState.Upcoming -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "Arrives in ${state.minutes} mins", color = PrimaryGreen, fontSize = 14.sp)
                        state.expectedTime?.let {
                            Text(text = " • Expected ${formatTime(it)}", color = Color.Gray, fontSize = 14.sp)
                        }
                    }
                }
                is ETAState.NoData -> {
                    Text(text = "No active data", color = Color.Gray, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
fun PulsingBusDot(color: androidx.compose.ui.graphics.Color = SecondaryOrange) {
    val infiniteTransition = rememberInfiniteTransition(label = "bus_pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Restart
        ),
        label = "scale"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Restart
        ),
        label = "alpha"
    )

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(32.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = size.minDimension / 2 * scale,
                center = Offset(size.width / 2, size.height / 2)
            )
        }
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.DirectionsBus,
                contentDescription = "Bus",
                tint = Color.White,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

fun getTimeAgo(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val minutes = diff / (60 * 1000)
    return when {
        minutes <= 0 -> "just now"
        minutes == 1L -> "1 min ago"
        minutes < 60 -> "$minutes mins ago"
        else -> "${minutes / 60} hrs ago"
    }
}

fun getRelativeTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val mins = diff / (60 * 1000)
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "$mins mins ago"
        else -> "${mins / 60} hours ago"
    }
}

@Composable
fun ActivityFeedItem(activity: com.gramayatri.data.model.ActivityItem) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .size(10.dp)
                .background(
                    if (activity.type == com.gramayatri.data.model.ActivityType.ALERT) SecondaryOrange else PrimaryGreen,
                    CircleShape
                )
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = activity.message,
                fontSize = 14.sp,
                color = Color.Black,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = getRelativeTime(activity.timestamp),
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}

private fun formatTime(timestamp: Long): String {
    val sdf = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(timestamp))
}