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
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.gramayatri.navigation.Screen
import com.gramayatri.ui.theme.PrimaryGreen
import com.gramayatri.ui.theme.SuccessLightGreen
import com.gramayatri.viewmodel.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    navController: NavController,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val otpState by viewModel.otpState.collectAsStateWithLifecycle()
    var phoneNumber by remember { mutableStateOf("") }

    LaunchedEffect(otpState) {
        if (otpState is AuthViewModel.OtpState.CodeSent) {
            navController.navigate(Screen.OtpVerify.createRoute("+91$phoneNumber"))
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

        // Logo & heading
        Text("🚌", fontSize = 48.sp)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Welcome to Grama-Yatri",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = PrimaryGreen
        )
        /*
        Text(
            text = "Sign in with your mobile number",
            fontSize = 14.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 4.dp, bottom = 32.dp)
        )

        // ── Phone Entry ──────────────────────────────────────
        OutlinedTextField(
            value = phoneNumber,
            onValueChange = { if (it.length <= 10) phoneNumber = it },
            label = { Text("Mobile Number") },
            prefix = { Text("+91  ") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryGreen,
                focusedLabelColor = PrimaryGreen,
                focusedTextColor = Color.Black,
                unfocusedTextColor = Color.Black
            )
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "OTP will be sent for verification",
            fontSize = 12.sp,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(24.dp))
        
        val isLoading = otpState is AuthViewModel.OtpState.Loading
        
        Button(
            onClick = {
                val activity = context as android.app.Activity
                viewModel.sendOtp("+91$phoneNumber", activity)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
            shape = RoundedCornerShape(12.dp),
            enabled = phoneNumber.length == 10 && !isLoading
        ) {
            if (isLoading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
            else Text("Send OTP", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        */

        if (otpState is AuthViewModel.OtpState.Error) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = (otpState as AuthViewModel.OtpState.Error).message,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp
            )
        }

        /*
        Spacer(modifier = Modifier.height(24.dp))
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = Color.LightGray)
            Text("  OR  ", color = Color.Gray, fontSize = 12.sp)
            HorizontalDivider(modifier = Modifier.weight(1f), color = Color.LightGray)
        }

        Spacer(modifier = Modifier.height(24.dp))
        */

        OutlinedButton(
            onClick = { navController.navigate(Screen.EmailLogin.route) },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryGreen),
            border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryGreen)
        ) {
            Text("Continue with Email", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }

    }
}
