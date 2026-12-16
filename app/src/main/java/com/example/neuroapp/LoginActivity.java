package com.example.neuroapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private MaterialAutoCompleteTextView etRole;
    private MaterialButton btnLogin;
    private ProgressBar progress;
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etRole = findViewById(R.id.etRole);
        btnLogin = findViewById(R.id.btnLogin);
        progress = findViewById(R.id.progress);

        etRole.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, Nav.ROLE_LABELS));
        etRole.setText(Nav.ROLE_LABELS[0], false); // false = don't filter the list by this text

        btnLogin.setOnClickListener(v -> attemptLogin());
        findViewById(R.id.tvRegister).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        // Already signed in? Skip the form and go straight to the right dashboard.
        if (auth.getCurrentUser() != null) {
            setLoading(true);
            routeByRole(auth.getCurrentUser().getUid(), null);
        }
    }

    private void attemptLogin() {
        String email = etEmail.getText() == null ? "" : etEmail.getText().toString().trim();
        String pass = etPassword.getText() == null ? "" : etPassword.getText().toString();
        if (email.isEmpty() || pass.isEmpty()) {
            toast("Enter your email and password");
            return;
        }
        final String expectedRole = Nav.roleFromLabel(etRole.getText().toString());
        setLoading(true);
        auth.signInWithEmailAndPassword(email, pass)
                .addOnSuccessListener(r -> routeByRole(r.getUser().getUid(), expectedRole))
                .addOnFailureListener(e -> {
                    setLoading(false);
                    toast("Sign in failed: " + e.getMessage());
                });
    }

    /** Reads users/{uid}.role and opens that dashboard. */
    private void routeByRole(String uid, String expectedRole) {
        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        auth.signOut();
                        setLoading(false);
                        toast("No profile found for this account");
                        return;
                    }
                    String role = doc.getString("role");
                    if (expectedRole != null && !expectedRole.equals(role)) {
                        auth.signOut();
                        setLoading(false);
                        toast("This account is registered as: " + role);
                        return;
                    }
                    Nav.openDashboard(this, role);
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    toast("Could not load profile: " + e.getMessage());
                });
    }

    private void setLoading(boolean on) {
        progress.setVisibility(on ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!on);
    }

    private void toast(String m) {
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }
}
