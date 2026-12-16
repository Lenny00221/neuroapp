package com.example.neuroapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Nurse dashboard. Tabs: "Doctors who need you" (care requests from doctors of the SAME hospital,
 * addressed to this nurse) | Patient records (this hospital, with the doctor's diagnosis).
 */
public class NurseDashboardActivity extends StaffBaseActivity {

    private final List<CareTask> tasks = new ArrayList<>();
    private final List<PatientRecord> patients = new ArrayList<>();
    private CareTaskAdapter taskAdapter;
    private PatientAdapter patientAdapter;
    private RecyclerView rv;
    private TextView tvOpen, tvPatients, tvCritical, tvEmpty;
    private boolean showTasks = true;

    @Override protected int layoutId() { return R.layout.activity_nurse_dashboard; }
    @Override protected String titleFor(String name) { return Nav.nurseLabel(name); }
    @Override protected String roleName() { return "Nurse"; }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tvOpen = findViewById(R.id.tvOpen);
        tvPatients = findViewById(R.id.tvPatients);
        tvCritical = findViewById(R.id.tvCritical);
        tvEmpty = findViewById(R.id.tvEmpty);

        taskAdapter = new CareTaskAdapter(new CareTaskAdapter.Actions() {
            @Override public void onStart(CareTask t) { setStatus(t, CareTask.IN_PROGRESS); }
            @Override public void onComplete(CareTask t) { setStatus(t, CareTask.COMPLETED); }
        });
        patientAdapter = new PatientAdapter(p -> {
            Intent i = new Intent(this, PatientRecordActivity.class);
            i.putExtra("patientId", p.id);
            i.putExtra("role", Nav.NURSE);
            startActivity(i);
        });

        rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(this));

        MaterialButtonToggleGroup tabs = findViewById(R.id.tabs);
        tabs.check(R.id.btnTabTasks);
        tabs.addOnButtonCheckedListener((g, id, checked) -> {
            if (!checked) return;
            showTasks = id == R.id.btnTabTasks;
            render();
        });
        render();
    }

    @Override
    protected void startListeners() {
        listen(db.collection("careTasks").whereEqualTo("hospitalId", me.hospitalId), (snap, e) -> {
            if (snap == null) { toastError(e); return; }
            tasks.clear();
            for (DocumentSnapshot d : snap.getDocuments()) {
                CareTask t = CareTask.from(d);
                if (uid.equals(t.nurseId)) tasks.add(t);   // addressed to me
            }
            render();
        });
        listen(db.collection("patients").whereEqualTo("hospitalId", me.hospitalId), (snap, e) -> {
            if (snap == null) { toastError(e); return; }
            patients.clear();
            for (DocumentSnapshot d : snap.getDocuments()) {
                PatientRecord p = PatientRecord.from(d);
                if (!"Discharged".equals(p.status)) patients.add(p);
            }
            render();
        });
    }

    private void setStatus(CareTask t, String status) {
        db.collection("careTasks").document(t.id)
                .update("status", status, "updatedAt", FieldValue.serverTimestamp())
                .addOnFailureListener(e -> Toast.makeText(this, "Update failed: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
    }

    private void render() {
        int open = 0;
        for (CareTask t : tasks) if (!CareTask.COMPLETED.equals(t.status)) open++;
        int critical = 0;
        for (PatientRecord p : patients) if ("Critical".equals(p.status)) critical++;
        tvOpen.setText(String.valueOf(open));
        tvPatients.setText(String.valueOf(patients.size()));
        tvCritical.setText(String.valueOf(critical));

        if (showTasks) {
            // open requests first (Requested, In Progress), completed ones at the bottom
            List<CareTask> list = new ArrayList<>(tasks);
            Collections.sort(list, (a, b) -> rank(a.status) - rank(b.status));
            if (rv.getAdapter() != taskAdapter) rv.setAdapter(taskAdapter);
            taskAdapter.submit(list);
            tvEmpty.setText("No doctors need you right now.");
            tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        } else {
            List<PatientRecord> list = new ArrayList<>(patients);
            Collections.sort(list, (a, b) -> PatientAdapter.priority(a.status) - PatientAdapter.priority(b.status));
            if (rv.getAdapter() != patientAdapter) rv.setAdapter(patientAdapter);
            patientAdapter.submit(list);
            tvEmpty.setText("No patients at your hospital yet.");
            tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private static int rank(String status) {
        if (CareTask.REQUESTED.equals(status)) return 0;
        if (CareTask.IN_PROGRESS.equals(status)) return 1;
        return 2;
    }
}
