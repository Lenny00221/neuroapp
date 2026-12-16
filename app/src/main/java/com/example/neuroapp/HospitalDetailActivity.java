package com.example.neuroapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Facility details (static address info), affiliated doctors with Book Appointment, and ratings. */
public class HospitalDetailActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private DocumentReference hospitalRef;
    private Hospital hospital;
    private String condition = "", problem = "";
    private RatingBar ratingBar;
    private TextInputEditText etComment;
    private LinearLayout feedbackList, doctorList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hospital_detail);

        String id = getIntent().getStringExtra("hospitalId");
        String c = getIntent().getStringExtra("condition");
        String p = getIntent().getStringExtra("problem");
        condition = c == null ? "" : c;
        problem = p == null ? "" : p;
        if (id == null) {
            finish();
            return;
        }
        db = FirebaseFirestore.getInstance();
        hospitalRef = db.collection("hospitals").document(id);

        ratingBar = findViewById(R.id.ratingBar);
        etComment = findViewById(R.id.etComment);
        feedbackList = findViewById(R.id.feedbackList);
        doctorList = findViewById(R.id.doctorList);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSubmit).setOnClickListener(v -> submitFeedback());
        findViewById(R.id.btnCall).setOnClickListener(v -> {
            if (hospital != null && !hospital.phone.isEmpty())
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + hospital.phone)));
        });

        loadHospital();
        loadDoctors(id);
        loadFeedback();
    }

    private void loadHospital() {
        hospitalRef.get().addOnSuccessListener(d -> {
            if (!d.exists()) {
                finish();
                return;
            }
            hospital = Hospital.from(d);
            ((TextView) findViewById(R.id.tvName)).setText(hospital.name);
            TextView tvV = findViewById(R.id.tvVerified);
            tvV.setText(hospital.verified ? "Verified provider" : "Not yet verified: confirm details by phone");
            tvV.setTextColor(hospital.verified ? 0xFF2E7D32 : 0xFFEF6C00);

            // Facility Location Details (static, structured)
            ((TextView) findViewById(R.id.tvLocName)).setText("Hospital: " + hospital.name);
            ((TextView) findViewById(R.id.tvLocArea)).setText("Neighborhood / area: " + hospital.neighborhood);
            ((TextView) findViewById(R.id.tvLocAddress)).setText("Street address: " + hospital.address);
            TextView lm = findViewById(R.id.tvLocLandmarks);
            lm.setText("Landmarks: " + hospital.landmarks);
            lm.setVisibility(hospital.landmarks.isEmpty() ? View.GONE : View.VISIBLE);
            ((TextView) findViewById(R.id.tvLocHours)).setText("Opening hours: " + hospital.hours);
            ((TextView) findViewById(R.id.tvPhone)).setText("Phone: " + hospital.phone);

            ((TextView) findViewById(R.id.tvSpecs)).setText("Treats: " + TextUtils.join(" · ", hospital.conditions));
            ((TextView) findViewById(R.id.tvFeeRange)).setText("Consultation fees: " + hospital.feeRangeText());
            ((TextView) findViewById(R.id.tvRating)).setText(hospital.ratingCount == 0 ? "No ratings yet"
                    : String.format(Locale.US, "★ %.1f from %d reviews", hospital.ratingAvg, hospital.ratingCount));
        }).addOnFailureListener(e -> Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
    }

    /** Verified doctors affiliated with THIS hospital only. */
    private void loadDoctors(String hospitalId) {
        db.collection("users")
                .whereEqualTo("hospitalId", hospitalId)
                .whereEqualTo("role", Nav.DOCTOR)
                .whereEqualTo("verified", true)
                .get()
                .addOnSuccessListener(snap -> {
                    doctorList.removeAllViews();
                    List<Staff> docs = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) docs.add(Staff.from(d));
                    Collections.sort(docs, (a, b) -> a.name.compareToIgnoreCase(b.name));
                    if (docs.isEmpty()) {
                        addMuted(doctorList, "No verified doctors at this hospital yet.");
                        return;
                    }
                    for (Staff s : docs) {
                        View row = LayoutInflater.from(this).inflate(R.layout.item_staff, doctorList, false);
                        StaffAdapter.bind(row, s, false, v -> openBooking(s));
                        doctorList.addView(row);
                    }
                })
                .addOnFailureListener(e -> addMuted(doctorList, "Could not load doctors: " + e.getMessage()));
    }

    private void openBooking(Staff doctor) {
        Intent i = new Intent(this, BookAppointmentActivity.class);
        i.putExtra("hospitalId", doctor.hospitalId);
        i.putExtra("hospitalName", doctor.hospitalName);
        i.putExtra("doctorId", doctor.uid);
        i.putExtra("condition", condition);
        i.putExtra("problem", problem);
        startActivity(i);
    }

    private void loadFeedback() {
        hospitalRef.collection("feedback").orderBy("createdAt", Query.Direction.DESCENDING).limit(5).get()
                .addOnSuccessListener(snap -> {
                    feedbackList.removeAllViews();
                    if (snap.isEmpty()) addMuted(feedbackList, "No feedback yet. Be the first.");
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        Long r = d.getLong("rating");
                        TextView tv = new TextView(this);
                        tv.setText("★ " + (r == null ? 0 : r) + "  " + d.getString("userName")
                                + "\n" + d.getString("comment"));
                        tv.setTextColor(0xFF12263A);
                        tv.setPadding(0, 10, 0, 10);
                        feedbackList.addView(tv);
                    }
                });
    }

    private void addMuted(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(0xFF5F7285);
        tv.setPadding(0, 10, 0, 10);
        tv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        parent.addView(tv);
    }

    /** Saves the review AND updates the hospital's average rating in one safe transaction. */
    private void submitFeedback() {
        final int stars = (int) ratingBar.getRating();
        if (stars == 0) {
            Toast.makeText(this, "Pick a star rating first", Toast.LENGTH_SHORT).show();
            return;
        }
        final String comment = etComment.getText() == null ? "" : etComment.getText().toString().trim();
        final String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        final String userName = Nav.displayName(FirebaseAuth.getInstance().getCurrentUser());
        final DocumentReference fRef = hospitalRef.collection("feedback").document();

        db.runTransaction(tr -> {
            DocumentSnapshot s = tr.get(hospitalRef);
            Double avg = s.getDouble("ratingAvg");
            Long cnt = s.getLong("ratingCount");
            double a = avg == null ? 0 : avg;
            long n = cnt == null ? 0 : cnt;
            tr.update(hospitalRef, "ratingAvg", (a * n + stars) / (n + 1), "ratingCount", n + 1);
            Map<String, Object> f = new HashMap<>();
            f.put("userId", uid);
            f.put("userName", userName);
            f.put("rating", (long) stars);
            f.put("comment", comment);
            f.put("createdAt", FieldValue.serverTimestamp());
            tr.set(fRef, f);
            return null;
        }).addOnSuccessListener(x -> {
            Toast.makeText(this, "Thank you for your feedback", Toast.LENGTH_SHORT).show();
            ratingBar.setRating(0);
            etComment.setText("");
            loadHospital();
            loadFeedback();
        }).addOnFailureListener(e ->
                Toast.makeText(this, "Could not submit: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }
}
