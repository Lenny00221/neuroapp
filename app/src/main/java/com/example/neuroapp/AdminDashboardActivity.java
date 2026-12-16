package com.example.neuroapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Admin dashboard: Hospitals (add / verify / edit), Staff (verify credentials, assign hospital),
 * Analytics (per-hospital metrics). Live listeners keep all three tabs in sync.
 */
public class AdminDashboardActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private final List<ListenerRegistration> regs = new ArrayList<>();

    private final List<Hospital> hospitals = new ArrayList<>();
    private final List<Staff> staff = new ArrayList<>();
    private final List<PatientRecord> patients = new ArrayList<>();
    private final List<Appointment> appts = new ArrayList<>();
    private int userCount, patientAccounts;

    private HospitalAdapter hospitalAdapter;
    private StaffAdapter staffAdapter;
    private RecyclerView rvHospitals, rvStaff;
    private View scrollAnalytics, rowHospitalButtons;
    private LinearLayout llAnalytics;
    private TextView tvUsers, tvPatients, tvHospitals, tvStaffLine;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);
        db = FirebaseFirestore.getInstance();
        Nav.bindHeader(this, "Admin ", "Administration • hospitals, staff and analytics");

        tvUsers = findViewById(R.id.tvUsers);
        tvPatients = findViewById(R.id.tvPatients);
        tvHospitals = findViewById(R.id.tvHospitals);
        tvStaffLine = findViewById(R.id.tvStaffLine);
        rvHospitals = findViewById(R.id.rvHospitals);
        rvStaff = findViewById(R.id.rvStaff);
        scrollAnalytics = findViewById(R.id.scrollAnalytics);
        rowHospitalButtons = findViewById(R.id.rowHospitalButtons);
        llAnalytics = findViewById(R.id.llAnalytics);

        hospitalAdapter = new HospitalAdapter(this::showHospitalOptions);
        rvHospitals.setLayoutManager(new LinearLayoutManager(this));
        rvHospitals.setAdapter(hospitalAdapter);
        staffAdapter = new StaffAdapter(this::showStaffOptions);
        rvStaff.setLayoutManager(new LinearLayoutManager(this));
        rvStaff.setAdapter(staffAdapter);

        MaterialButtonToggleGroup tabs = findViewById(R.id.tabs);
        tabs.check(R.id.btnTabHospitals);
        tabs.addOnButtonCheckedListener((g, id, checked) -> {
            if (!checked) return;
            rvHospitals.setVisibility(id == R.id.btnTabHospitals ? View.VISIBLE : View.GONE);
            rowHospitalButtons.setVisibility(id == R.id.btnTabHospitals ? View.VISIBLE : View.GONE);
            rvStaff.setVisibility(id == R.id.btnTabStaff ? View.VISIBLE : View.GONE);
            scrollAnalytics.setVisibility(id == R.id.btnTabAnalytics ? View.VISIBLE : View.GONE);
        });

        findViewById(R.id.btnSeed).setOnClickListener(v ->
                SeedData.run(db)
                        .addOnSuccessListener(x -> toast("Sample hospitals, staff, patients and appointments added"))
                        .addOnFailureListener(e -> toast("Seed failed: " + e.getMessage())));
        findViewById(R.id.btnAddHospital).setOnClickListener(v -> showHospitalDialog(null));
    }

    @Override
    protected void onStart() {
        super.onStart();
        regs.add(db.collection("hospitals").addSnapshotListener((snap, e) -> {
            if (snap == null) { toast("Could not load hospitals: " + (e == null ? "" : e.getMessage())); return; }
            hospitals.clear();
            for (DocumentSnapshot d : snap.getDocuments()) hospitals.add(Hospital.from(d));
            Collections.sort(hospitals, (a, b) -> a.name.compareToIgnoreCase(b.name));
            refresh();
        }));
        regs.add(db.collection("users").addSnapshotListener((snap, e) -> {
            if (snap == null) return;
            staff.clear();
            userCount = snap.size();
            patientAccounts = 0;
            for (DocumentSnapshot d : snap.getDocuments()) {
                String r = d.getString("role");
                if (Nav.DOCTOR.equals(r) || Nav.NURSE.equals(r)) staff.add(Staff.from(d));
                else if (Nav.PATIENT.equals(r)) patientAccounts++;
            }
            // unverified first so they are not missed
            Collections.sort(staff, (a, b) -> {
                if (a.verified != b.verified) return a.verified ? 1 : -1;
                return a.name.compareToIgnoreCase(b.name);
            });
            refresh();
        }));
        regs.add(db.collection("patients").addSnapshotListener((snap, e) -> {
            if (snap == null) return;
            patients.clear();
            for (DocumentSnapshot d : snap.getDocuments()) patients.add(PatientRecord.from(d));
            refresh();
        }));
        regs.add(db.collection("appointments").addSnapshotListener((snap, e) -> {
            if (snap == null) return;
            appts.clear();
            for (DocumentSnapshot d : snap.getDocuments()) appts.add(Appointment.from(d));
            refresh();
        }));
    }

    @Override
    protected void onStop() {
        super.onStop();
        for (ListenerRegistration r : regs) r.remove();
        regs.clear();
    }

    private void refresh() {
        tvUsers.setText(String.valueOf(userCount));
        tvPatients.setText(String.valueOf(patients.size()));
        tvHospitals.setText(String.valueOf(hospitals.size()));
        hospitalAdapter.submit(hospitals);
        staffAdapter.submit(staff);

        int doctors = 0, nurses = 0, pending = 0, unassigned = 0;
        for (Staff s : staff) {
            if (Nav.DOCTOR.equals(s.role)) doctors++; else nurses++;
            if (!s.verified) pending++;
            if (s.hospitalId.isEmpty()) unassigned++;
        }
        tvStaffLine.setText("Doctors: " + doctors + "  •  Nurses: " + nurses + "  •  Pending verification: "
                + pending + "  •  No hospital: " + unassigned + "  •  Patient accounts: " + patientAccounts);
        renderAnalytics();
    }

    /** One card per hospital: active patients, scheduled appointments, verified doctors, active nurses. */
    private void renderAnalytics() {
        llAnalytics.removeAllViews();
        if (hospitals.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("No hospitals yet. Add one or use 'Seed sample data'.");
            tv.setTextColor(0xFF5F7285);
            llAnalytics.addView(tv);
            return;
        }
        for (Hospital h : hospitals) {
            int active = 0, scheduled = 0, doctors = 0, nurses = 0;
            for (PatientRecord p : patients)
                if (h.id.equals(p.hospitalId) && !"Discharged".equals(p.status)) active++;
            for (Appointment a : appts)
                if (h.id.equals(a.hospitalId) && "Scheduled".equals(a.status)) scheduled++;
            for (Staff s : staff) {
                if (!h.id.equals(s.hospitalId) || !s.verified) continue;
                if (Nav.DOCTOR.equals(s.role)) doctors++; else nurses++;
            }
            View card = LayoutInflater.from(this).inflate(R.layout.item_analytics, llAnalytics, false);
            ((TextView) card.findViewById(R.id.tvName)).setText(h.name);
            TextView ver = card.findViewById(R.id.tvVerified);
            ver.setText(h.verified ? "Verified" : "Not verified");
            ver.setTextColor(h.verified ? 0xFF2E7D32 : 0xFFEF6C00);
            ((TextView) card.findViewById(R.id.tvActive)).setText(String.valueOf(active));
            ((TextView) card.findViewById(R.id.tvAppts)).setText(String.valueOf(scheduled));
            ((TextView) card.findViewById(R.id.tvDoctors)).setText(String.valueOf(doctors));
            ((TextView) card.findViewById(R.id.tvNurses)).setText(String.valueOf(nurses));
            llAnalytics.addView(card);
        }
    }

    // ---------------------------------------------------------------- hospitals

    private void showHospitalOptions(Hospital h) {
        String toggle = h.verified ? "Remove verification" : "Mark as verified";
        new MaterialAlertDialogBuilder(this)
                .setTitle(h.name)
                .setItems(new String[]{toggle, "Edit details", "Delete hospital"}, (d, which) -> {
                    if (which == 0) {
                        db.collection("hospitals").document(h.id).update("verified", !h.verified);
                    } else if (which == 1) {
                        showHospitalDialog(h);
                    } else {
                        new MaterialAlertDialogBuilder(this)
                                .setTitle("Delete " + h.name + "?")
                                .setMessage("Staff assigned to it keep their hospital id until you reassign them.")
                                .setNegativeButton("Cancel", null)
                                .setPositiveButton("Delete", (dd, w) ->
                                        db.collection("hospitals").document(h.id).delete())
                                .show();
                    }
                })
                .show();
    }

    /** Add (existing == null) or edit a hospital: conditions, fee range and static address details. */
    private void showHospitalDialog(Hospital existing) {
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_add_hospital, null);
        final CheckBox[] cbs = {v.findViewById(R.id.cbStroke), v.findViewById(R.id.cbSci),
                v.findViewById(R.id.cbTbi), v.findViewById(R.id.cbPni)};
        if (existing != null) {
            set(v, R.id.etName, existing.name);
            set(v, R.id.etType, existing.type);
            set(v, R.id.etNeighborhood, existing.neighborhood);
            set(v, R.id.etAddress, existing.address);
            set(v, R.id.etLandmarks, existing.landmarks);
            set(v, R.id.etHours, existing.hours);
            set(v, R.id.etPhone, existing.phone);
            set(v, R.id.etFeeMin, String.valueOf(existing.feeMin));
            set(v, R.id.etFeeMax, String.valueOf(existing.feeMax));
            for (int i = 0; i < cbs.length; i++) cbs[i].setChecked(existing.conditions.contains(Nav.CONDITIONS[i]));
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? "Add hospital" : "Edit hospital")
                .setView(v)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {
                    String name = t(v, R.id.etName);
                    if (name.isEmpty() || t(v, R.id.etAddress).isEmpty()) {
                        toast("Name and street address are required");
                        return;
                    }
                    long min, max;
                    try {
                        min = Long.parseLong(t(v, R.id.etFeeMin));
                        max = Long.parseLong(t(v, R.id.etFeeMax));
                    } catch (NumberFormatException ex) {
                        toast("Fee range must be whole numbers");
                        return;
                    }
                    if (max < min) {
                        toast("Maximum fee must not be below the minimum");
                        return;
                    }
                    List<String> conds = new ArrayList<>();
                    for (int i = 0; i < cbs.length; i++) if (cbs[i].isChecked()) conds.add(Nav.CONDITIONS[i]);
                    if (conds.isEmpty()) {
                        toast("Tick at least one supported condition");
                        return;
                    }
                    Map<String, Object> m = new HashMap<>();
                    m.put("name", name);
                    m.put("type", t(v, R.id.etType));
                    m.put("neighborhood", t(v, R.id.etNeighborhood));
                    m.put("address", t(v, R.id.etAddress));
                    m.put("landmarks", t(v, R.id.etLandmarks));
                    m.put("hours", t(v, R.id.etHours));
                    m.put("phone", t(v, R.id.etPhone));
                    m.put("feeMin", min);
                    m.put("feeMax", max);
                    m.put("conditions", conds);
                    if (existing == null) {
                        m.put("verified", false);
                        m.put("ratingAvg", 0.0);
                        m.put("ratingCount", 0L);
                        db.collection("hospitals").add(m)
                                .addOnFailureListener(e -> toast("Failed: " + e.getMessage()));
                    } else {
                        db.collection("hospitals").document(existing.id).update(m)
                                .addOnFailureListener(e -> toast("Failed: " + e.getMessage()));
                    }
                })
                .show();
    }

    // ---------------------------------------------------------------- staff

    private void showStaffOptions(Staff s) {
        String toggle = s.verified ? "Revoke verification" : "Verify credentials";
        new MaterialAlertDialogBuilder(this)
                .setTitle(s.label() + " (" + s.role + ")")
                .setItems(new String[]{toggle, s.hospitalId.isEmpty() ? "Assign hospital" : "Reassign hospital"},
                        (d, which) -> {
                            if (which == 0) {
                                if (!s.verified && s.hospitalId.isEmpty()) {
                                    toast("Assign a hospital before verifying");
                                    return;
                                }
                                db.collection("users").document(s.uid).update("verified", !s.verified)
                                        .addOnFailureListener(e -> toast("Failed: " + e.getMessage()));
                            } else {
                                showAssignHospital(s);
                            }
                        })
                .show();
    }

    private void showAssignHospital(Staff s) {
        if (hospitals.isEmpty()) {
            toast("Add a hospital first");
            return;
        }
        String[] names = new String[hospitals.size()];
        for (int i = 0; i < names.length; i++) names[i] = hospitals.get(i).name;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Assign " + s.label() + " to")
                .setItems(names, (d, which) -> {
                    Hospital h = hospitals.get(which);
                    Map<String, Object> m = new HashMap<>();
                    m.put("hospitalId", h.id);
                    m.put("hospitalName", h.name);
                    db.collection("users").document(s.uid).update(m)
                            .addOnSuccessListener(x -> toast(s.label() + " now belongs to " + h.name))
                            .addOnFailureListener(e -> toast("Failed: " + e.getMessage()));
                })
                .show();
    }

    private void set(View root, int id, String value) {
        ((TextInputEditText) root.findViewById(id)).setText(value);
    }

    private String t(View root, int id) {
        TextInputEditText et = root.findViewById(id);
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private void toast(String m) {
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }
}
