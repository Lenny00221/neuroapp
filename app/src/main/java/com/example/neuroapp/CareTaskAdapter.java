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

/** "Doctors who need you": care requests sent by doctors of the same hospital. */
public class CareTaskAdapter extends RecyclerView.Adapter<CareTaskAdapter.VH> {

    public interface Actions {
        void onStart(CareTask t);
        void onComplete(CareTask t);
    }

    private final List<CareTask> items = new ArrayList<>();
    private final Actions actions;

    public CareTaskAdapter(Actions actions) { this.actions = actions; }

    public void submit(List<CareTask> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        CareTask t = items.get(position);
        h.tvPatient.setText("Patient: " + t.patientName);
        h.tvDoctor.setText("Requested by " + Nav.doctorLabel(t.doctorName));
        h.tvInstruction.setText(t.instruction);
        h.tvStatus.setText(t.status);
        int color = CareTask.COMPLETED.equals(t.status) ? Color.parseColor("#43A047")
                : CareTask.IN_PROGRESS.equals(t.status) ? Color.parseColor("#1E88E5") : Color.parseColor("#F9A825");
        h.tvStatus.setBackgroundTintList(ColorStateList.valueOf(color));
        h.btnStart.setVisibility(CareTask.REQUESTED.equals(t.status) ? View.VISIBLE : View.GONE);
        h.btnDone.setVisibility(CareTask.COMPLETED.equals(t.status) ? View.GONE : View.VISIBLE);
        h.btnStart.setOnClickListener(v -> actions.onStart(t));
        h.btnDone.setOnClickListener(v -> actions.onComplete(t));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvPatient, tvDoctor, tvInstruction, tvStatus;
        View btnStart, btnDone;
        VH(View v) {
            super(v);
            tvPatient = v.findViewById(R.id.tvPatient);
            tvDoctor = v.findViewById(R.id.tvDoctor);
            tvInstruction = v.findViewById(R.id.tvInstruction);
            tvStatus = v.findViewById(R.id.tvStatus);
            btnStart = v.findViewById(R.id.btnStart);
            btnDone = v.findViewById(R.id.btnDone);
        }
    }
}
