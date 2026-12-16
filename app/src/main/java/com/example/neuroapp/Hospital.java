package com.example.neuroapp;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

/** One hospital / care facility (Firestore "hospitals" collection). Location is static text, no GPS. */
public class Hospital {
    public String id = "", name = "", type = "", neighborhood = "", address = "",
            landmarks = "", hours = "", phone = "";
    public long feeMin, feeMax, ratingCount;
    public double ratingAvg;
    public boolean verified;
    public List<String> conditions = new ArrayList<>();

    @SuppressWarnings("unchecked")
    public static Hospital from(DocumentSnapshot d) {
        Hospital h = new Hospital();
        h.id = d.getId();
        h.name = s(d, "name");
        h.type = s(d, "type");
        h.neighborhood = s(d, "neighborhood");
        h.address = s(d, "address");
        h.landmarks = s(d, "landmarks");
        h.hours = s(d, "hours");
        h.phone = s(d, "phone");
        Long a = d.getLong("feeMin"), b = d.getLong("feeMax"), rc = d.getLong("ratingCount");
        Double ra = d.getDouble("ratingAvg");
        Boolean v = d.getBoolean("verified");
        h.feeMin = a == null ? 0 : a;
        h.feeMax = b == null ? 0 : b;
        h.ratingCount = rc == null ? 0 : rc;
        h.ratingAvg = ra == null ? 0 : ra;
        h.verified = v != null && v;
        Object c = d.get("conditions");
        if (c instanceof List) h.conditions = (List<String>) c;
        return h;
    }

    private static String s(DocumentSnapshot d, String k) {
        String v = d.getString(k);
        return v == null ? "" : v;
    }

    public String feeRangeText() {
        if (feeMin <= 0 && feeMax <= 0) return "Fee on request";
        if (feeMin == feeMax || feeMax <= 0) return Nav.kes(feeMin);
        return Nav.kes(feeMin) + " – " + Nav.kes(feeMax).replace("KES ", "");
    }

    public boolean treats(String condition) {
        return condition == null || condition.isEmpty() || conditions.contains(condition);
    }
}
