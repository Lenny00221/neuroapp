package com.example.neuroapp;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Appointment booking: hospital + doctor summary, date and time slots from the doctor's schedule,
 * fee breakdown, problem summary and "Confirm Booking".
 *
 * Writes (in ONE transaction, so two patients cannot take the same slot):
 *  - bookedSlots/{doctorId_date_time}   marks the slot as taken
 *  - appointments/{auto}                status "Scheduled" + hospitalId, doctorId, patientId
 *  - patients/{patientUid_hospitalId}   the patient's record at this hospital (only if missing)
 */
public class BookAppointmentActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private Staff doctor;
    private String hospitalId, hospitalName, condition = "";
    private String selectedDate, selectedSlot;

    private ChipGroup chipDates, chipSlots;
    private TextView tvHospital, tvDoctor, tvSchedule, tvFee, tvTotal, tvSlotsHint;
    private TextInputEditText etProblem;
    private MaterialButton btnConfirm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book_appointment);
        db = FirebaseFirestore.getInstance();

        hospitalId = getIntent().getStringExtra("hospitalId");
        hospitalName = getIntent().getStringExtra("hospitalName");
        String doctorId = getIntent().getStringExtra("doctorId");
        String c = getIntent().getStringExtra("condition");
        condition = c == null ? "" : c;
        String problem = getIntent().getStringExtra("problem");

        tvHospital = findViewById(R.id.tvHospital);
        tvDoctor = findViewById(R.id.tvDoctor);
        tvSchedule = findViewById(R.id.tvSchedule);
        tvFee = findViewById(R.id.tvFee);
        tvTotal = findViewById(R.id.tvTotal);
        tvSlotsHint = findViewById(R.id.tvSlotsHint);
        chipDates = findViewById(R.id.chipDates);
        chipSlots = findViewById(R.id.chipSlots);
        etProblem = findViewById(R.id.etProblem);
        btnConfirm = findViewById(R.id.btnConfirm);

        if (problem != null) etProblem.setText(problem);
        tvHospital.setText("Hospital: " + (hospitalName == null ? "" : hospitalName));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnConfirm.setOnClickListener(v -> confirm());
        btnConfirm.setEnabled(false);

        if (doctorId == null || hospitalId == null) {
            finish();
            return;
        }
        Staff.load(db, doctorId, d -> {
            // The doctor must really belong to the hospital the patient picked, and be verified.
            if (d == null || !d.verified || !hospitalId.equals(d.hospitalId)) {
                Toast.makeText(this, "This doctor is not available at that hospital", Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            doctor = d;
            tvDoctor.setText("Doctor: " + d.label() + (d.specialty.isEmpty() ? "" : " (" + d.specialty + ")"));
            tvSchedule.setText("Working hours: " + d.scheduleText());
            tvFee.setText(Nav.kes(d.fee));
            tvTotal.setText(Nav.kes(d.fee));
            buildDateChips();
        });
    }

    private Chip newChip(ChipGroup parent, String text, String tag) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_choice, parent, false);
        chip.setId(View.generateViewId());
        chip.setText(text);
        chip.setTag(tag);
        return chip;
    }

    private void buildDateChips() {
        List<String> dates = Schedule.upcomingDates(doctor.workDays, doctor.workStart, doctor.workEnd, 10);
        chipDates.removeAllViews();
        if (dates.isEmpty()) {
            tvSlotsHint.setText("This doctor has no bookable dates right now.");
            return;
        }
        chipDates.setOnCheckedStateChangeListener((g, ids) -> {
            if (ids.isEmpty()) {
                selectedDate = null;
                chipSlots.removeAllViews();
                return;
            }
            Chip chip = g.findViewById(ids.get(0));
            selectedDate = String.valueOf(chip.getTag());
            loadSlots();
        });
        Chip first = null;
        for (String d : dates) {
            Chip chip = newChip(chipDates, Schedule.prettyDate(d), d);
            chipDates.addView(chip);
            if (first == null) first = chip;
        }
        chipDates.check(first.getId());
    }

    /** Builds the slot chips for the chosen date; slots already booked are disabled. */
    private void loadSlots() {
        final String date = selectedDate;
        selectedSlot = null;
        btnConfirm.setEnabled(false);
        chipSlots.removeAllViews();
        tvSlotsHint.setText("Loading available times...");
        db.collection("bookedSlots")
                .whereEqualTo("doctorId", doctor.uid)
                .whereEqualTo("date", date)
                .get()
                .addOnSuccessListener(snap -> {
                    if (!date.equals(selectedDate)) return; // user already picked another date
                    Set<String> taken = new HashSet<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        String t = d.getString("time");
                        if (t != null) taken.add(t);
                    }
                    List<String> slots = Schedule.slots(doctor.workStart, doctor.workEnd, date);
                    chipSlots.removeAllViews();
                    chipSlots.setOnCheckedStateChangeListener((g, ids) -> {
                        if (ids.isEmpty()) {
                            selectedSlot = null;
                        } else {
                            Chip chip = g.findViewById(ids.get(0));
                            selectedSlot = String.valueOf(chip.getTag());
                        }
                        btnConfirm.setEnabled(selectedSlot != null);
                    });
                    int free = 0;
                    for (String s : slots) {
                        boolean isTaken = taken.contains(s);
                        Chip chip = newChip(chipSlots, Schedule.pretty12(s) + (isTaken ? " (booked)" : ""), s);
                        chip.setEnabled(!isTaken);
                        if (!isTaken) free++;
                        chipSlots.addView(chip);
                    }
                    tvSlotsHint.setText(free == 0 ? "No free times on this date. Try another day."
                            : "Select a time (30-minute consultations)");
                })
                .addOnFailureListener(e -> tvSlotsHint.setText("Could not load times: " + e.getMessage()));
    }

    private void confirm() {
        final String problem = etProblem.getText() == null ? "" : etProblem.getText().toString().trim();
        if (selectedDate == null || selectedSlot == null) {
            Toast.makeText(this, "Pick a date and a time", Toast.LENGTH_SHORT).show();
            return;
        }
        if (problem.isEmpty()) {
            Toast.makeText(this, "Briefly describe the problem or symptoms", Toast.LENGTH_SHORT).show();
            return;
        }
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u == null) return;

        final String uid = u.getUid(), patientName = Nav.displayName(u);
        final String date = selectedDate, time = selectedSlot;
        final String recordId = uid + "_" + hospitalId;
        final DocumentReference slotRef = db.collection("bookedSlots")
                .document(Appointment.slotId(doctor.uid, date, time));
        final DocumentReference apptRef = db.collection("appointments").document();
        final DocumentReference recordRef = db.collection("patients").document(recordId);
        final String recordCondition = condition.isEmpty()
                ? (problem.length() > 60 ? problem.substring(0, 60) : problem) : condition;

        btnConfirm.setEnabled(false);
        db.runTransaction(tr -> {
            // all reads first, then writes
            if (tr.get(slotRef).exists()) return false;           // someone else took the slot
            boolean hasRecord = tr.get(recordRef).exists();

            Map<String, Object> slot = new HashMap<>();
            slot.put("doctorId", doctor.uid);
            slot.put("hospitalId", hospitalId);
            slot.put("date", date);
            slot.put("time", time);
            slot.put("bookedBy", uid);
            tr.set(slotRef, slot);

            Map<String, Object> a = new HashMap<>();
            a.put("patientId", uid);
            a.put("patientName", patientName);
            a.put("patientRecordId", recordId);
            a.put("doctorId", doctor.uid);
            a.put("doctorName", doctor.name);
            a.put("hospitalId", hospitalId);
            a.put("hospitalName", hospitalName);
            a.put("date", date);
            a.put("timeSlot", time);
            a.put("problem", problem);
            a.put("condition", condition);
            a.put("fee", doctor.fee);
            a.put("status", "Scheduled");
            a.put("createdAt", FieldValue.serverTimestamp());
            tr.set(apptRef, a);

            if (!hasRecord) {
                Map<String, Object> r = new HashMap<>();
                r.put("name", patientName);
                r.put("age", 0L);
                r.put("condition", recordCondition);
                r.put("status", "Waiting");
                r.put("diagnosis", "");
                r.put("treatment", "");
                r.put("vitals", "");
                r.put("nursingNotes", "");
                r.put("hospitalId", hospitalId);
                r.put("hospitalName", hospitalName);
                r.put("assignedDoctorId", doctor.uid);
                r.put("assignedDoctorName", doctor.name);
                r.put("patientUid", uid);
                r.put("lastSeenDate", "");
                r.put("vitalsDate", "");
                r.put("createdAt", FieldValue.serverTimestamp());
                tr.set(recordRef, r);
            }
            return true;
        }).addOnSuccessListener(ok -> {
            if (Boolean.TRUE.equals(ok)) {
                Toast.makeText(this, "Appointment booked for " + Schedule.prettyDate(date) + " at "
                        + Schedule.pretty12(time), Toast.LENGTH_LONG).show();
                finish();
            } else {
                Toast.makeText(this, "That time was just taken. Please choose another.", Toast.LENGTH_LONG).show();
                loadSlots();
            }
        }).addOnFailureListener(e -> {
            btnConfirm.setEnabled(true);
            Toast.makeText(this, "Booking failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        });
    }
}
