package com.gramayatri.ui.ping

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.gramayatri.data.model.PingType
import com.gramayatri.ui.theme.PrimaryGreen
import com.gramayatri.ui.theme.SecondaryOrange
import com.gramayatri.viewmodel.PingResult
import com.gramayatri.viewmodel.PingViewModel
import com.gramayatri.viewmodel.ETAViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PingBusScreen(
    navController: NavController,
    routeId: String,
    pingViewModel: PingViewModel = hiltViewModel(),
    etaViewModel: ETAViewModel = hiltViewModel()
) {
    val context = LocalContext.current

    LaunchedEffect(routeId) {
        etaViewModel.observeRoute(routeId)
    }

    val stops by etaViewModel.stops.collectAsStateWithLifecycle()
    val pingResult = pingViewModel.pingResult

    // Navigate back automatically on success
    LaunchedEffect(pingResult) {
        if (pingResult is PingResult.Success) {
            Toast.makeText(context, "✅ Ping sent! Thank you.", Toast.LENGTH_SHORT).show()
            pingViewModel.resetResult()
            navController.popBackStack()
        } else if (pingResult is PingResult.Error) {
            Toast.makeText(context, "❌ ${pingResult.message}", Toast.LENGTH_SHORT).show()
            pingViewModel.resetResult()
        }
    }

    var selectedStopId by remember { mutableStateOf<String?>(null) }
    val isSubmitting = pingResult is PingResult.Loading

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Update Bus Status", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryGreen,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        containerColor = Color(0xFFF5F7F5)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text(
                "Select current stop:",
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Stop selection list
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (stops == null) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = PrimaryGreen)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Loading stops...", color = Color.Gray)
                    }
                } else if (stops!!.isEmpty()) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.DirectionsBus, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No stops found for this route.", color = Color.Black, fontWeight = FontWeight.SemiBold)
                        Text("Please add stops in the Admin Panel.", color = Color.Gray, fontSize = 14.sp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(stops!!) { stop ->
                            StopSelectionCard(
                                stopName = stop.stopName,
                                stopOrder = stop.stopOrder,
                                isSelected = selectedStopId == stop.stopId,
                                onClick = { selectedStopId = stop.stopId }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Hint text
            if (selectedStopId == null) {
                Text(
                    "👆 Tap a stop above to select it",
                    color = Color.Gray,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 8.dp)
                )
            } else {
                Text(
                    "What's happening at this stop?",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        selectedStopId?.let { stopId ->
                            pingViewModel.submitPing(routeId, stopId, PingType.ON_BUS)
                        } ?: Toast.makeText(context, "Please select a stop first", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !isSubmitting && selectedStopId != null
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.DirectionsBus, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("I'm on Bus", fontSize = 14.sp)
                    }
                }

                Button(
                    onClick = {
                        selectedStopId?.let { stopId ->
                            pingViewModel.submitPing(routeId, stopId, PingType.JUST_PASSED)
                        } ?: Toast.makeText(context, "Please select a stop first", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SecondaryOrange),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !isSubmitting && selectedStopId != null
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.LocationOn, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Just Passed", fontSize = 14.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun StopSelectionCard(
    stopName: String,
    stopOrder: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) PrimaryGreen.copy(alpha = 0.15f) else Color.White
        ),
        border = if (isSelected)
            androidx.compose.foundation.BorderStroke(1.5.dp, PrimaryGreen)
        else null,
        onClick = onClick,
        elevation = CardDefaults.cardElevation(if (isSelected) 0.dp else 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = PrimaryGreen)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "${stopOrder}. $stopName",
                    fontSize = 16.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) PrimaryGreen else Color.Black
                )
                Text(
                    text = "Stop ${stopOrder + 1}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }
    }
}
