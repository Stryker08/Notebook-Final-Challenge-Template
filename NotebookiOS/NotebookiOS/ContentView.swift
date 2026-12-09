import SwiftUI
import FirebaseAuth

struct ContentView: View {
    @State private var email = ""
    @State private var password = ""
    @State private var isPasswordVisible = false
    @State private var isLoading = false
    @State private var isLoggedIn = false
    @State private var errorMessage = ""
    @State private var isCheckingAuth = true
    @State private var authListener: AuthStateDidChangeListenerHandle?
    @State private var showingRegistration = false

    var body: some View {
        Group {
        if isCheckingAuth {
            ProgressView()
        } else if isLoggedIn {
            VStack(spacing: 16) {
                Text(Auth.auth().currentUser?.email ?? "")
                NotesView()

                if !errorMessage.isEmpty {
                    Text(errorMessage)
                        .foregroundStyle(.red)
                }

                Button("Log out") {
                    signOut()
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Color(red: 0.94, green: 0.94, blue: 0.96).ignoresSafeArea())
            .preferredColorScheme(.light)
        } else {
            ScrollView {
                VStack(spacing: 24) {
                    VStack(spacing: 12) {
                        Image(systemName: "book.closed")
                            .font(.system(size: 30, weight: .medium))
                            .foregroundStyle(.white)
                            .frame(width: 68, height: 68)
                            .background(.indigo, in: RoundedRectangle(cornerRadius: 16))
                            .accessibilityHidden(true)

                        Text("Pocket Notebook")
                            .font(.title.bold())
                        Text("Log in to see your notes.")
                            .foregroundStyle(.secondary)
                    }

                    VStack(spacing: 0) {
                        TextField("Email", text: $email)
                            .textContentType(.emailAddress)
                            .keyboardType(.emailAddress)
                            .textInputAutocapitalization(.never)
                            .autocorrectionDisabled()
                            .padding(16)

                        Divider().padding(.leading, 16)

                        HStack {
                            Group {
                                if isPasswordVisible {
                                    TextField("Password", text: $password)
                                } else {
                                    SecureField("Password", text: $password)
                                }
                            }
                            .textContentType(.password)
                            .textInputAutocapitalization(.never)
                            .autocorrectionDisabled()

                            Button {
                                isPasswordVisible.toggle()
                            } label: {
                                Image(systemName: isPasswordVisible ? "eye.fill" : "eye")
                                    .foregroundStyle(.secondary)
                            }
                            .accessibilityLabel(isPasswordVisible ? "Hide password" : "Show password")
                        }
                        .padding(16)
                    }
                    .background(.white, in: RoundedRectangle(cornerRadius: 12))

                    if !errorMessage.isEmpty {
                        Text(errorMessage)
                            .foregroundStyle(.red)
                    }

                    if isLoading {
                        ProgressView()
                    }

                    Button("Log in") {
                        signIn()
                    }
                    .fontWeight(.semibold)
                    .foregroundStyle(.white)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 15)
                    .background(.indigo, in: RoundedRectangle(cornerRadius: 12))
                    .disabled(isLoading)
                    .opacity(isLoading ? 0.6 : 1)

                    Button("Create account") {
                        showingRegistration = true
                    }
                    .foregroundStyle(.indigo)
                    .disabled(isLoading)
                }
                .padding(.horizontal, 20)
                .padding(.top, 64)
                .frame(maxWidth: 440)
                .frame(maxWidth: .infinity)
            }
            .background(Color(red: 0.94, green: 0.94, blue: 0.96).ignoresSafeArea())
            .preferredColorScheme(.light)
        }
        }
        .sheet(isPresented: $showingRegistration) {
            RegistrationView()
        }
        .onAppear {
            guard authListener == nil else { return }
            authListener = Auth.auth().addStateDidChangeListener { _, user in
                isLoggedIn = user != nil
                isCheckingAuth = false
            }
        }
        .onDisappear {
            if let authListener {
                Auth.auth().removeStateDidChangeListener(authListener)
                self.authListener = nil
            }
        }
    }

    private func signOut() {
        do {
            try Auth.auth().signOut()
            password = ""
            errorMessage = ""
            isLoggedIn = false
        } catch {
            errorMessage = "Server error. Couldn't log out."
        }
    }

    private func signIn() {
        isLoading = true
        errorMessage = ""

        Auth.auth().signIn(withEmail: email, password: password) { _, error in
            isLoading = false
            guard let error = error as NSError? else {
                isLoggedIn = true
                return
            }

            if error.domain == AuthErrorDomain && error.code == AuthErrorCode.networkError.rawValue {
                errorMessage = "Couldn't connect. Try again."
            } else if error.domain == AuthErrorDomain &&
                        [AuthErrorCode.invalidEmail.rawValue, AuthErrorCode.wrongPassword.rawValue,
                         AuthErrorCode.userNotFound.rawValue, AuthErrorCode.invalidCredential.rawValue].contains(error.code) {
                errorMessage = "Email or password was incorrect."
            } else {
                errorMessage = "Couldn't sign in. Try again."
            }
        }
    }
}

#Preview {
    ContentView()
}
