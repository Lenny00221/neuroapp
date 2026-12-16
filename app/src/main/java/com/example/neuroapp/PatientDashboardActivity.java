package com.example.neuroapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Patient home: pick or describe the neurological problem, see verified hospitals that treat it
 * (with static address details), open one to see its doctors and book an appointment.
 */
public class PatientDashboardActivity extends AppCompatActivity {

    private final List<Hospital> all = new ArrayList<>();
    private String condition = "";     // canonical condition used for filtering ("" = no filter)
    private String problemText = "";   // what the patient picked or typed, passed on to booking
    private boolean suppressChips;

    private HospitalAdapter adapter;
    private TextView tvCount, tvMatch;
    private TextInputEditText etProblem;
    private ChipGroup chips;
    private ListenerRegistration reg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_patient_dashboard);
        Nav.bindHeader(this, "Hello, ", "Patient • find neurological care");

        tvCount = findViewById(R.id.tvCount);
        tvMatch = findViewById(R.id.tvMatch);
        etProblem = findViewById(R.id.etProblem);
        chips = findViewById(R.id.chipGroup);

        findViewById(R.id.btnEmergency).setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:999"))));
        findViewById(R.id.btnMyAppointments).setOnClickListener(v -> showMyAppointments());
        findViewById(R.id.btnMatch).setOnClickListener(v -> matchFromText());

        adapter = new HospitalAdapter(h -> {
            Intent i = new Intent(this, HospitalDetailActivity.class);
            i.putExtra("hospitalId", h.id);
            i.putExtra("condition", condition);
            i.putExtra("problem", problemText);
            startActivity(i);
        });
        RecyclerView rv = findViewById(R.id.rvHospitals);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setNestedScrollingEnabled(false);
        rv.setAdapter(adapter);

        chips.setOnCheckedStateChangeListener((group, ids) -> {
            if (suppressChips) return;
            if (ids.isEmpty()) {
                condition = "";
                problemText = "";
            } else {
                Chip chip = group.findViewById(ids.get(0));
                condition = String.valueOf(chip.getTag());
                problemText = condition;
                etProblem.setText("");
            }
            tvMatch.setText("");
            applyFilter();
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Real-time listener: the list updates by itself when an admin edits data.
        reg = FirebaseFirestore.getInstance().collection("hospitals")
                .addSnapshotListener((snap, e) -> {
                    if (snap == null) {
                        Toast.makeText(this, "Could not load hospitals: " + (e == null ? "" : e.getMessage()),
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    all.clear();
                    for (DocumentSnapshot d : snap.getDocuments()) all.add(Hospital.from(d));
                    applyFilter();
                });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (reg != null) reg.remove();
    }

    /** Free-text problem: map keywords to a condition; if nothing matches, show every verified hospital. */
    private void matchFromText() {
        String text = etProblem.getText() == null ? "" : etProblem.getText().toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(this, "Describe your symptoms or pick a condition above", Toast.LENGTH_SHORT).show();
            return;
        }
        suppressChips = true;
        chips.clearCheck();
        suppressChips = false;
        problemText = text;
        condition = ConditionMatcher.match(text);
        tvMatch.setText(condition.isEmpty()
                ? "We couldn't match this to a specific condition, so all verified hospitals are shown. "
                  + "The doctor will assess you at your appointment."
                : "Matched to: " + condition + " (a doctor will confirm the diagnosis).");
        applyFilter();
    }

    private void applyFilter() {
        List<Hospital> shown = new ArrayList<>();
        for (Hospital h : all) if (h.verified && h.treats(condition)) shown.add(h);
        Collections.sort(shown, (a, b) -> {
            int c = Double.compare(b.ratingAvg, a.ratingAvg);
            return c != 0 ? c : a.name.compareToIgnoreCase(b.name);
        });
        adapter.submit(shown);
        if (shown.isEmpty()) {
            tvCount.setText("No verified hospitals found for this condition yet. (Admin: use 'Seed sample data')");
        } else if (condition.isEmpty()) {
            tvCount.setText(shown.size() + " verified hospitals");
        } else {
            tvCount.setText(String.format(Locale.US, "%d verified hospitals treat %s", shown.size(), condition));
        }
    }

    /** Lists this patient's bookings (queried by patientId = their uid). */
    private void showMyAppointments() {
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        FirebaseFirestore.getInstance().collection("appointments").whereEqualTo("patientId", uid).get()
                .addOnSuccessListener(snap -> {
                    List<Appointment> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) list.add(Appointment.from(d));
                    Collections.sort(list, (a, b) -> b.sortKey().compareTo(a.sortKey()));
                    if (list.isEmpty()) {
                        new MaterialAlertDialogBuilder(this).setTitle("My appointments")
                                .setMessage("You have no appointments yet.")
                                .setPositiveButton("OK", null).show();
                        return;
                    }
                    String[] rows = new String[list.size()];
                    for (int i = 0; i < rows.length; i++) {
                        Appointment a = list.get(i);
                        rows[i] = a.whenText() + " • " + a.status + "\n"
                                + Nav.doctorLabel(a.doctorName) + " — " + a.hospitalName + "\n"
                                + Nav.kes(a.fee);
                    }
                    new MaterialAlertDialogBuilder(this).setTitle("My appointments")
                            .setItems(rows, null).setPositiveButton("Close", null).show();
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Could not load appointments: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }
}
