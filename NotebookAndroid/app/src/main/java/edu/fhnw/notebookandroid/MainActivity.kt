package edu.fhnw.notebookandroid

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import edu.fhnw.notebookandroid.ui.theme.NotebookAndroidTheme
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NotebookAndroidTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    LoginScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun LoginScreen(modifier: Modifier = Modifier) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    val auth = remember { FirebaseAuth.getInstance() }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(null) }
    var checkingAuth by remember { mutableStateOf(true) }
    var showingRegistration by remember { mutableStateOf(false) }
    var apiResult by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    val context = LocalContext.current
    var runAfterPermission by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) runAfterPermission = true
        else apiResult = "Local network access is needed to test the API."
    }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener {
            currentUser = it.currentUser
            checkingAuth = false
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (checkingAuth) {
            CircularProgressIndicator()
        } else if (showingRegistration) {
            RegistrationScreen(auth = auth, onReturnToLogin = { showingRegistration = false })
        } else if (currentUser != null) {
            Text("You've logged in")
            Text(currentUser?.email.orEmpty())
            val testApi = {
                val user = auth.currentUser
                if (user == null) {
                    apiResult = "No signed-in user."
                } else {
                    apiResult = ""
                    user.getIdToken(false).addOnCompleteListener { tokenTask ->
                        val token = if (tokenTask.isSuccessful) tokenTask.result?.token else null
                        if (!tokenTask.isSuccessful || token == null) {
                            apiResult = "Couldn't get an ID token."
                        } else {
                            Thread {
                                val result = try {
                                    val connection = URL("http://10.0.2.2:3000/authed").openConnection() as HttpURLConnection
                                    try {
                                        connection.requestMethod = "GET"
                                        connection.connectTimeout = 10000
                                        connection.readTimeout = 10000
                                        connection.setRequestProperty("Authorization", "Bearer $token")
                                        if (connection.responseCode == 200) {
                                            val body = connection.inputStream.bufferedReader().use { it.readText() }
                                            "UID: ${JSONObject(body).getString("uid")}"
                                        } else {
                                            "API request failed: ${connection.responseCode}"
                                        }
                                    } finally {
                                        connection.disconnect()
                                    }
                                } catch (error: Exception) {
                                    "API error: ${error.localizedMessage}"
                                }
                                Handler(Looper.getMainLooper()).post {
                                    if (auth.currentUser?.uid == user.uid) apiResult = result
                                }
                            }.start()
                        }
                    }
                }
            }
            androidx.compose.runtime.LaunchedEffect(runAfterPermission) {
                if (runAfterPermission) {
                    runAfterPermission = false
                    testApi()
                }
            }
            Button(onClick = {
                if (Build.VERSION.SDK_INT >= 37 && ContextCompat.checkSelfPermission(
                        context, Manifest.permission.ACCESS_LOCAL_NETWORK
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                } else {
                    testApi()
                }
            }) { Text("Test API") }
            if (apiResult.isNotEmpty()) Text(apiResult)
            if (errorMessage.isNotEmpty()) Text(errorMessage, color = MaterialTheme.colorScheme.error)
            Button(onClick = {
                try {
                    auth.signOut()
                    password = ""
                    apiResult = ""
                    errorMessage = ""
                } catch (error: Exception) {
                    errorMessage = "Couldn't log out. Try again."
                }
            }) { Text("Log out") }
        } else {
            OutlinedTextField(
                value = email, onValueChange = { email = it }, label = { Text("Email") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password, onValueChange = { password = it }, label = { Text("Password") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        PasswordEye(passwordVisible)
                    }
                }
            )
            if (errorMessage.isNotEmpty()) Text(errorMessage, color = MaterialTheme.colorScheme.error)
            if (isLoading) CircularProgressIndicator()
            Button(enabled = !isLoading, onClick = {
                if (email.isBlank() || password.isEmpty()) {
                    errorMessage = "Email or password was incorrect."
                } else {
                    errorMessage = ""
                    isLoading = true
                    auth.signInWithEmailAndPassword(email, password)
                        .addOnCompleteListener { task ->
                            isLoading = false
                            if (!task.isSuccessful) errorMessage = when (task.exception) {
                                is FirebaseNetworkException -> "Couldn't connect. Try again."
                                is FirebaseAuthInvalidCredentialsException, is FirebaseAuthInvalidUserException ->
                                    "Email or password was incorrect."
                                else -> "Couldn't sign in. Try again."
                            }
                        }
                }
            }) { Text("Login") }
            Button(enabled = !isLoading, onClick = { showingRegistration = true }) {
                Text("Create account")
            }
        }
    }
}

@Composable
private fun PasswordEye(visible: Boolean) {
    val description = if (visible) "Hide password" else "Show password"
    val color = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.size(24.dp).semantics { contentDescription = description }) {
        val eye = Path().apply {
            moveTo(0f, size.height / 2)
            quadraticTo(size.width / 2, 0f, size.width, size.height / 2)
            quadraticTo(size.width / 2, size.height, 0f, size.height / 2)
            close()
        }
        if (visible) {
            drawPath(eye, color)
            drawCircle(Color.White, radius = size.minDimension * 0.13f)
        } else {
            drawPath(eye, color, style = Stroke(width = 2.dp.toPx()))
            drawCircle(color, radius = size.minDimension * 0.13f)
        }
    }
}
