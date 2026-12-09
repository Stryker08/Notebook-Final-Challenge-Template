import SwiftUI
import FirebaseAuth

private struct NoteData: Codable {
    let title: String
    let content: String
}

struct NoteEditorView: View {
    let noteId: String?
    let onChanged: () -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var title = ""
    @State private var content = ""
    @State private var isLoading = true
    @State private var canEdit = false
    @State private var isBusy = false
    @State private var errorMessage = ""
    @State private var confirmingDelete = false
    private let editorBackground = Color(red: 0.81, green: 0.88, blue: 0.98)

    var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 16) {
                if isLoading {
                    ProgressView("Loading note...")
                } else if canEdit {
                    TextField("Title", text: $title)
                        .font(.largeTitle.bold())
                        .accessibilityLabel("Title")
                    TextEditor(text: $content)
                        .font(.title3)
                        .scrollContentBackground(.hidden)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                        .accessibilityLabel("Note content")

                    if !errorMessage.isEmpty {
                        Text(errorMessage).foregroundStyle(.red)
                    }

                } else {
                    Text(errorMessage).foregroundStyle(.red)
                }
            }
            .padding()
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            .background(editorBackground.ignoresSafeArea())
            .navigationBarTitleDisplayMode(.inline)
            .toolbarBackground(editorBackground, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button {
                        dismiss()
                    } label: {
                        Label("Notes", systemImage: "chevron.left")
                    }
                        .disabled(isBusy)
                }
                ToolbarItemGroup(placement: .topBarTrailing) {
                    if canEdit {
                        Button(isBusy ? "Saving..." : "Save") {
                            Task { await saveNote() }
                        }
                        .disabled(isBusy)

                        if noteId != nil {
                            Button(role: .destructive) {
                                confirmingDelete = true
                            } label: {
                                Image(systemName: "trash")
                            }
                            .accessibilityLabel("Delete note")
                            .tint(.red)
                            .disabled(isBusy)
                        }
                    }
                }
            }
            .tint(.indigo)
            .interactiveDismissDisabled(isBusy)
            .confirmationDialog("Delete this note?", isPresented: $confirmingDelete, titleVisibility: .visible) {
                Button("Delete", role: .destructive) {
                    Task { await deleteNote() }
                }
                Button("Cancel", role: .cancel) { }
            }
        }
        .preferredColorScheme(.light)
        .task { await loadNote() }
    }

    private func loadNote() async {
        guard let noteId else {
            canEdit = true
            isLoading = false
            return
        }
        do {
            let data = try await request(method: "GET", noteId: noteId)
            let note = try JSONDecoder().decode(NoteData.self, from: data)
            guard !Task.isCancelled else { return }
            title = note.title
            content = note.content
            canEdit = true
        } catch {
            guard !Task.isCancelled else { return }
            errorMessage = "Couldn't load the note. Try again."
        }
        isLoading = false
    }

    private func saveNote() async {
        guard !title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty,
              !content.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
            errorMessage = "Title and content cannot be empty."
            return
        }
        errorMessage = ""
        isBusy = true
        do {
            let body = try JSONEncoder().encode(NoteData(title: title, content: content))
            _ = try await request(method: noteId == nil ? "POST" : "PATCH", noteId: noteId, body: body)
            onChanged()
            dismiss()
        } catch {
            errorMessage = noteId == nil ? "Couldn't create the note. Try again." : "Couldn't save the note. Try again."
        }
        isBusy = false
    }

    private func deleteNote() async {
        guard let noteId else { return }
        errorMessage = ""
        isBusy = true
        do {
            _ = try await request(method: "DELETE", noteId: noteId)
            onChanged()
            dismiss()
        } catch {
            errorMessage = "Delete failed."
        }
        isBusy = false
    }

    private func request(method: String, noteId: String?, body: Data? = nil) async throws -> Data {
        guard let user = Auth.auth().currentUser else { throw URLError(.userAuthenticationRequired) }
        let token = try await user.getIDToken()
        var url = URL(string: "http://localhost:3000/notes")!
        if let noteId { url.appendPathComponent(noteId) }
        var request = URLRequest(url: url)
        request.httpMethod = method
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        if let body {
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            request.httpBody = body
        }
        let (data, response) = try await URLSession.shared.data(for: request)
        guard let response = response as? HTTPURLResponse, (200...299).contains(response.statusCode) else {
            throw URLError(.badServerResponse)
        }
        return data
    }
}
