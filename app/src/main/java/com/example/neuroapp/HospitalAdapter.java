package com.example.neuroapp;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Hospital cards showing static facility location details (no distance, no GPS). */
public class HospitalAdapter extends RecyclerView.Adapter<HospitalAdapter.VH> {

    public interface OnHospitalClick { void onClick(Hospital h); }

    private final List<Hospital> items = new ArrayList<>();
    private final OnHospitalClick listener;

    public HospitalAdapter(OnHospitalClick listener) { this.listener = listener; }

    public void submit(List<Hospital> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_hospital, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Hospital c = items.get(position);
        h.tvName.setText(c.name);
        h.tvMeta.setText(c.type + " • " + c.neighborhood);
        h.tvAddress.setText("Address: " + c.address);
        h.tvLandmark.setText("Landmark: " + c.landmarks);
        h.tvLandmark.setVisibility(c.landmarks.isEmpty() ? View.GONE : View.VISIBLE);
        h.tvHours.setText("Open: " + c.hours);
        h.tvSpecs.setText(TextUtils.join(" · ", c.conditions));
        h.tvRating.setText(c.ratingCount == 0 ? "New"
                : String.format(Locale.US, "★ %.1f (%d)", c.ratingAvg, c.ratingCount));
        h.tvFee.setText(c.feeRangeText());
        h.tvVerified.setVisibility(c.verified ? View.VISIBLE : View.GONE);
        h.itemView.setOnClickListener(v -> listener.onClick(c));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvName, tvMeta, tvAddress, tvLandmark, tvHours, tvSpecs, tvRating, tvFee, tvVerified;
        VH(View v) {
            super(v);
            tvName = v.findViewById(R.id.tvName);
            tvMeta = v.findViewById(R.id.tvMeta);
            tvAddress = v.findViewById(R.id.tvAddress);
            tvLandmark = v.findViewById(R.id.tvLandmark);
            tvHours = v.findViewById(R.id.tvHours);
            tvSpecs = v.findViewById(R.id.tvSpecs);
            tvRating = v.findViewById(R.id.tvRating);
            tvFee = v.findViewById(R.id.tvFee);
            tvVerified = v.findViewById(R.id.tvVerified);
        }
    }
}
