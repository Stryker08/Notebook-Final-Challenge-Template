package edu.fhnw.notebookandroid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import edu.fhnw.notebookandroid.ui.theme.NotebookAndroidTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NotebookAndroidTheme {
                Scaffold(modifier = Modifier.fillMaxSize(), containerColor = Color(0xFFF0F0F5)) { innerPadding ->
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
    var editingNote by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener {
            currentUser = it.currentUser
            if (it.currentUser == null) editingNote = false
            checkingAuth = false
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    Column(
        modifier = modifier.fillMaxSize().background(if (editingNote && currentUser != null) Color(0xFFCFE0FA) else Color(0xFFF0F0F5)).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (checkingAuth) {
            CircularProgressIndicator()
        } else if (showingRegistration) {
            RegistrationScreen(auth = auth, onReturnToLogin = { showingRegistration = false })
        } else if (currentUser != null) {
            if (!editingNote) Text(currentUser?.email.orEmpty(), color = Color(0xFF181A20))
            currentUser?.let { NotesScreen(user = it, modifier = Modifier.weight(1f), onEditingChange = { editingNote = it }) }
            if (!editingNote && errorMessage.isNotEmpty()) Text(errorMessage, color = MaterialTheme.colorScheme.error)
            if (!editingNote) Button(onClick = {
                try {
                    auth.signOut()
                    password = ""
                    errorMessage = ""
                } catch (error: Exception) {
                    errorMessage = "Couldn't log out. Try again."
                }
            }) { Text("Log out") }
        } else {
          Column(
              modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
              horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Spacer(Modifier.height(48.dp))
            Canvas(Modifier.size(68.dp).background(Color(0xFF3949DB), RoundedCornerShape(16.dp))) {
                val stroke = 2.5.dp.toPx()
                drawRoundRect(Color.White, topLeft = Offset(size.width * .30f, size.height * .24f),
                    size = Size(size.width * .40f, size.height * .52f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()), style = Stroke(stroke))
                drawLine(Color.White, Offset(size.width * .40f, size.height * .25f), Offset(size.width * .40f, size.height * .75f), stroke)
                drawLine(Color.White, Offset(size.width * .48f, size.height * .39f), Offset(size.width * .62f, size.height * .39f), stroke)
                drawLine(Color.White, Offset(size.width * .48f, size.height * .49f), Offset(size.width * .62f, size.height * .49f), stroke)
            }
            Spacer(Modifier.height(12.dp))
            Text("Pocket Notebook", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color(0xFF181A20))
            Text("Log in to see your notes.", color = Color(0xFF686A75))
            Spacer(Modifier.height(24.dp))
            val fieldColors = TextFieldDefaults.colors(
                focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = Color(0xFF181A20), unfocusedTextColor = Color(0xFF181A20),
                focusedPlaceholderColor = Color(0xFF686A75), unfocusedPlaceholderColor = Color(0xFF686A75)
            )
            Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                TextField(
                    value = email, onValueChange = { email = it }, placeholder = { Text("Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true, modifier = Modifier.fillMaxWidth(), colors = fieldColors
                )
                HorizontalDivider(color = Color(0xFFE3E3E8))
                TextField(
                    value = password, onValueChange = { password = it }, placeholder = { Text("Password") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true, modifier = Modifier.fillMaxWidth(), colors = fieldColors,
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) { PasswordEye(passwordVisible) }
                    }
                )
            }
            if (errorMessage.isNotEmpty()) Text(errorMessage, color = MaterialTheme.colorScheme.error)
            if (isLoading) CircularProgressIndicator()
            Spacer(Modifier.height(24.dp))
            Button(enabled = !isLoading, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3949DB)), onClick = {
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
            }) { Text("Log in", modifier = Modifier.padding(vertical = 6.dp), fontWeight = FontWeight.SemiBold) }
            TextButton(enabled = !isLoading, onClick = { showingRegistration = true }) {
                Text("Create account")
            }
          }
        }
    }
}

@Composable
private fun PasswordEye(visible: Boolean) {
    val description = if (visible) "Hide password" else "Show password"
    val color = Color(0xFF686A75)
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
