package edu.fhnw.notebookandroid

import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    Column(modifier = Modifier.fillMaxWidth().background(Color(0xFFCFE0FA)).verticalScroll(rememberScrollState()).padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onClose, enabled = !busy) { Text("‹ Notes", color = Color(0xFF3949DB)) }
            Spacer(Modifier.weight(1f))
            if (canEdit && !loading) {
                TextButton(enabled = !busy, onClick = {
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
                }) { Text(if (busy) "Saving..." else "Save", color = Color(0xFF3949DB)) }
                if (noteId != null) {
                    IconButton(enabled = !busy, onClick = { confirmingDelete = true },
                        modifier = Modifier.semantics { contentDescription = "Delete note" }) {
                        Canvas(Modifier.size(24.dp)) {
                            val color = Color(0xFFBF2E25)
                            val stroke = 2.dp.toPx()
                            drawLine(color, Offset(size.width * .2f, size.height * .25f), Offset(size.width * .8f, size.height * .25f), stroke)
                            drawLine(color, Offset(size.width * .35f, size.height * .25f), Offset(size.width * .4f, size.height * .85f), stroke)
                            drawLine(color, Offset(size.width * .65f, size.height * .25f), Offset(size.width * .6f, size.height * .85f), stroke)
                            drawLine(color, Offset(size.width * .4f, size.height * .85f), Offset(size.width * .6f, size.height * .85f), stroke)
                            drawLine(color, Offset(size.width * .4f, size.height * .14f), Offset(size.width * .6f, size.height * .14f), stroke)
                        }
                    }
                }
            }
        }
        if (loading) {
            CircularProgressIndicator()
        } else if (!canEdit) {
            Text(error, color = MaterialTheme.colorScheme.error)
        } else {
            BasicTextField(value = title, onValueChange = { title = it },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                enabled = !busy, modifier = Modifier.fillMaxWidth().padding(top = 16.dp).semantics { contentDescription = "Title" },
                textStyle = TextStyle(color = Color(0xFF181A20), fontSize = 32.sp, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(Color(0xFF3949DB)), singleLine = true,
                decorationBox = { inner ->
                    Box {
                        if (title.isEmpty()) Text("Title", style = TextStyle(color = Color(0xFF686A75), fontSize = 32.sp, fontWeight = FontWeight.Bold))
                        inner()
                    }
                })
            BasicTextField(value = content, onValueChange = { content = it },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp).padding(top = 24.dp).semantics { contentDescription = "Note content" },
                textStyle = TextStyle(color = Color(0xFF181A20), fontSize = 20.sp),
                cursorBrush = SolidColor(Color(0xFF3949DB)),
                decorationBox = { inner ->
                    Box {
                        if (content.isEmpty()) Text("Content", style = TextStyle(color = Color(0xFF686A75), fontSize = 20.sp))
                        inner()
                    }
                })
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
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
