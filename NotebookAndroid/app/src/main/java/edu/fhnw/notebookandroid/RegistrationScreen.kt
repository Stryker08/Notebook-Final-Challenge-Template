package edu.fhnw.notebookandroid

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException

@Composable
fun RegistrationScreen(auth: FirebaseAuth, onReturnToLogin: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Create account")
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = confirmation, onValueChange = { confirmation = it }, label = { Text("Confirm password") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
        Text("Password must be at least 6 characters.")
        if (errorMessage.isNotEmpty()) Text(errorMessage, color = MaterialTheme.colorScheme.error)
        if (isLoading) CircularProgressIndicator()
        Button(enabled = !isLoading, onClick = {
            when {
                email.isBlank() || password.isEmpty() || confirmation.isEmpty() -> errorMessage = "Please fill in all fields."
                password.length < 6 -> errorMessage = "Password must be at least 6 characters."
                password != confirmation -> errorMessage = "Passwords do not match."
                else -> {
                    errorMessage = ""
                    isLoading = true
                    auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener { task ->
                        isLoading = false
                        if (task.isSuccessful) {
                            try {
                                auth.signOut()
                                onReturnToLogin()
                            } catch (error: Exception) {
                                errorMessage = "Account created, but couldn't sign out."
                            }
                        } else {
                            errorMessage = if (task.exception is FirebaseAuthUserCollisionException)
                                "Email already in use."
                            else task.exception?.localizedMessage ?: "Couldn't create account."
                        }
                    }
                }
            }
        }) { Text("Create account") }
        Button(enabled = !isLoading, onClick = onReturnToLogin) { Text("Return to login") }
    }
}
