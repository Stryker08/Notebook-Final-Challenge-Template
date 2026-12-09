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
            HStack {
                Text("Notes")
                    .font(.largeTitle.bold())
                Spacer()
                Button {
                    editor = EditorDestination(noteId: nil)
                } label: {
                    Image(systemName: "plus")
                        .font(.title2)
                }
                .accessibilityLabel("Create note")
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
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 150), spacing: 12)], spacing: 12) {
                        ForEach(notes) { note in
                            Button {
                                editor = EditorDestination(noteId: note.id)
                            } label: {
                                NoteCard(id: note.id, title: note.title, content: note.content)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
            }
        }
        .padding()
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(Color(red: 0.94, green: 0.94, blue: 0.96))
        .preferredColorScheme(.light)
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
    let id: String
    let title: String
    let content: String

    private var backgroundColor: Color {
        let colors: [Color] = [
            Color(red: 0.81, green: 0.88, blue: 0.98),
            Color(red: 1.0, green: 0.94, blue: 0.70),
            Color(red: 0.82, green: 0.94, blue: 0.85),
            Color(red: 0.98, green: 0.84, blue: 0.89),
            Color(red: 0.90, green: 0.91, blue: 0.93),
        ]
        let hash = id.utf8.reduce(UInt64(5381)) { ($0 &* 33) &+ UInt64($1) }
        return colors[Int(hash % UInt64(colors.count))]
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(title).font(.headline)
            Text(content).lineLimit(3)
        }
        .foregroundStyle(.black)
        .frame(maxWidth: .infinity, minHeight: 110, alignment: .topLeading)
        .padding()
        .background(backgroundColor, in: RoundedRectangle(cornerRadius: 16))
    }
}
