package com.example.neuroapp;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Full clinical record of one patient.
 *  Doctor mode: diagnosis, treatment/rehab notes, status, assign a nurse of the same hospital.
 *  Nurse mode : read-only diagnosis, log vitals (BP, temp, pulse) and nursing progress notes.
 * Both: visit history. Refuses to open a record that belongs to another hospital.
 */
public class PatientRecordActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private String uid, recordId;
    private boolean isDoctor;
    private Staff me;
    private PatientRecord rec;
    private boolean started, formFilled;
    private final List<ListenerRegistration> regs = new ArrayList<>();

    private TextView tvName, tvMeta, tvStatus, tvDoctor, tvDxRead, tvTxRead;
    private Spinner spStatus;
    private TextInputEditText etDiagnosis, etTreatment, etBp, etTemp, etPulse, etNursingNotes;
    private LinearLayout visitList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_patient_record);
        db = FirebaseFirestore.getInstance();
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }
        uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        recordId = getIntent().getStringExtra("patientId");
        isDoctor = Nav.DOCTOR.equals(getIntent().getStringExtra("role"));
        if (recordId == null || recordId.isEmpty()) {
            finish();
            return;
        }

        tvName = findViewById(R.id.tvName);
        tvMeta = findViewById(R.id.tvMeta);
        tvStatus = findViewById(R.id.tvStatus);
        tvDoctor = findViewById(R.id.tvDoctor);
        tvDxRead = findViewById(R.id.tvDxRead);
        tvTxRead = findViewById(R.id.tvTxRead);
        spStatus = findViewById(R.id.spStatus);
        etDiagnosis = findViewById(R.id.etDiagnosis);
        etTreatment = findViewById(R.id.etTreatment);
        etBp = findViewById(R.id.etBp);
        etTemp = findViewById(R.id.etTemp);
        etPulse = findViewById(R.id.etPulse);
        etNursingNotes = findViewById(R.id.etNursingNotes);
        visitList = findViewById(R.id.visitList);

        findViewById(R.id.layoutDoctor).setVisibility(isDoctor ? View.VISIBLE : View.GONE);
        findViewById(R.id.layoutNurse).setVisibility(isDoctor ? View.GONE : View.VISIBLE);
        spStatus.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, Nav.STATUSES));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSave).setOnClickListener(v -> { if (isDoctor) saveDoctor(); else saveNurse(); });
        findViewById(R.id.btnAssign).setOnClickListener(v -> assignNurse());
    }

    @Override
    protected void onStart() {
        super.onStart();
        started = true;
        Staff.load(db, uid, s -> {
            if (!started) return;
            String need = isDoctor ? Nav.DOCTOR : Nav.NURSE;
            if (s == null || !s.canAccessRecords() || !need.equals(s.role)) {
                toast("You are not allowed to open patient records");
                finish();
                return;
            }
            me = s;
            attach();
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        started = false;
        for (ListenerRegistration r : regs) r.remove();
        regs.clear();
    }

    private DocumentReference ref() {
        return db.collection("patients").document(recordId);
    }

    private void attach() {
        for (ListenerRegistration r : regs) r.remove();
        regs.clear();
        regs.add(ref().addSnapshotListener((d, e) -> {
            if (d == null || !d.exists()) {
                toast("Record not available");
                finish();
                return;
            }
            PatientRecord p = PatientRecord.from(d);
            if (!me.hospitalId.equals(p.hospitalId)) {   // strict facility isolation
                toast("This patient belongs to another hospital");
                finish();
                return;
            }
            rec = p;
            bind();
        }));
        regs.add(ref().collection("visits").orderBy("createdAt", Query.Direction.DESCENDING).limit(20)
                .addSnapshotListener((snap, e) -> {
                    if (snap == null) return;
                    visitList.removeAllViews();
                    if (snap.isEmpty()) addVisitRow("No visits recorded yet.", true);
                    for (DocumentSnapshot d : snap.getDocuments()) addVisitRow(visitText(d), false);
                }));
    }

    private void bind() {
        tvName.setText(rec.name);
        tvMeta.setText((rec.age > 0 ? rec.age + " yrs • " : "") + rec.condition);
        tvStatus.setText(rec.status);
        tvStatus.setBackgroundTintList(ColorStateList.valueOf(PatientAdapter.color(rec.status)));
        tvDoctor.setText(rec.assignedDoctorName.isEmpty() ? "No doctor assigned yet"
                : "Doctor: " + Nav.doctorLabel(rec.assignedDoctorName));
        tvDxRead.setText(rec.diagnosis.isEmpty() ? "Not yet recorded by the doctor" : rec.diagnosis);
        tvTxRead.setText(rec.treatment.isEmpty() ? "None recorded" : rec.treatment);

        if (!formFilled) {          // fill the inputs once so live updates never erase typing
            formFilled = true;
            for (int i = 0; i < Nav.STATUSES.length; i++)
                if (Nav.STATUSES[i].equals(rec.status)) spStatus.setSelection(i);
            etDiagnosis.setText(rec.diagnosis);
            etTreatment.setText(rec.treatment);
            etBp.setText(rec.vitalsBp);
            etTemp.setText(rec.vitalsTemp);
            etPulse.setText(rec.vitalsPulse);
            etNursingNotes.setText(rec.nursingNotes);
        }
    }

    private String visitText(DocumentSnapshot d) {
        StringBuilder sb = new StringBuilder();
        sb.append(Schedule.prettyDate(d.getString("date"))).append(" • ")
                .append(d.getString("type")).append(" • ").append(d.getString("by"));
        append(sb, "Diagnosis", d.getString("diagnosis"));
        append(sb, "Treatment", d.getString("treatment"));
        append(sb, "Vitals", d.getString("vitals"));
        append(sb, "Nursing notes", d.getString("notes"));
        append(sb, "Status", d.getString("status"));
        return sb.toString();
    }

    private void append(StringBuilder sb, String label, String v) {
        if (v != null && !v.isEmpty()) sb.append("\n").append(label).append(": ").append(v);
    }

    private void addVisitRow(String text, boolean muted) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(muted ? 0xFF5F7285 : 0xFF12263A);
        tv.setPadding(0, 10, 0, 10);
        visitList.addView(tv);
    }

    private void saveDoctor() {
        if (rec == null) return;
        String dx = text(etDiagnosis), tx = text(etTreatment);
        String status = spStatus.getSelectedItem().toString();

        Map<String, Object> upd = new HashMap<>();
        upd.put("diagnosis", dx);
        upd.put("treatment", tx);
        upd.put("status", status);
        upd.put("assignedDoctorId", uid);              // the doctor who updates the record owns it
        upd.put("assignedDoctorName", me.name);
        upd.put("lastSeenDate", Nav.today());
        upd.put("updatedAt", FieldValue.serverTimestamp());
        upd.put("updatedBy", me.label() + " (doctor)");

        Map<String, Object> visit = new HashMap<>();
        visit.put("type", "Doctor");
        visit.put("by", me.label());
        visit.put("date", Nav.today());
        visit.put("diagnosis", dx);
        visit.put("treatment", tx);
        visit.put("status", status);
        visit.put("createdAt", FieldValue.serverTimestamp());
        commit(upd, visit, "Record updated");
    }

    private void saveNurse() {
        if (rec == null) return;
        String bp = text(etBp), temp = text(etTemp), pulse = text(etPulse), notes = text(etNursingNotes);
        if (bp.isEmpty() && temp.isEmpty() && pulse.isEmpty() && notes.isEmpty()) {
            toast("Enter vitals or a nursing note");
            return;
        }
        List<String> parts = new ArrayList<>();
        if (!bp.isEmpty()) parts.add("BP " + bp);
        if (!temp.isEmpty()) parts.add("Temp " + temp);
        if (!pulse.isEmpty()) parts.add("Pulse " + pulse);
        String summary = android.text.TextUtils.join(" • ", parts);

        Map<String, Object> upd = new HashMap<>();
        upd.put("vitalsBp", bp);
        upd.put("vitalsTemp", temp);
        upd.put("vitalsPulse", pulse);
        upd.put("vitals", summary);
        upd.put("nursingNotes", notes);
        upd.put("vitalsDate", Nav.today());
        upd.put("updatedAt", FieldValue.serverTimestamp());
        upd.put("updatedBy", me.label() + " (nurse)");

        Map<String, Object> visit = new HashMap<>();
        visit.put("type", "Nursing");
        visit.put("by", me.label());
        visit.put("date", Nav.today());
        visit.put("vitals", summary);
        visit.put("notes", notes);
        visit.put("status", rec.status);
        visit.put("createdAt", FieldValue.serverTimestamp());
        commit(upd, visit, "Vitals and notes saved");
    }

    private void commit(Map<String, Object> update, Map<String, Object> visit, String okMessage) {
        WriteBatch b = db.batch();
        b.update(ref(), update);
        b.set(ref().collection("visits").document(), visit);
        b.commit()
                .addOnSuccessListener(x -> toast(okMessage))
                .addOnFailureListener(e -> toast("Save failed: " + e.getMessage()));
    }

    /** Doctor picks a nurse of the SAME hospital and writes a care instruction. */
    private void assignNurse() {
        if (rec == null) return;
        db.collection("users")
                .whereEqualTo("hospitalId", me.hospitalId)
                .whereEqualTo("role", Nav.NURSE)
                .whereEqualTo("verified", true)
                .get()
                .addOnSuccessListener(snap -> {
                    final List<Staff> nurses = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) nurses.add(Staff.from(d));
                    if (nurses.isEmpty()) {
                        toast("No verified nurses at your hospital yet");
                        return;
                    }
                    View v = getLayoutInflater().inflate(R.layout.dialog_assign_nurse, null);
                    Spinner sp = v.findViewById(R.id.spNurse);
                    TextInputEditText etInstr = v.findViewById(R.id.etInstruction);
                    String[] names = new String[nurses.size()];
                    for (int i = 0; i < names.length; i++) names[i] = nurses.get(i).label();
                    sp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));

                    new MaterialAlertDialogBuilder(this)
                            .setTitle("Request nurse for " + rec.name)
                            .setView(v)
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Send request", (d, w) -> {
                                String instr = etInstr.getText() == null ? "" : etInstr.getText().toString().trim();
                                if (instr.isEmpty()) {
                                    toast("Write a care instruction");
                                    return;
                                }
                                Staff n = nurses.get(sp.getSelectedItemPosition());
                                Map<String, Object> t = new HashMap<>();
                                t.put("hospitalId", me.hospitalId);
                                t.put("doctorId", uid);
                                t.put("doctorName", me.name);
                                t.put("nurseId", n.uid);
                                t.put("nurseName", n.name);
                                t.put("patientId", rec.id);
                                t.put("patientName", rec.name);
                                t.put("instruction", instr);
                                t.put("status", CareTask.REQUESTED);
                                t.put("createdAt", FieldValue.serverTimestamp());
                                db.collection("careTasks").add(t)
                                        .addOnSuccessListener(x -> toast("Request sent to " + n.label()))
                                        .addOnFailureListener(e -> toast("Failed: " + e.getMessage()));
                            })
                            .show();
                })
                .addOnFailureListener(e -> toast("Could not load nurses: " + e.getMessage()));
    }

    private String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private void toast(String m) {
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }
}
