package com.example.neuroapp;

import com.google.firebase.firestore.DocumentSnapshot;

/** One patient's clinical record at one hospital (Firestore "patients" collection). */
public class PatientRecord {
    public String id = "", name = "", condition = "", status = "Waiting", diagnosis = "", treatment = "",
            vitals = "", vitalsBp = "", vitalsTemp = "", vitalsPulse = "", nursingNotes = "",
            hospitalId = "", hospitalName = "", assignedDoctorId = "", assignedDoctorName = "",
            patientUid = "", lastSeenDate = "", vitalsDate = "";
    public int age;

    public static PatientRecord from(DocumentSnapshot d) {
        PatientRecord p = new PatientRecord();
        p.id = d.getId();
        p.name = s(d, "name");
        p.condition = s(d, "condition");
        p.status = s(d, "status").isEmpty() ? "Waiting" : s(d, "status");
        p.diagnosis = s(d, "diagnosis");
        p.treatment = s(d, "treatment");
        p.vitals = s(d, "vitals");
        p.vitalsBp = s(d, "vitalsBp");
        p.vitalsTemp = s(d, "vitalsTemp");
        p.vitalsPulse = s(d, "vitalsPulse");
        p.nursingNotes = s(d, "nursingNotes");
        p.hospitalId = s(d, "hospitalId");
        p.hospitalName = s(d, "hospitalName");
        p.assignedDoctorId = s(d, "assignedDoctorId");
        p.assignedDoctorName = s(d, "assignedDoctorName");
        p.patientUid = s(d, "patientUid");
        p.lastSeenDate = s(d, "lastSeenDate");
        p.vitalsDate = s(d, "vitalsDate");
        Long a = d.getLong("age");
        p.age = a == null ? 0 : a.intValue();
        return p;
    }

    private static String s(DocumentSnapshot d, String k) {
        String v = d.getString(k);
        return v == null ? "" : v;
    }
}
