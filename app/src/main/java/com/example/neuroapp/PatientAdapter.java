package com.example.neuroapp;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Patient record cards used by both doctor and nurse dashboards (shows the doctor's diagnosis). */
public class PatientAdapter extends RecyclerView.Adapter<PatientAdapter.VH> {

    public interface OnPatientClick { void onClick(PatientRecord p); }

    private final List<PatientRecord> items = new ArrayList<>();
    private final OnPatientClick listener;

    public PatientAdapter(OnPatientClick listener) { this.listener = listener; }

    public void submit(List<PatientRecord> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    /** Lower number = shown first. */
    public static int priority(String status) {
        switch (status) {
            case "Critical": return 0;
            case "Waiting": return 1;
            case "In Treatment": return 2;
            case "Stable": return 3;
            default: return 4;
        }
    }

    public static int color(String status) {
        switch (status) {
            case "Critical": return Color.parseColor("#E53935");
            case "Waiting": return Color.parseColor("#F9A825");
            case "In Treatment": return Color.parseColor("#1E88E5");
            case "Stable": return Color.parseColor("#43A047");
            default: return Color.parseColor("#757575");
        }
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_patient, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        PatientRecord p = items.get(position);
        h.tvName.setText(p.name);
        h.tvMeta.setText((p.age > 0 ? p.age + " yrs • " : "") + p.condition);
        h.tvStatus.setText(p.status);
        h.tvStatus.setBackgroundTintList(ColorStateList.valueOf(color(p.status)));
        h.tvDiagnosis.setText(p.diagnosis.isEmpty() ? "Diagnosis: not yet recorded" : "Diagnosis: " + p.diagnosis);
        h.tvVitals.setText(p.vitals.isEmpty() ? "" : "Vitals: " + p.vitals);
        h.tvVitals.setVisibility(p.vitals.isEmpty() ? View.GONE : View.VISIBLE);
        h.tvDoctor.setText(p.assignedDoctorName.isEmpty() ? "No doctor assigned yet"
                : "Doctor: " + Nav.doctorLabel(p.assignedDoctorName));
        h.itemView.setOnClickListener(v -> listener.onClick(p));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvName, tvMeta, tvStatus, tvDiagnosis, tvVitals, tvDoctor;
        VH(View v) {
            super(v);
            tvName = v.findViewById(R.id.tvName);
            tvMeta = v.findViewById(R.id.tvMeta);
            tvStatus = v.findViewById(R.id.tvStatus);
            tvDiagnosis = v.findViewById(R.id.tvDiagnosis);
            tvVitals = v.findViewById(R.id.tvVitals);
            tvDoctor = v.findViewById(R.id.tvDoctor);
        }
    }
}
