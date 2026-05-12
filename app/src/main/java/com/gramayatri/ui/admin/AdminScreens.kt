package com.gramayatri.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.gramayatri.data.model.Route
import com.gramayatri.data.model.Stop
import com.gramayatri.navigation.Screen
import com.gramayatri.ui.theme.PrimaryGreen
import com.gramayatri.ui.theme.SecondaryOrange
import com.gramayatri.viewmodel.AdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(navController: NavController, viewModel: AdminViewModel = hiltViewModel()) {
    val routes by viewModel.routes.collectAsStateWithLifecycle()

    var routeToDelete by remember { mutableStateOf<Route?>(null) }
    
    if (routeToDelete != null) {
        AlertDialog(
            onDismissRequest = { routeToDelete = null },
            title = { Text("Delete Route?") },
            text = { Text("This will permanently remove the route, all its stops, alerts, and live pings. This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        routeToDelete?.let { route ->
                            viewModel.deleteRoute(route.routeId) {
                                routeToDelete = null
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { routeToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Dashboard", fontWeight = FontWeight.Bold) },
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = { navController.navigate(Screen.AdminCreateRoute.route) },
                containerColor = PrimaryGreen,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Route")
            }
        },
        containerColor = Color(0xFFF5F7F5)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text("System Overview", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(title = "Total Routes", value = routes.size.toString(), icon = Icons.Default.DirectionsBus, color = PrimaryGreen, modifier = Modifier.weight(1f))
                    StatCard(title = "Reported Delays", value = "0", icon = Icons.Default.Warning, color = SecondaryOrange, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.seedKarnatakaRoutes() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray, contentColor = Color.Black),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Seed Karnataka Routes")
                }
                
                if (viewModel.successMessage.isNotBlank()) {
                    Text(viewModel.successMessage, color = PrimaryGreen, modifier = Modifier.padding(top = 8.dp), fontWeight = FontWeight.Bold)
                }
                if (viewModel.errorMessage.isNotBlank()) {
                    Text(viewModel.errorMessage, color = Color.Red, modifier = Modifier.padding(top = 8.dp))
                }
            }

            item {
                Text("Route Management", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(top = 16.dp))
            }
            
            if (routes.isEmpty()) {
                item {
                    Text("No routes created yet. Click the + button to add one.", color = Color.Gray)
                }
            } else {
                items(routes) { route ->
                    AdminRouteCard(
                        route = route,
                        onEdit = { navController.navigate(Screen.AdminStopManager.createRoute(route.routeId)) },
                        onDelete = { routeToDelete = route }
                    )
                }
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.height(100.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp).fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, fontSize = 13.sp, color = Color.Gray)
            }
            Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.Black)
        }
    }
}

@Composable
fun AdminRouteCard(route: Route, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(route.routeNumber, fontWeight = FontWeight.Bold, color = PrimaryGreen, fontSize = 16.sp)
                Text(route.routeName, color = Color.Black, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Stops: ${route.stopCount}", color = Color.Gray, fontSize = 12.sp)
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Manage", tint = PrimaryGreen)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color.Red)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRouteScreen(navController: NavController, viewModel: AdminViewModel = hiltViewModel()) {
    var name by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Route") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen, titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Route Name (e.g. Hubli - Dharwad BRTS)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = number,
                onValueChange = { number = it },
                label = { Text("Route Number (e.g. 100A)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            if (viewModel.errorMessage.isNotBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Text(
                        text = viewModel.errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Button(
                onClick = {
                    viewModel.createRoute(name, number) {
                        navController.popBackStack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
            ) {
                Text("Save Route")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StopManagerScreen(navController: NavController, routeId: String, viewModel: AdminViewModel = hiltViewModel()) {
    val stops by viewModel.getStops(routeId).collectAsStateWithLifecycle()

    var name by remember { mutableStateOf("") }
    var order by remember { mutableStateOf(stops.size.toString()) }
    var time by remember { mutableStateOf("") }

    // Update order automatically when stops list changes
    LaunchedEffect(stops.size) {
        order = stops.size.toString()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manage Stops") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen, titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize()
        ) {
            Text("Add New Stop", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("Stop Order starts at 0 (first stop = 0, next = 1, 2...)", color = Color.Gray, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Stop Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = order,
                    onValueChange = { order = it },
                    label = { Text("Order (0, 1, 2...)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    label = { Text("Travel Time (Mins)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (viewModel.errorMessage.isNotBlank()) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(viewModel.errorMessage, color = MaterialTheme.colorScheme.error,
                        fontSize = 14.sp, modifier = Modifier.padding(8.dp))
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (viewModel.successMessage.isNotBlank()) {
                Card(colors = CardDefaults.cardColors(containerColor = PrimaryGreen.copy(alpha = 0.1f))) {
                    Text(viewModel.successMessage, color = PrimaryGreen,
                        fontSize = 14.sp, modifier = Modifier.padding(8.dp))
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Button(
                onClick = {
                    viewModel.addStop(
                        routeId = routeId,
                        name = name,
                        order = order.toIntOrNull() ?: stops.size,
                        avgTime = time.toIntOrNull() ?: 0,
                        existingStops = stops
                    ) {
                        name = ""
                        time = ""
                        // order will be updated by LaunchedEffect
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
            ) {
                Text("Add Stop")
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("Existing Stops", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(8.dp))

            if (stops.isEmpty()) {
                Text("No stops added yet.", color = Color.Gray)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(stops) { stop ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${stop.stopOrder}. ${stop.stopName}", fontWeight = FontWeight.Bold)
                                    Text("Travel Time: ${stop.avgTravelTimeMins} mins", color = Color.Gray, fontSize = 12.sp)
                                }
                                IconButton(onClick = { viewModel.deleteStop(routeId, stop.stopId) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Stop", tint = Color.Gray)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

