package com.example.neuroapp;

import com.google.firebase.firestore.DocumentSnapshot;

/** A doctor's request for a nurse's help (Firestore "careTasks" collection). */
public class CareTask {
    public static final String REQUESTED = "Requested", IN_PROGRESS = "In Progress", COMPLETED = "Completed";

    public String id = "", hospitalId = "", doctorId = "", doctorName = "", nurseId = "", nurseName = "",
            patientId = "", patientName = "", instruction = "", status = REQUESTED;

    public static CareTask from(DocumentSnapshot d) {
        CareTask t = new CareTask();
        t.id = d.getId();
        t.hospitalId = s(d, "hospitalId");
        t.doctorId = s(d, "doctorId");
        t.doctorName = s(d, "doctorName");
        t.nurseId = s(d, "nurseId");
        t.nurseName = s(d, "nurseName");
        t.patientId = s(d, "patientId");
        t.patientName = s(d, "patientName");
        t.instruction = s(d, "instruction");
        t.status = s(d, "status").isEmpty() ? REQUESTED : s(d, "status");
        return t;
    }

    private static String s(DocumentSnapshot d, String k) {
        String v = d.getString(k);
        return v == null ? "" : v;
    }
}
