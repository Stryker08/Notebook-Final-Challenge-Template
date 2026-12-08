package edu.fhnw.notebookandroid

import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseUser
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

@Composable
fun NoteEditorScreen(user: FirebaseUser, noteId: String?, onClose: () -> Unit) {
    var title by remember(user.uid, noteId) { mutableStateOf("") }
    var content by remember(user.uid, noteId) { mutableStateOf("") }
    var loading by remember(user.uid, noteId) { mutableStateOf(noteId != null) }
    var canEdit by remember(user.uid, noteId) { mutableStateOf(noteId == null) }
    var busy by remember(user.uid, noteId) { mutableStateOf(false) }
    var error by remember(user.uid, noteId) { mutableStateOf("") }
    var confirmingDelete by remember(user.uid, noteId) { mutableStateOf(false) }
    val alive = remember(user.uid, noteId) { mutableStateOf(true) }

    BackHandler { if (!busy) onClose() }

    DisposableEffect(user.uid, noteId) {
        alive.value = true
        if (noteId != null) {
            noteRequest(user, "GET", noteId, null) { result ->
                if (alive.value) {
                    result.onSuccess { response ->
                        try {
                            val note = JSONObject(response)
                            title = note.getString("title")
                            content = note.getString("content")
                            canEdit = true
                        } catch (_: Exception) {
                            error = "Couldn't load the note. Try again."
                        }
                    }.onFailure { error = "Couldn't load the note. Try again." }
                    loading = false
                }
            }
        }
        onDispose { alive.value = false }
    }

    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(8.dp)) {
        TextButton(onClick = onClose, enabled = !busy) { Text("Back to notes") }
        Text(if (noteId == null) "Create note" else "Edit note", style = MaterialTheme.typography.headlineSmall)
        if (loading) {
            CircularProgressIndicator()
        } else if (!canEdit) {
            Text(error, color = MaterialTheme.colorScheme.error)
        } else {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                enabled = !busy, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Content") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                enabled = !busy, minLines = 4, modifier = Modifier.fillMaxWidth())
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
            Button(enabled = !busy, onClick = {
                if (title.isBlank() || content.isBlank()) {
                    error = "Title and content cannot be empty."
                } else {
                    error = ""
                    busy = true
                    val body = JSONObject().put("title", title).put("content", content)
                    noteRequest(user, if (noteId == null) "POST" else "PUT", noteId, body) { result ->
                        if (alive.value) {
                            busy = false
                            result.onSuccess { onClose() }.onFailure {
                                error = if (noteId == null) "Couldn't create the note. Try again." else "Couldn't save the note. Try again."
                            }
                        }
                    }
                }
            }) { Text(if (busy) "Please wait..." else "Save") }
            if (noteId != null) {
                Button(enabled = !busy, onClick = { confirmingDelete = true }) { Text("Delete") }
            }
        }
    }

    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text("Delete this note?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDelete = false
                    busy = true
                    error = ""
                    noteRequest(user, "DELETE", noteId, null) { result ->
                        if (alive.value) {
                            busy = false
                            result.onSuccess { onClose() }.onFailure { error = "Delete failed." }
                        }
                    }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmingDelete = false }) { Text("Cancel") } }
        )
    }
}

private fun noteRequest(user: FirebaseUser, method: String, noteId: String?, body: JSONObject?, callback: (Result<String>) -> Unit) {
    user.getIdToken(false).addOnCompleteListener { tokenTask ->
        val token = if (tokenTask.isSuccessful) tokenTask.result?.token else null
        if (token == null) {
            callback(Result.failure(IllegalStateException("Could not get ID token")))
        } else {
            Thread {
                val result = runCatching {
                    val suffix = if (noteId == null) "" else "/${Uri.encode(noteId)}"
                    val connection = URL("http://10.0.2.2:3000/notes$suffix").openConnection() as HttpURLConnection
                    try {
                        connection.requestMethod = method
                        connection.connectTimeout = 10000
                        connection.readTimeout = 10000
                        connection.setRequestProperty("Authorization", "Bearer $token")
                        if (body != null) {
                            connection.doOutput = true
                            connection.setRequestProperty("Content-Type", "application/json")
                            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                        }
                        check(connection.responseCode in 200..299)
                        connection.inputStream.bufferedReader().use { it.readText() }
                    } finally {
                        connection.disconnect()
                    }
                }
                Handler(Looper.getMainLooper()).post { callback(result) }
            }.start()
        }
    }
}
