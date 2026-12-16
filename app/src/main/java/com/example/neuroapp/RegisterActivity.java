package com.example.neuroapp;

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
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText etName, etEmail, etPassword, etSpecialty, etFee;
    private MaterialAutoCompleteTextView etRole, etHospital, etDays, etStart, etEnd;
    private View layoutStaff, layoutDoctor;
    private MaterialButton btnRegister;
    private ProgressBar progress;

    // hospitals loaded from Firestore: parallel lists (name shown in dropdown -> id saved on profile)
    private final List<String> hospitalIds = new ArrayList<>();
    private final List<String> hospitalNames = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etSpecialty = findViewById(R.id.etSpecialty);
        etFee = findViewById(R.id.etFee);
        etRole = findViewById(R.id.etRole);
        etHospital = findViewById(R.id.etHospital);
        etDays = findViewById(R.id.etDays);
        etStart = findViewById(R.id.etStart);
        etEnd = findViewById(R.id.etEnd);
        layoutStaff = findViewById(R.id.layoutStaff);
        layoutDoctor = findViewById(R.id.layoutDoctor);
        btnRegister = findViewById(R.id.btnRegister);
        progress = findViewById(R.id.progress);

        etRole.setAdapter(dropdown(Nav.ROLE_LABELS));
        etRole.setText(Nav.ROLE_LABELS[0], false);
        etRole.setOnItemClickListener((p, v, pos, id) -> updateRoleFields());

        etDays.setAdapter(dropdown(Schedule.DAY_PRESET_LABELS));
        etDays.setText(Schedule.DAY_PRESET_LABELS[0], false);
        String[] labels = Schedule.timeOptionLabels();
        etStart.setAdapter(dropdown(labels));
        etEnd.setAdapter(dropdown(labels));
        etStart.setText(Schedule.pretty12("09:00"), false);
        etEnd.setText(Schedule.pretty12("15:00"), false);

        updateRoleFields();
        loadHospitals();

        findViewById(R.id.tvBack).setOnClickListener(v -> finish());
        btnRegister.setOnClickListener(v -> register());
    }

    private ArrayAdapter<String> dropdown(String[] items) {
        return new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, items);
    }

    private String selectedRole() {
        return Nav.roleFromLabel(etRole.getText().toString());
    }

    private void updateRoleFields() {
        String role = selectedRole();
        boolean staff = Nav.DOCTOR.equals(role) || Nav.NURSE.equals(role);
        layoutStaff.setVisibility(staff ? View.VISIBLE : View.GONE);
        layoutDoctor.setVisibility(Nav.DOCTOR.equals(role) ? View.VISIBLE : View.GONE);
    }

    /** Fills the hospital dropdown from the "hospitals" collection. */
    private void loadHospitals() {
        FirebaseFirestore.getInstance().collection("hospitals").get()
                .addOnSuccessListener(snap -> {
                    hospitalIds.clear();
                    hospitalNames.clear();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        hospitalIds.add(d.getId());
                        String n = d.getString("name");
                        hospitalNames.add(n == null ? d.getId() : n);
                    }
                    etHospital.setAdapter(dropdown(hospitalNames.toArray(new String[0])));
                    if (hospitalNames.isEmpty()) {
                        etHospital.setHint("No hospitals yet: ask an admin to add one");
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Could not load hospitals: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void register() {
        final String name = text(etName), email = text(etEmail), pass = text(etPassword);
        final String role = selectedRole();
        if (name.isEmpty() || email.isEmpty() || pass.length() < 6) {
            toast("Fill all fields (password min 6 characters)");
            return;
        }

        final Map<String, Object> extra = new HashMap<>();
        if (Nav.DOCTOR.equals(role) || Nav.NURSE.equals(role)) {
            int idx = hospitalNames.indexOf(etHospital.getText().toString().trim());
            if (idx < 0) {
                toast("Select the hospital you work at");
                return;
            }
            extra.put("hospitalId", hospitalIds.get(idx));
            extra.put("hospitalName", hospitalNames.get(idx));
        }
        if (Nav.DOCTOR.equals(role)) {
            String specialty = text(etSpecialty), feeText = text(etFee);
            String days = etDays.getText().toString().trim();
            String start = toHhmm(etStart.getText().toString().trim());
            String end = toHhmm(etEnd.getText().toString().trim());
            if (specialty.isEmpty() || feeText.isEmpty()) {
                toast("Enter your specialty and consultation fee");
                return;
            }
            if (start.isEmpty() || end.isEmpty() || Schedule.minutes(end) <= Schedule.minutes(start)) {
                toast("Choose valid working hours (end after start)");
                return;
            }
            long fee;
            try {
                fee = Long.parseLong(feeText);
            } catch (NumberFormatException e) {
                toast("Consultation fee must be a whole number");
                return;
            }
            extra.put("specialty", specialty);
            extra.put("fee", fee);
            extra.put("workDaysLabel", days);
            extra.put("workDays", Schedule.daysFor(days));
            extra.put("workStart", start);
            extra.put("workEnd", end);
        }

        setLoading(true);
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, pass)
                .addOnSuccessListener(res -> {
                    // 1) save the display name  2) save the profile + role in Firestore
                    res.getUser().updateProfile(new UserProfileChangeRequest.Builder()
                                    .setDisplayName(name).build())
                            .addOnCompleteListener(t -> saveProfile(res.getUser().getUid(), name, email, role, extra));
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    toast("Registration failed: " + e.getMessage());
                });
    }

    private void saveProfile(String uid, String name, String email, String role, Map<String, Object> extra) {
        Map<String, Object> m = new HashMap<>(extra);
        m.put("name", name);
        m.put("email", email);
        m.put("role", role);
        // Doctors and nurses must be verified by an admin before they can open hospital records.
        m.put("verified", !(Nav.DOCTOR.equals(role) || Nav.NURSE.equals(role)));
        m.put("createdAt", FieldValue.serverTimestamp());

        FirebaseFirestore.getInstance().collection("users").document(uid).set(m)
                .addOnSuccessListener(v -> Nav.openDashboard(this, role))
                .addOnFailureListener(e -> {
                    setLoading(false);
                    toast("Could not save profile: " + e.getMessage());
                });
    }

    /** "3:00 PM" (dropdown label) -> "15:00" (stored form). Empty if not a known label. */
    private String toHhmm(String label) {
        String[] raw = Schedule.timeOptions();
        String[] pretty = Schedule.timeOptionLabels();
        for (int i = 0; i < pretty.length; i++) if (pretty[i].equals(label)) return raw[i];
        return "";
    }

    private String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private void toast(String m) {
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }

    private void setLoading(boolean on) {
        progress.setVisibility(on ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!on);
    }
}
