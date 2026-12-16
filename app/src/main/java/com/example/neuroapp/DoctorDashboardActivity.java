package com.example.neuroapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Doctor dashboard. Every query is scoped by me.hospitalId (see StaffBaseActivity).
 * Tabs: Upcoming appointments (this doctor's bookings) | Patient records (this hospital).
 */
public class DoctorDashboardActivity extends StaffBaseActivity {

    private final List<Appointment> appts = new ArrayList<>();
    private final List<PatientRecord> patients = new ArrayList<>();
    private AppointmentAdapter apptAdapter;
    private PatientAdapter patientAdapter;
    private RecyclerView rv;
    private TextView tvUpcoming, tvActive, tvCritical, tvEmpty;
    private View filterRow;
    private boolean showAppts = true, showTreated = false;

    @Override protected int layoutId() { return R.layout.activity_doctor_dashboard; }
    @Override protected String titleFor(String name) { return Nav.doctorLabel(name); }
    @Override protected String roleName() { return "Doctor"; }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tvUpcoming = findViewById(R.id.tvUpcoming);
        tvActive = findViewById(R.id.tvActive);
        tvCritical = findViewById(R.id.tvCritical);
        tvEmpty = findViewById(R.id.tvEmpty);
        filterRow = findViewById(R.id.filterRow);

        apptAdapter = new AppointmentAdapter(new AppointmentAdapter.Actions() {
            @Override public void onRecord(Appointment a) { openRecord(a.patientRecordId); }
            @Override public void onComplete(Appointment a) {
                db.collection("appointments").document(a.id)
                        .update("status", "Completed", "updatedAt", FieldValue.serverTimestamp())
                        .addOnFailureListener(e -> toast("Update failed: " + e.getMessage()));
            }
            @Override public void onCancel(Appointment a) { confirmCancel(a); }
        });
        patientAdapter = new PatientAdapter(p -> openRecord(p.id));

        rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(this));

        MaterialButtonToggleGroup tabs = findViewById(R.id.tabs);
        tabs.check(R.id.btnTabAppts);
        tabs.addOnButtonCheckedListener((g, id, checked) -> {
            if (!checked) return;
            showAppts = id == R.id.btnTabAppts;
            render();
        });

        ChipGroup filter = findViewById(R.id.filterGroup);
        filter.setOnCheckedStateChangeListener((g, ids) -> {
            showTreated = ids.contains(R.id.chipTreated);
            render();
        });
        render();
    }

    @Override
    protected void startListeners() {
        // Hospital scope: only appointments and patients of MY hospital are ever requested.
        listen(db.collection("appointments").whereEqualTo("hospitalId", me.hospitalId), (snap, e) -> {
            if (snap == null) { toastError(e); return; }
            appts.clear();
            for (DocumentSnapshot d : snap.getDocuments()) {
                Appointment a = Appointment.from(d);
                if (uid.equals(a.doctorId)) appts.add(a);   // this doctor's bookings
            }
            render();
        });
        listen(db.collection("patients").whereEqualTo("hospitalId", me.hospitalId), (snap, e) -> {
            if (snap == null) { toastError(e); return; }
            patients.clear();
            for (DocumentSnapshot d : snap.getDocuments()) patients.add(PatientRecord.from(d));
            render();
        });
    }

    private void render() {
        String today = Nav.today();
        List<Appointment> upcoming = new ArrayList<>();
        int scheduled = 0;
        for (Appointment a : appts) {
            if ("Cancelled".equals(a.status) || a.date.compareTo(today) < 0) continue;
            upcoming.add(a);
            if ("Scheduled".equals(a.status)) scheduled++;
        }
        Collections.sort(upcoming, (a, b) -> a.sortKey().compareTo(b.sortKey()));

        int active = 0, critical = 0;
        List<PatientRecord> shown = new ArrayList<>();
        for (PatientRecord p : patients) {
            boolean discharged = "Discharged".equals(p.status);
            if (!discharged) active++;
            if ("Critical".equals(p.status)) critical++;
            if (discharged == showTreated) shown.add(p);
        }
        Collections.sort(shown, (a, b) -> {
            int c = PatientAdapter.priority(a.status) - PatientAdapter.priority(b.status);
            return c != 0 ? c : a.name.compareToIgnoreCase(b.name);
        });

        tvUpcoming.setText(String.valueOf(scheduled));
        tvActive.setText(String.valueOf(active));
        tvCritical.setText(String.valueOf(critical));

        filterRow.setVisibility(showAppts ? View.GONE : View.VISIBLE);
        if (showAppts) {
            if (rv.getAdapter() != apptAdapter) rv.setAdapter(apptAdapter);
            apptAdapter.submit(upcoming);
            tvEmpty.setText("No upcoming appointments.");
            tvEmpty.setVisibility(upcoming.isEmpty() ? View.VISIBLE : View.GONE);
        } else {
            if (rv.getAdapter() != patientAdapter) rv.setAdapter(patientAdapter);
            patientAdapter.submit(shown);
            tvEmpty.setText(showTreated ? "No previously treated patients." : "No active patients.");
            tvEmpty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private void openRecord(String patientRecordId) {
        Intent i = new Intent(this, PatientRecordActivity.class);
        i.putExtra("patientId", patientRecordId);
        i.putExtra("role", Nav.DOCTOR);
        startActivity(i);
    }

    /** Cancelling also frees the time slot so another patient can book it. */
    private void confirmCancel(Appointment a) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Cancel appointment?")
                .setMessage(a.patientName + " • " + a.whenText())
                .setNegativeButton("Keep", null)
                .setPositiveButton("Cancel appointment", (d, w) -> {
                    WriteBatch b = db.batch();
                    b.update(db.collection("appointments").document(a.id),
                            "status", "Cancelled", "updatedAt", FieldValue.serverTimestamp());
                    b.delete(db.collection("bookedSlots").document(a.slotId()));
                    b.commit().addOnFailureListener(e -> toast("Cancel failed: " + e.getMessage()));
                })
                .show();
    }

    private void toast(String m) {
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }
}
