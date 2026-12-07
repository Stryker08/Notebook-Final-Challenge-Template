import SwiftUI
import FirebaseAuth

struct RegistrationView: View {
    @Environment(\.dismiss) private var dismiss
    @State private var email = ""
    @State private var password = ""
    @State private var confirmation = ""
    @State private var isLoading = false
    @State private var errorMessage = ""

    var body: some View {
        VStack(spacing: 16) {
            Text("Create account")
            TextField("Email", text: $email)
                .textContentType(.emailAddress)
                .keyboardType(.emailAddress)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
            SecureField("Password", text: $password)
                .textContentType(.oneTimeCode)
            SecureField("Confirm password", text: $confirmation)
                .textContentType(.oneTimeCode)
            Text("Password must be at least 6 characters.")

            if !errorMessage.isEmpty {
                Text(errorMessage).foregroundStyle(.red)
            }
            if isLoading {
                ProgressView()
            }
            Button("Create account") { createAccount() }
                .disabled(isLoading)
            Button("Return to login") { dismiss() }
                .disabled(isLoading)
        }
        .padding()
        .interactiveDismissDisabled(isLoading)
    }

    private func createAccount() {
        guard !email.isEmpty, !password.isEmpty, !confirmation.isEmpty else {
            errorMessage = "Please fill in all fields."
            return
        }
        guard password.count >= 6 else {
            errorMessage = "Password must be at least 6 characters."
            return
        }
        guard password == confirmation else {
            errorMessage = "Passwords do not match."
            return
        }

        errorMessage = ""
        isLoading = true
        Auth.auth().createUser(withEmail: email, password: password) { _, error in
            isLoading = false
            if let error = error as NSError? {
                if error.domain == AuthErrorDomain && error.code == AuthErrorCode.emailAlreadyInUse.rawValue {
                    errorMessage = "Email already in use."
                } else {
                    errorMessage = error.localizedDescription
                }
                return
            }

            do {
                try Auth.auth().signOut()
                dismiss()
            } catch {
                errorMessage = "Account created, but couldn't sign out: \(error.localizedDescription)"
            }
        }
    }
}

#Preview {
    RegistrationView()
}
