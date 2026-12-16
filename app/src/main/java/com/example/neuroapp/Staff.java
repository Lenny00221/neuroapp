package com.example.neuroapp;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

/** A doctor or nurse profile (Firestore users/{uid}). */
public class Staff {
    public String uid = "", name = "", email = "", role = "", hospitalId = "", hospitalName = "",
            specialty = "", workDaysLabel = "", workStart = "", workEnd = "";
    public long fee;
    public boolean verified;
    public List<String> workDays = new ArrayList<>();

    public interface Callback { void onLoaded(Staff s); }

    @SuppressWarnings("unchecked")
    public static Staff from(DocumentSnapshot d) {
        Staff s = new Staff();
        s.uid = d.getId();
        s.name = str(d, "name");
        s.email = str(d, "email");
        s.role = str(d, "role");
        s.hospitalId = str(d, "hospitalId");
        s.hospitalName = str(d, "hospitalName");
        s.specialty = str(d, "specialty");
        s.workDaysLabel = str(d, "workDaysLabel");
        s.workStart = str(d, "workStart");
        s.workEnd = str(d, "workEnd");
        Long f = d.getLong("fee");
        s.fee = f == null ? 0 : f;
        Boolean v = d.getBoolean("verified");
        s.verified = v != null && v;
        Object w = d.get("workDays");
        if (w instanceof List) s.workDays = (List<String>) w;
        return s;
    }

    private static String str(DocumentSnapshot d, String k) {
        String v = d.getString(k);
        return v == null ? "" : v;
    }

    /** Loads users/{uid}; calls back with null if it could not be read. */
    public static void load(FirebaseFirestore db, String uid, Callback cb) {
        db.collection("users").document(uid).get()
                .addOnSuccessListener(d -> cb.onLoaded(d.exists() ? from(d) : null))
                .addOnFailureListener(e -> cb.onLoaded(null));
    }

    /** Staff may open hospital records only when an admin verified them AND gave them a hospital. */
    public boolean canAccessRecords() {
        return verified && !hospitalId.isEmpty();
    }

    public String label() {
        if (Nav.DOCTOR.equals(role)) return Nav.doctorLabel(name);
        if (Nav.NURSE.equals(role)) return Nav.nurseLabel(name);
        return name;
    }

    /** "Mon–Fri, 9:00 AM – 3:00 PM" */
    public String scheduleText() {
        if (workStart.isEmpty() || workEnd.isEmpty()) return "Hours not set";
        return workDaysLabel + ", " + Schedule.pretty12(workStart) + " – " + Schedule.pretty12(workEnd);
    }
}
