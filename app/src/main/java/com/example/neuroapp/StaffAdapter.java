package com.example.neuroapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Admin staff-management list (doctors and nurses). */
public class StaffAdapter extends RecyclerView.Adapter<StaffAdapter.VH> {

    public interface OnStaffClick { void onClick(Staff s); }

    private final List<Staff> items = new ArrayList<>();
    private final OnStaffClick listener;

    public StaffAdapter(OnStaffClick listener) { this.listener = listener; }

    public void submit(List<Staff> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    /**
     * Fills an item_staff row. Used by the adapter (admin view) and by the hospital detail
     * screen (doctor cards with a "Book Appointment" button when bookClick != null).
     */
    public static void bind(View row, Staff s, boolean adminMode, View.OnClickListener bookClick) {
        ((TextView) row.findViewById(R.id.tvName)).setText(s.label());
        String sub = Nav.DOCTOR.equals(s.role)
                ? (s.specialty.isEmpty() ? "Doctor" : s.specialty) : "Nurse";
        sub += " • " + (s.hospitalName.isEmpty() ? "No hospital assigned" : s.hospitalName);
        ((TextView) row.findViewById(R.id.tvSub)).setText(sub);

        TextView sched = row.findViewById(R.id.tvSchedule);
        TextView fee = row.findViewById(R.id.tvFee);
        boolean doctor = Nav.DOCTOR.equals(s.role);
        sched.setVisibility(doctor ? View.VISIBLE : View.GONE);
        fee.setVisibility(doctor ? View.VISIBLE : View.GONE);
        sched.setText(s.scheduleText());
        fee.setText("Consultation: " + Nav.kes(s.fee));

        TextView ver = row.findViewById(R.id.tvVerified);
        ver.setVisibility(adminMode ? View.VISIBLE : View.GONE);
        ver.setText(s.verified ? "Verified" : "Pending verification");
        ver.setTextColor(s.verified ? 0xFF2E7D32 : 0xFFEF6C00);

        View btn = row.findViewById(R.id.btnBook);
        btn.setVisibility(bookClick != null ? View.VISIBLE : View.GONE);
        btn.setOnClickListener(bookClick);
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_staff, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Staff s = items.get(position);
        bind(h.itemView, s, true, null);
        h.itemView.setOnClickListener(v -> listener.onClick(s));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        VH(View v) { super(v); }
    }
}
