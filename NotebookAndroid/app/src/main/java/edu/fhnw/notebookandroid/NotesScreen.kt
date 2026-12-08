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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
fun NotesScreen(user: FirebaseUser, modifier: Modifier = Modifier) {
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
                refreshCount++
            })
            return@Column
        }
        Text("Pocket Notebook", style = MaterialTheme.typography.headlineSmall)
        if (permissionGranted) {
            Button(onClick = {
                selectedNoteId = null
                showingEditor = true
            }) { Text("Create note") }
        }
        when {
            permissionDenied -> Text("Local network access is needed to load notes.")
            loading -> CircularProgressIndicator()
            error.isNotEmpty() -> Text(error, color = MaterialTheme.colorScheme.error)
            notes.isEmpty() -> Text("No notes yet")
            else -> LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(notes, key = { it.id }) { note ->
                    NoteCard(note.title, note.content, onClick = {
                        selectedNoteId = note.id
                        showingEditor = true
                    })
                }
            }
        }
    }
}

@Composable
private fun NoteCard(title: String, content: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(content, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}
