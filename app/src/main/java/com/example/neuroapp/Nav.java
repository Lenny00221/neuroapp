package com.example.neuroapp;

import android.app.Activity;
import android.content.Intent;
import android.widget.TextView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Small helpers shared by all screens: routing by role, logout, header, dates, money. */
public class Nav {
    public static final String PATIENT = "patient", DOCTOR = "doctor", NURSE = "nurse", ADMIN = "admin";

    /** Labels shown in the role dropdowns (login + register). */
    public static final String[] ROLE_LABELS = {"Patient", "Doctor", "Nurse", "Admin"};

    public static final String[] STATUSES = {"Waiting", "In Treatment", "Stable", "Critical", "Discharged"};

    /** Canonical neurological conditions used for hospital matching. */
    public static final String[] CONDITIONS = {
            "Stroke", "Spinal Cord Injury", "Traumatic Brain Injury", "Peripheral Nerve Injury"};

    /** Opens the right dashboard for a role and clears the back stack. */
    public static void openDashboard(Activity a, String role) {
        Class<?> target;
        if (DOCTOR.equals(role)) target = DoctorDashboardActivity.class;
        else if (NURSE.equals(role)) target = NurseDashboardActivity.class;
        else if (ADMIN.equals(role)) target = AdminDashboardActivity.class;
        else target = PatientDashboardActivity.class;
        Intent i = new Intent(a, target);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        a.startActivity(i);
        a.finish();
    }

    public static void logout(Activity a) {
        FirebaseAuth.getInstance().signOut();
        Intent i = new Intent(a, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        a.startActivity(i);
        a.finish();
    }

    /** Fills the shared header (layout_header.xml) and wires the logout button. */
    public static void bindHeader(Activity a, String prefix, String roleLabel) {
        ((TextView) a.findViewById(R.id.tvGreeting))
                .setText(prefix + displayName(FirebaseAuth.getInstance().getCurrentUser()));
        ((TextView) a.findViewById(R.id.tvRole)).setText(roleLabel);
        a.findViewById(R.id.btnLogout).setOnClickListener(v -> logout(a));
    }

    /** Replaces the big header line, e.g. "Dr. Lenny • Kenyatta National Hospital". */
    public static void setHeaderTitle(Activity a, String title) {
        ((TextView) a.findViewById(R.id.tvGreeting)).setText(title);
    }

    /** Maps a dropdown label ("Doctor") to the stored role ("doctor"). Unknown -> patient. */
    public static String roleFromLabel(String label) {
        String l = label == null ? "" : label.trim().toLowerCase(Locale.US);
        if (DOCTOR.equals(l)) return DOCTOR;
        if (NURSE.equals(l)) return NURSE;
        if (ADMIN.equals(l)) return ADMIN;
        return PATIENT;
    }

    public static String displayName(FirebaseUser u) {
        if (u == null) return "";
        String n = u.getDisplayName();
        if (n != null && !n.trim().isEmpty()) return n;
        String e = u.getEmail();
        return e == null ? "" : e.split("@")[0];
    }

    /** "Lenny" -> "Dr. Lenny"; leaves "Dr. Lenny" alone. */
    public static String doctorLabel(String name) {
        String n = name == null ? "" : name.trim();
        if (n.matches("(?i)^dr\\.?\\s.*")) return n;
        return "Dr. " + n;
    }

    public static String nurseLabel(String name) {
        String n = name == null ? "" : name.trim();
        if (n.matches("(?i)^nurse\\s.*")) return n;
        return "Nurse " + n;
    }

    public static String kes(long amount) {
        return "KES " + NumberFormat.getIntegerInstance(Locale.US).format(amount);
    }

    public static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }
}
