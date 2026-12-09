package edu.fhnw.notebookandroid

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseUser
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray

private data class NotePreview(val id: String, val title: String, val content: String)

@Composable
fun NotesScreen(user: FirebaseUser, modifier: Modifier = Modifier, onEditingChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    var permissionGranted by remember(user.uid) {
        mutableStateOf(Build.VERSION.SDK_INT < 37 || ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_LOCAL_NETWORK
        ) == PackageManager.PERMISSION_GRANTED)
    }
    var permissionDenied by remember(user.uid) { mutableStateOf(false) }
    var notes by remember(user.uid) { mutableStateOf<List<NotePreview>>(emptyList()) }
    var loading by remember(user.uid) { mutableStateOf(true) }
    var error by remember(user.uid) { mutableStateOf("") }
    var showingEditor by remember(user.uid) { mutableStateOf(false) }
    var selectedNoteId by remember(user.uid) { mutableStateOf<String?>(null) }
    var refreshCount by remember(user.uid) { mutableStateOf(0) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionGranted = granted
        permissionDenied = !granted
        if (!granted) loading = false
    }

    LaunchedEffect(user.uid) {
        if (!permissionGranted && Build.VERSION.SDK_INT >= 37) {
            permissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
    }

    DisposableEffect(user.uid, permissionGranted, showingEditor, refreshCount) {
        var active = true
        if (permissionGranted && !showingEditor) {
            loading = true
            error = ""
            user.getIdToken(false).addOnCompleteListener { tokenTask ->
                if (active) {
                    val token = if (tokenTask.isSuccessful) tokenTask.result?.token else null
                    if (token == null) {
                        error = "Couldn't load notes. Try again."
                        loading = false
                    } else {
                        Thread {
                            val result = runCatching {
                                val connection = URL("http://10.0.2.2:3000/notes").openConnection() as HttpURLConnection
                                try {
                                    connection.requestMethod = "GET"
                                    connection.connectTimeout = 10000
                                    connection.readTimeout = 10000
                                    connection.setRequestProperty("Authorization", "Bearer $token")
                                    check(connection.responseCode == 200)
                                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                                    val array = JSONArray(body)
                                    (0 until array.length()).map { index ->
                                        val note = array.getJSONObject(index)
                                        NotePreview(note.getString("id"), note.getString("title"), note.getString("content"))
                                    }
                                } finally {
                                    connection.disconnect()
                                }
                            }
                            Handler(Looper.getMainLooper()).post {
                                if (active) {
                                    result.onSuccess { notes = it }
                                        .onFailure { error = "Couldn't load notes. Try again." }
                                    loading = false
                                }
                            }
                        }.start()
                    }
                }
            }
        }
        onDispose { active = false }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showingEditor) {
            NoteEditorScreen(user = user, noteId = selectedNoteId, onClose = {
                showingEditor = false
                onEditingChange(false)
                refreshCount++
            })
            return@Column
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Notes", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = Color(0xFF181A20))
            if (permissionGranted) {
                IconButton(onClick = {
                    selectedNoteId = null
                    showingEditor = true
                    onEditingChange(true)
                }, modifier = Modifier.semantics { contentDescription = "Create note" }) {
                    Text("+", style = MaterialTheme.typography.headlineLarge, color = Color(0xFF3949DB))
                }
            }
        }
        when {
            permissionDenied -> Text("Local network access is needed to load notes.")
            loading -> CircularProgressIndicator()
            error.isNotEmpty() -> Text(error, color = MaterialTheme.colorScheme.error)
            notes.isEmpty() -> Text("No notes yet", color = Color(0xFF181A20))
            else -> LazyVerticalGrid(columns = GridCells.Adaptive(150.dp), modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(notes, key = { it.id }) { note ->
                    NoteCard(note.id, note.title, note.content, onClick = {
                        selectedNoteId = note.id
                        showingEditor = true
                        onEditingChange(true)
                    })
                }
            }
        }
    }
}

@Composable
private fun NoteCard(id: String, title: String, content: String, onClick: () -> Unit) {
    val colors = listOf(Color(0xFFCFE0FA), Color(0xFFFFF0B3), Color(0xFFD1F0D9), Color(0xFFFAD6E3), Color(0xFFE6E8ED))
    val hash = id.toByteArray(Charsets.UTF_8).fold(5381uL) { value, byte -> value * 33uL + byte.toUByte().toULong() }
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors[(hash % colors.size.toULong()).toInt()])) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF181A20))
            Text(content, maxLines = 3, overflow = TextOverflow.Ellipsis, color = Color(0xFF181A20))
        }
    }
}
