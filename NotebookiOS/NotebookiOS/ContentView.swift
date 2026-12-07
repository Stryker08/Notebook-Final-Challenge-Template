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
    @State private var apiResult = ""

    var body: some View {
        Group {
        if isCheckingAuth {
            ProgressView()
        } else if isLoggedIn {
            VStack(spacing: 16) {
                Text("You've logged in")
                Text(Auth.auth().currentUser?.email ?? "")

                Button("Test API") {
                    Task { await testAPI() }
                }
                if !apiResult.isEmpty {
                    Text(apiResult)
                }

                if !errorMessage.isEmpty {
                    Text(errorMessage)
                        .foregroundStyle(.red)
                }

                Button("Log out") {
                    signOut()
                }
            }
        } else {
            VStack(spacing: 16) {
                TextField("Email", text: $email)
                    .textContentType(.emailAddress)
                    .keyboardType(.emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()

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
                    }
                    .accessibilityLabel(isPasswordVisible ? "Hide password" : "Show password")
                }

                if !errorMessage.isEmpty {
                    Text(errorMessage)
                        .foregroundStyle(.red)
                }

                if isLoading {
                    ProgressView()
                }

                Button("Login") {
                    signIn()
                }
                .disabled(isLoading)

                Button("Create account") {
                    showingRegistration = true
                }
                .disabled(isLoading)
            }
            .padding()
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

    private func testAPI() async {
        guard let user = Auth.auth().currentUser else {
            apiResult = "No signed-in user."
            return
        }

        do {
            let token = try await user.getIDToken()
            let url = URL(string: "http://localhost:3000/authed")!
            var request = URLRequest(url: url)
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
            let (data, response) = try await URLSession.shared.data(for: request)
            guard let response = response as? HTTPURLResponse, response.statusCode == 200 else {
                apiResult = "API request failed."
                return
            }
            let result = try JSONDecoder().decode(APIResponse.self, from: data)
            apiResult = "UID: \(result.uid)"
        } catch {
            apiResult = "API error: \(error.localizedDescription)"
        }
    }

    private struct APIResponse: Decodable {
        let uid: String
    }

    private func signOut() {
        do {
            try Auth.auth().signOut()
            password = ""
            errorMessage = ""
            apiResult = ""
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
