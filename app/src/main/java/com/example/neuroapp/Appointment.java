package com.example.neuroapp;

import com.google.firebase.firestore.DocumentSnapshot;

/** A booked consultation (Firestore "appointments" collection). */
public class Appointment {
    public String id = "", patientId = "", patientName = "", patientRecordId = "", doctorId = "",
            doctorName = "", hospitalId = "", hospitalName = "", date = "", timeSlot = "",
            problem = "", status = "Scheduled";
    public long fee;

    public static Appointment from(DocumentSnapshot d) {
        Appointment a = new Appointment();
        a.id = d.getId();
        a.patientId = s(d, "patientId");
        a.patientName = s(d, "patientName");
        a.patientRecordId = s(d, "patientRecordId");
        a.doctorId = s(d, "doctorId");
        a.doctorName = s(d, "doctorName");
        a.hospitalId = s(d, "hospitalId");
        a.hospitalName = s(d, "hospitalName");
        a.date = s(d, "date");
        a.timeSlot = s(d, "timeSlot");
        a.problem = s(d, "problem");
        a.status = s(d, "status").isEmpty() ? "Scheduled" : s(d, "status");
        Long f = d.getLong("fee");
        a.fee = f == null ? 0 : f;
        return a;
    }

    private static String s(DocumentSnapshot d, String k) {
        String v = d.getString(k);
        return v == null ? "" : v;
    }

    public String whenText() {
        return Schedule.prettyDate(date) + " • " + Schedule.pretty12(timeSlot);
    }

    /** Deterministic id of the bookedSlots document; its existence means "slot taken". */
    public static String slotId(String doctorId, String date, String time) {
        return doctorId + "_" + date + "_" + time.replace(":", "");
    }

    public String slotId() {
        return slotId(doctorId, date, timeSlot);
    }

    /** Sort key: date then time. */
    public String sortKey() {
        return date + " " + timeSlot;
    }
}
