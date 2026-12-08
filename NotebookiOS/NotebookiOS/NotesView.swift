import SwiftUI
import FirebaseAuth

private struct NotePreview: Decodable, Identifiable {
    let id: String
    let title: String
    let content: String
}

private struct EditorDestination: Identifiable {
    let noteId: String?
    var id: String { noteId.map { "note-\($0)" } ?? "new" }
}

struct NotesView: View {
    @State private var notes: [NotePreview] = []
    @State private var isLoading = true
    @State private var errorMessage = ""
    @State private var editor: EditorDestination?
    @State private var refreshCount = 0

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("Pocket Notebook")
                .font(.title)

            Button("Create note") {
                editor = EditorDestination(noteId: nil)
            }

            if isLoading {
                ProgressView("Loading notes...")
            } else if !errorMessage.isEmpty {
                Text(errorMessage)
                    .foregroundStyle(.red)
            } else if notes.isEmpty {
                Text("No notes yet")
            } else {
                ScrollView {
                    LazyVStack(spacing: 12) {
                        ForEach(notes) { note in
                            Button {
                                editor = EditorDestination(noteId: note.id)
                            } label: {
                                NoteCard(title: note.title, content: note.content)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
            }
        }
        .padding()
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .task(id: refreshCount) { await loadNotes() }
        .sheet(item: $editor) { destination in
            NoteEditorView(noteId: destination.noteId) {
                refreshCount += 1
            }
        }
    }

    private func loadNotes() async {
        isLoading = true
        errorMessage = ""
        guard let user = Auth.auth().currentUser else {
            isLoading = false
            errorMessage = "Couldn't load notes. Try again."
            return
        }

        do {
            let token = try await user.getIDToken()
            var request = URLRequest(url: URL(string: "http://localhost:3000/notes")!)
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
            let (data, response) = try await URLSession.shared.data(for: request)
            guard let response = response as? HTTPURLResponse, response.statusCode == 200 else {
                throw URLError(.badServerResponse)
            }
            let loadedNotes = try JSONDecoder().decode([NotePreview].self, from: data)
            guard !Task.isCancelled, Auth.auth().currentUser?.uid == user.uid else { return }
            notes = loadedNotes
            isLoading = false
        } catch {
            guard !Task.isCancelled else { return }
            errorMessage = "Couldn't load notes. Try again."
            isLoading = false
        }
    }
}

private struct NoteCard: View {
    let title: String
    let content: String

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(title).font(.headline)
            Text(content).lineLimit(3)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding()
        .background(.thinMaterial, in: RoundedRectangle(cornerRadius: 12))
    }
}
