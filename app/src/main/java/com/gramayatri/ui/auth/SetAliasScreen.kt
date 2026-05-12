package com.gramayatri.ui.auth

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.gramayatri.viewmodel.AuthViewModel

@Composable
fun SetAliasScreen(
    viewModel: AuthViewModel = hiltViewModel(),
    onAliasSaved: () -> Unit
) {
    var alias by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            text = "Set Your Alias",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = alias,
            onValueChange = {
                alias = it
                error = ""
            },
            label = { Text("Enter Alias") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = com.gramayatri.ui.theme.PrimaryGreen,
                focusedLabelColor = com.gramayatri.ui.theme.PrimaryGreen,
                focusedTextColor = Color.Black,
                unfocusedTextColor = Color.Black,
                cursorColor = com.gramayatri.ui.theme.PrimaryGreen
            )
        )

        if (error.isNotEmpty()) {
            Text(error, color = Color.Red, modifier = Modifier.padding(top = 4.dp))
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                when {
                    alias.isEmpty() -> {
                        error = "Alias cannot be empty"
                    }
                    !alias.matches(Regex("^[a-zA-Z0-9]{1,20}$")) -> {
                        error = "Only alphanumeric (max 20 chars)"
                    }
                    else -> {
                        viewModel.saveAlias(alias,
                            onSuccess = {
                                Toast.makeText(context, "Welcome $alias!", Toast.LENGTH_SHORT).show()
                                onAliasSaved()
                            },
                            onError = {
                                error = it
                            }
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Continue")
        }
    }
}
