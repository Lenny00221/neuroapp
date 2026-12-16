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

/** Doctor's upcoming appointment cards. */
public class AppointmentAdapter extends RecyclerView.Adapter<AppointmentAdapter.VH> {

    public interface Actions {
        void onRecord(Appointment a);
        void onComplete(Appointment a);
        void onCancel(Appointment a);
    }

    private final List<Appointment> items = new ArrayList<>();
    private final Actions actions;

    public AppointmentAdapter(Actions actions) { this.actions = actions; }

    public void submit(List<Appointment> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_appointment, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Appointment a = items.get(position);
        boolean scheduled = "Scheduled".equals(a.status);
        h.tvPatient.setText(a.patientName);
        h.tvSlot.setText(a.whenText());
        h.tvProblem.setText("Reported problem: " + (a.problem.isEmpty() ? "not stated" : a.problem));
        h.tvStatus.setText(a.status);
        int color = scheduled ? Color.parseColor("#1E88E5")
                : "Completed".equals(a.status) ? Color.parseColor("#43A047") : Color.parseColor("#757575");
        h.tvStatus.setBackgroundTintList(ColorStateList.valueOf(color));
        h.btnComplete.setVisibility(scheduled ? View.VISIBLE : View.GONE);
        h.btnCancel.setVisibility(scheduled ? View.VISIBLE : View.GONE);
        h.btnRecord.setOnClickListener(v -> actions.onRecord(a));
        h.btnComplete.setOnClickListener(v -> actions.onComplete(a));
        h.btnCancel.setOnClickListener(v -> actions.onCancel(a));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvPatient, tvSlot, tvProblem, tvStatus;
        View btnRecord, btnComplete, btnCancel;
        VH(View v) {
            super(v);
            tvPatient = v.findViewById(R.id.tvPatient);
            tvSlot = v.findViewById(R.id.tvSlot);
            tvProblem = v.findViewById(R.id.tvProblem);
            tvStatus = v.findViewById(R.id.tvStatus);
            btnRecord = v.findViewById(R.id.btnRecord);
            btnComplete = v.findViewById(R.id.btnComplete);
            btnCancel = v.findViewById(R.id.btnCancel);
        }
    }
}
