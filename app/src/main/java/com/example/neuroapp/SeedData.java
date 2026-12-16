package com.example.neuroapp;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Writes SAMPLE hospitals, doctors, nurses, patient records, appointments and care tasks.
 * Names are real Nairobi facilities but addresses, landmarks, phones and fees are PLACEHOLDERS:
 * replace with verified data. Document ids are fixed, so running it again resets the sample docs.
 *
 * Seeded doctors/nurses are Firestore profiles only (no Firebase Auth login). To test the staff
 * dashboards, register a real Doctor/Nurse account, pick a hospital, then verify it as Admin.
 * Admin must run this (security rules only let admins write these collections).
 */
public class SeedData {

    private static final String KNH = "knh", AKUH = "akuh", NBI = "nbi", SPINAL = "spinal", NEURO = "neurocl";
    private static final String STROKE = "Stroke", SCI = "Spinal Cord Injury",
            TBI = "Traumatic Brain Injury", PNI = "Peripheral Nerve Injury";

    private static final Map<String, String> HOSPITAL_NAMES = new HashMap<>();

    public static Task<Void> run(FirebaseFirestore db) {
        WriteBatch b = db.batch();

        // ---- hospitals: id, name, type, area, street address, landmarks, hours, phone, feeMin, feeMax, verified, rating, count, conditions
        hospital(b, db, KNH, "Kenyatta National Hospital", "National Referral Hospital", "Upper Hill",
                "Hospital Road, Upper Hill", "Near the Upper Hill / Ngong Road junction", "Mon–Fri 8:00 AM – 5:00 PM",
                "+254 700 000 001", 2500, 6000, true, 4.2, 18, STROKE, SCI, TBI, PNI);
        hospital(b, db, AKUH, "Aga Khan University Hospital", "Private Teaching Hospital", "Parklands",
                "3rd Parklands Avenue, Parklands", "Close to the Limuru Road / 3rd Parklands junction",
                "Mon–Sat 8:00 AM – 6:00 PM", "+254 700 000 002", 4000, 9000, true, 4.6, 25, STROKE, TBI, PNI);
        hospital(b, db, NBI, "The Nairobi Hospital", "Private Hospital", "Hurlingham",
                "Argwings Kodhek Road, Hurlingham", "Next to Nairobi Women's Hospital area (sample)",
                "Mon–Fri 7:00 AM – 7:00 PM", "+254 700 000 003", 3500, 8000, true, 4.0, 12, STROKE, SCI);
        hospital(b, db, SPINAL, "Community Spinal Injury Rehab Centre (sample)", "Rehab Centre", "Westlands",
                "Waiyaki Way, Westlands", "Behind the Westlands roundabout (sample)", "Mon–Fri 9:00 AM – 4:00 PM",
                "+254 700 000 004", 1500, 3000, false, 0.0, 0, SCI, PNI);
        hospital(b, db, NEURO, "Neuro Therapy Clinic (sample)", "Private Clinic", "Kilimani",
                "Ngong Road, Kilimani", "Opposite Yaya Centre (sample)", "Mon–Sat 8:00 AM – 5:00 PM",
                "+254 700 000 005", 2000, 4000, true, 3.8, 4, STROKE, TBI);

        // ---- doctors: uid, name, hospital, specialty, fee, days, start, end, verified
        doctor(b, db, "seed_doc_lenny", "Lenny", KNH, "Neurologist", 3500, "Mon–Fri", "09:00", "15:00", true);
        doctor(b, db, "seed_doc_wanjiku", "Wanjiku Mwangi", KNH, "Rehabilitation Physician", 3000, "Mon–Sat", "08:00", "14:00", true);
        doctor(b, db, "seed_doc_omondi", "Omondi Otieno", AKUH, "Neurosurgeon", 6500, "Tue–Sat", "10:00", "16:00", true);
        doctor(b, db, "seed_doc_amina", "Amina Hassan", AKUH, "Neurologist", 5000, "Mon–Fri", "09:00", "17:00", true);
        doctor(b, db, "seed_doc_kiprop", "Kiprop Rotich", NBI, "Neurologist", 4500, "Mon–Fri", "08:00", "14:00", true);
        doctor(b, db, "seed_doc_faith", "Faith Chebet", NEURO, "Neurologist", 2500, "Mon, Wed, Fri", "09:00", "13:00", true);
        doctor(b, db, "seed_doc_brian", "Brian Mutiso", SPINAL, "Physiatrist", 2000, "Mon–Fri", "09:00", "16:00", false);

        // ---- nurses: uid, name, hospital, verified
        nurse(b, db, "seed_nurse_lenny", "Lenny", KNH, true);
        nurse(b, db, "seed_nurse_joyce", "Joyce Wambui", KNH, true);
        nurse(b, db, "seed_nurse_mercy", "Mercy Atieno", AKUH, true);
        nurse(b, db, "seed_nurse_daniel", "Daniel Kiplagat", NBI, true);
        nurse(b, db, "seed_nurse_esther", "Esther Nduta", SPINAL, false);

        // ---- patient records: id, name, age, condition, status, hospital, doctor id/name, diagnosis, treatment, vitals
        patient(b, db, "p1", "Amina Wanjiru", 62, STROKE, "Waiting", KNH, "seed_doc_lenny", "Lenny", "", "", "");
        patient(b, db, "p2", "John Otieno", 45, SCI, "In Treatment", KNH, "seed_doc_wanjiku", "Wanjiku Mwangi",
                "T10 incomplete spinal cord injury", "Mobility training 5x/week, bladder care", "BP 118/76 • Temp 36.7 • Pulse 72");
        patient(b, db, "p3", "Grace Mutua", 71, STROKE, "Critical", KNH, "seed_doc_lenny", "Lenny",
                "Ischaemic stroke, left MCA territory", "Neuro obs, antiplatelet therapy, swallow assessment", "BP 164/96 • Temp 37.4 • Pulse 98");
        patient(b, db, "p9", "Hannah Wafula", 54, PNI, "Discharged", KNH, "seed_doc_lenny", "Lenny",
                "Ulnar nerve entrapment", "Splinting and hand therapy completed", "");
        patient(b, db, "p4", "Peter Kamau", 33, PNI, "Stable", AKUH, "seed_doc_amina", "Amina Hassan",
                "Median nerve injury (post-surgical)", "Grip strengthening programme", "BP 122/80 • Temp 36.6 • Pulse 70");
        patient(b, db, "p5", "Faith Njeri", 28, TBI, "In Treatment", AKUH, "seed_doc_omondi", "Omondi Otieno",
                "Moderate traumatic brain injury", "Speech therapy, cognitive rehab", "");
        patient(b, db, "p6", "Samuel Kiptoo", 58, STROKE, "Waiting", NBI, "seed_doc_kiprop", "Kiprop Rotich", "", "", "");
        patient(b, db, "p7", "Mary Achieng", 40, SCI, "Stable", NBI, "seed_doc_kiprop", "Kiprop Rotich",
                "L1 spinal cord injury", "Wheelchair training complete", "BP 120/78 • Temp 36.5 • Pulse 68");
        patient(b, db, "p8", "David Mwangi", 66, STROKE, "In Treatment", NBI, "seed_doc_kiprop", "Kiprop Rotich",
                "Right hemispheric stroke", "Balance exercises, day 5", "");

        // ---- visit history for two patients
        visit(b, db, "p2", "v1", "Doctor", "Dr. Wanjiku Mwangi", daysAgo(14), "T10 incomplete spinal cord injury",
                "Start mobility training", "", "", "In Treatment");
        visit(b, db, "p2", "v2", "Nursing", "Nurse Joyce Wambui", daysAgo(3), "", "", "BP 118/76 • Temp 36.7 • Pulse 72",
                "Tolerated physio well", "In Treatment");
        visit(b, db, "p3", "v1", "Doctor", "Dr. Lenny", daysAgo(2), "Ischaemic stroke, left MCA territory",
                "Neuro obs, antiplatelet therapy", "", "", "Critical");

        // ---- appointments for Dr. Lenny and Dr. Amina on their next working dates
        seedAppointments(b, db, "seed_doc_lenny", "Lenny", KNH, "Mon–Fri", "09:00", "15:00", 3500,
                new String[][]{{"p1", "Amina Wanjiru", "Weakness on my right side"},
                        {"p3", "Grace Mutua", "Follow-up after stroke"}});
        seedAppointments(b, db, "seed_doc_amina", "Amina Hassan", AKUH, "Mon–Fri", "09:00", "17:00", 5000,
                new String[][]{{"p4", "Peter Kamau", "Numbness in the hand"}});

        // ---- care tasks (doctor -> nurse, same hospital)
        task(b, db, "t1", KNH, "seed_doc_lenny", "Lenny", "seed_nurse_lenny", "Lenny", "p3", "Grace Mutua",
                "Monitor vitals every 4 hrs", "Requested");
        task(b, db, "t2", KNH, "seed_doc_wanjiku", "Wanjiku Mwangi", "seed_nurse_joyce", "Joyce Wambui", "p2", "John Otieno",
                "Prep for physio assessment", "In Progress");

        return b.commit();
    }

    private static String daysAgo(int n) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.add(java.util.Calendar.DAY_OF_MONTH, -n);
        return new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(c.getTime());
    }

    private static void hospital(WriteBatch b, FirebaseFirestore db, String id, String name, String type,
                                 String area, String address, String landmarks, String hours, String phone,
                                 long feeMin, long feeMax, boolean verified, double avg, long count,
                                 String... conditions) {
        HOSPITAL_NAMES.put(id, name);
        Map<String, Object> m = new HashMap<>();
        m.put("name", name); m.put("type", type); m.put("neighborhood", area); m.put("address", address);
        m.put("landmarks", landmarks); m.put("hours", hours); m.put("phone", phone);
        m.put("feeMin", feeMin); m.put("feeMax", feeMax); m.put("verified", verified);
        m.put("ratingAvg", avg); m.put("ratingCount", count);
        m.put("conditions", Arrays.asList(conditions));
        b.set(db.collection("hospitals").document(id), m);
    }

    private static void doctor(WriteBatch b, FirebaseFirestore db, String uid, String name, String hospitalId,
                               String specialty, long fee, String daysLabel, String start, String end,
                               boolean verified) {
        Map<String, Object> m = staffBase(name, "doctor", uid, hospitalId, verified);
        m.put("specialty", specialty); m.put("fee", fee);
        m.put("workDaysLabel", daysLabel); m.put("workDays", Schedule.daysFor(daysLabel));
        m.put("workStart", start); m.put("workEnd", end);
        b.set(db.collection("users").document(uid), m);
    }

    private static void nurse(WriteBatch b, FirebaseFirestore db, String uid, String name, String hospitalId,
                              boolean verified) {
        b.set(db.collection("users").document(uid), staffBase(name, "nurse", uid, hospitalId, verified));
    }

    private static Map<String, Object> staffBase(String name, String role, String uid, String hospitalId,
                                                 boolean verified) {
        Map<String, Object> m = new HashMap<>();
        m.put("name", name); m.put("role", role); m.put("email", uid + "@neurocare.sample");
        m.put("hospitalId", hospitalId); m.put("hospitalName", HOSPITAL_NAMES.get(hospitalId));
        m.put("verified", verified); m.put("createdAt", FieldValue.serverTimestamp());
        return m;
    }

    private static void patient(WriteBatch b, FirebaseFirestore db, String id, String name, long age, String cond,
                                String status, String hospitalId, String doctorId, String doctorName,
                                String diagnosis, String treatment, String vitals) {
        Map<String, Object> m = new HashMap<>();
        m.put("name", name); m.put("age", age); m.put("condition", cond); m.put("status", status);
        m.put("hospitalId", hospitalId); m.put("hospitalName", HOSPITAL_NAMES.get(hospitalId));
        m.put("assignedDoctorId", doctorId); m.put("assignedDoctorName", doctorName);
        m.put("diagnosis", diagnosis); m.put("treatment", treatment);
        m.put("vitals", vitals); m.put("vitalsBp", ""); m.put("vitalsTemp", ""); m.put("vitalsPulse", "");
        m.put("nursingNotes", ""); m.put("patientUid", ""); m.put("lastSeenDate", ""); m.put("vitalsDate", "");
        b.set(db.collection("patients").document(id), m);
    }

    private static void visit(WriteBatch b, FirebaseFirestore db, String patientId, String id, String type,
                              String by, String date, String diagnosis, String treatment, String vitals,
                              String notes, String status) {
        Map<String, Object> m = new HashMap<>();
        m.put("type", type); m.put("by", by); m.put("date", date); m.put("diagnosis", diagnosis);
        m.put("treatment", treatment); m.put("vitals", vitals); m.put("notes", notes); m.put("status", status);
        m.put("createdAt", FieldValue.serverTimestamp());
        b.set(db.collection("patients").document(patientId).collection("visits").document(id), m);
    }

    private static void seedAppointments(WriteBatch b, FirebaseFirestore db, String doctorId, String doctorName,
                                         String hospitalId, String daysLabel, String start, String end, long fee,
                                         String[][] patients) {
        List<String> dates = Schedule.upcomingDates(Schedule.daysFor(daysLabel), start, end, 3);
        if (dates.isEmpty()) return;
        for (int i = 0; i < patients.length; i++) {
            String date = dates.get(i % dates.size());
            List<String> daySlots = Schedule.slots(start, end, date);
            String time = daySlots.get(Math.min(i, daySlots.size() - 1));
            String apptId = "seed_appt_" + doctorId + "_" + i;

            Map<String, Object> a = new HashMap<>();
            a.put("patientId", "seed_patient_" + patients[i][0]);
            a.put("patientName", patients[i][1]);
            a.put("patientRecordId", patients[i][0]);
            a.put("doctorId", doctorId); a.put("doctorName", doctorName);
            a.put("hospitalId", hospitalId); a.put("hospitalName", HOSPITAL_NAMES.get(hospitalId));
            a.put("date", date); a.put("timeSlot", time); a.put("problem", patients[i][2]);
            a.put("condition", ""); a.put("fee", fee); a.put("status", "Scheduled");
            a.put("createdAt", FieldValue.serverTimestamp());
            b.set(db.collection("appointments").document(apptId), a);

            Map<String, Object> s = new HashMap<>();
            s.put("doctorId", doctorId); s.put("hospitalId", hospitalId); s.put("date", date);
            s.put("time", time); s.put("bookedBy", "seed");
            b.set(db.collection("bookedSlots").document(Appointment.slotId(doctorId, date, time)), s);
        }
    }

    private static void task(WriteBatch b, FirebaseFirestore db, String id, String hospitalId, String doctorId,
                             String doctorName, String nurseId, String nurseName, String patientId,
                             String patientName, String instruction, String status) {
        Map<String, Object> m = new HashMap<>();
        m.put("hospitalId", hospitalId); m.put("doctorId", doctorId); m.put("doctorName", doctorName);
        m.put("nurseId", nurseId); m.put("nurseName", nurseName); m.put("patientId", patientId);
        m.put("patientName", patientName); m.put("instruction", instruction); m.put("status", status);
        m.put("createdAt", FieldValue.serverTimestamp());
        b.set(db.collection("careTasks").document(id), m);
    }
}
