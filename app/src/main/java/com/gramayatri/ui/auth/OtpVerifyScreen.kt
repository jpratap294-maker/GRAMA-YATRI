package com.gramayatri.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import com.gramayatri.navigation.Screen
import com.gramayatri.ui.theme.PrimaryGreen
import com.gramayatri.ui.theme.SuccessLightGreen
import com.gramayatri.viewmodel.AuthViewModel

@Composable
fun OtpVerifyScreen(
    navController: NavController,
    phoneNumber: String,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val otpState by viewModel.otpState.collectAsStateWithLifecycle()
    val emailOtpState by viewModel.emailOtpState.collectAsStateWithLifecycle()
    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    var phoneOtp by remember { mutableStateOf("") }
    var emailOtp by remember { mutableStateOf("") }

    LaunchedEffect(otpState, emailOtpState, sessionState) {
        if (otpState is AuthViewModel.OtpState.Verified || emailOtpState is AuthViewModel.OtpState.Verified) {
            val lastRouteId = viewModel.getLastRouteId()
            
            when (sessionState.authState) {
                AuthViewModel.AuthState.NEEDS_ALIAS -> {
                    navController.navigate(Screen.SetAlias.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                        launchSingleTop = true
                    }
                }
                AuthViewModel.AuthState.LOGGED_IN -> {
                    val dest = if (sessionState.isAdmin) Screen.AdminDashboard.route else Screen.Home.route
                    navController.navigate(dest) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                        launchSingleTop = true
                    }
                    if (!sessionState.isAdmin && !lastRouteId.isNullOrBlank()) {
                        navController.navigate(Screen.RouteTimeline.createRoute(lastRouteId)) {
                            launchSingleTop = true
                        }
                        viewModel.clearLastRouteId()
                    }
                }
                else -> { /* Wait for profile creation */ }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(64.dp))

        Text("🔢", fontSize = 48.sp)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Verify OTP",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = PrimaryGreen
        )
        Spacer(modifier = Modifier.height(32.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SuccessLightGreen),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "OTP sent to $phoneNumber",
                fontSize = 14.sp,
                color = PrimaryGreen,
                modifier = Modifier.padding(16.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- PHONE OTP SECTION ---
        OutlinedTextField(
            value = phoneOtp,
            onValueChange = { if (it.length <= 6) phoneOtp = it },
            label = { Text("SMS OTP (Sent to $phoneNumber)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryGreen,
                focusedLabelColor = PrimaryGreen,
                focusedTextColor = Color.Black,
                unfocusedTextColor = Color.Black,
                cursorColor = PrimaryGreen
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { viewModel.verifyOtp(phoneOtp) },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
            shape = RoundedCornerShape(8.dp),
            enabled = phoneOtp.length == 6 && otpState !is AuthViewModel.OtpState.Loading
        ) {
            if (otpState is AuthViewModel.OtpState.Loading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
            else Text("Verify Phone OTP")
        }

        Spacer(modifier = Modifier.height(32.dp))
        Text("OR", fontWeight = FontWeight.Bold, color = Color.Gray)
        Spacer(modifier = Modifier.height(32.dp))

        // --- EMAIL OTP SECTION ---
        OutlinedTextField(
            value = emailOtp,
            onValueChange = { if (it.length <= 6) emailOtp = it },
            label = { Text("Email OTP (Check your mail)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryGreen,
                focusedLabelColor = PrimaryGreen,
                focusedTextColor = Color.Black,
                unfocusedTextColor = Color.Black,
                cursorColor = PrimaryGreen
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { viewModel.verifyEmailOtp(emailOtp) },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
            shape = RoundedCornerShape(8.dp),
            enabled = emailOtp.length == 6 && emailOtpState !is AuthViewModel.OtpState.Loading
        ) {
            if (emailOtpState is AuthViewModel.OtpState.Loading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
            else Text("Verify Email OTP")
        }

        if (otpState is AuthViewModel.OtpState.Error || emailOtpState is AuthViewModel.OtpState.Error) {
            Spacer(modifier = Modifier.height(12.dp))
            val msg = if (otpState is AuthViewModel.OtpState.Error) (otpState as AuthViewModel.OtpState.Error).message 
                      else (emailOtpState as AuthViewModel.OtpState.Error).message
            Text(
                text = msg,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        
        val isAnyLoading = otpState is AuthViewModel.OtpState.Loading || emailOtpState is AuthViewModel.OtpState.Loading

        TextButton(
            onClick = { 
                val activity = context as android.app.Activity
                viewModel.resendOtp(activity)
            },
            enabled = !isAnyLoading
        ) {
            Text("Resend OTP", color = PrimaryGreen, fontWeight = FontWeight.Medium)
        }
        
        TextButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier.padding(top = 16.dp)
        ) {
            Text("Edit Phone Number", color = Color.Gray)
        }
    }
}
