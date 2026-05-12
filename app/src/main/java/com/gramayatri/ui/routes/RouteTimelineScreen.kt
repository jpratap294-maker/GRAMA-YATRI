package com.gramayatri.ui.routes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.gramayatri.navigation.Screen
import com.gramayatri.ui.theme.PrimaryGreen
import com.gramayatri.ui.theme.SecondaryOrange
import com.gramayatri.viewmodel.ETAState
import com.gramayatri.viewmodel.ETAViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteTimelineScreen(
    navController: NavController,
    routeId: String,
    viewModel: ETAViewModel = hiltViewModel()
) {
    LaunchedEffect(routeId) {
        viewModel.observeRoute(routeId)
    }

    val stops by viewModel.stops.collectAsStateWithLifecycle()
    val etaMap by viewModel.etaMap.collectAsStateWithLifecycle()
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    val recentActivity by viewModel.recentActivity.collectAsStateWithLifecycle()
    
    var showStartTimeDialog by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Route Timeline", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showStartTimeDialog = true }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Start Trip", tint = Color.White)
                    }
                    IconButton(onClick = { navController.navigate(Screen.ReportAlert.createRoute(routeId)) }) {
                        Icon(Icons.Default.Warning, contentDescription = "Report Alert", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryGreen,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { navController.navigate(Screen.PingBus.createRoute(routeId)) },
                containerColor = PrimaryGreen,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.LocationOn, contentDescription = "Ping Bus")
            }
        },
        containerColor = Color.White
    ) { padding ->
        if (stops == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = PrimaryGreen)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Loading route...", color = Color.Gray)
                }
            }
        } else if (stops!!.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No stops found for this route.", color = Color.Black, fontWeight = FontWeight.SemiBold)
                    Text("Please add stops in the Admin Panel.", color = Color.Gray, fontSize = 14.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 24.dp)
            ) {
                if (alerts.isNotEmpty()) {
                    item {
                        Text(
                            "Active Alerts",
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                            color = SecondaryOrange
                        )
                    }
                    items(alerts) { alert ->
                        AlertItem(alert)
                    }
                    item { HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp)) }
                }

                item {
                    Text(
                        "Bus Timeline",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 16.dp, bottom = 16.dp)
                    )
                }

                itemsIndexed(stops!!) { index, stop ->
                    val state = etaMap[stop.stopId] ?: ETAState.NoData
                    val nextStopId = stops?.getOrNull(index + 1)?.stopId
                    val isNextApproaching = nextStopId != null && etaMap[nextStopId] is ETAState.Approaching
                    TimelineItem(
                        stop = stop,
                        state = state,
                        isLast = index == (stops?.size ?: 0) - 1,
                        isNextApproaching = isNextApproaching
                    )
                }

                if (recentActivity.isNotEmpty()) {
                    item {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 24.dp))
                        Text(
                            "Recent Community Reports",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }
                    items(recentActivity) { activity ->
                        ActivityFeedItem(activity)
                    }
                    item {
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }

    if (showStartTimeDialog) {
        AlertDialog(
            onDismissRequest = { showStartTimeDialog = false },
            title = { Text("Start New Trip") },
            text = { Text("Are you starting the bus journey now? This will align the timeline to the current time.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.startTrip()
                        showStartTimeDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("Start Trip")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartTimeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
