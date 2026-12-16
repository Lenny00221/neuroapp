package com.example.neuroapp;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Doctor working-hours maths: which dates a doctor works and which 30-minute slots exist. */
public final class Schedule {
    private Schedule() {}

    public static final int SLOT_MINUTES = 30;

    public static final String[] DAY_PRESET_LABELS = {"Mon–Fri", "Mon–Sat", "Tue–Sat", "Mon, Wed, Fri"};
    private static final String[][] DAY_PRESETS = {
            {"Mon", "Tue", "Wed", "Thu", "Fri"},
            {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat"},
            {"Tue", "Wed", "Thu", "Fri", "Sat"},
            {"Mon", "Wed", "Fri"}};

    public static List<String> daysFor(String presetLabel) {
        for (int i = 0; i < DAY_PRESET_LABELS.length; i++)
            if (DAY_PRESET_LABELS[i].equals(presetLabel)) return new ArrayList<>(Arrays.asList(DAY_PRESETS[i]));
        return new ArrayList<>(Arrays.asList(DAY_PRESETS[0]));
    }

    /** "07:00", "07:30" ... "19:00" in 24h form (stored form). */
    public static String[] timeOptions() {
        List<String> out = new ArrayList<>();
        for (int m = 7 * 60; m <= 19 * 60; m += 30) out.add(hhmm(m));
        return out.toArray(new String[0]);
    }

    public static String[] timeOptionLabels() {
        String[] raw = timeOptions();
        String[] out = new String[raw.length];
        for (int i = 0; i < raw.length; i++) out[i] = pretty12(raw[i]);
        return out;
    }

    public static int minutes(String hhmm) {
        try {
            String[] p = hhmm.split(":");
            return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
        } catch (Exception e) {
            return -1;
        }
    }

    private static String hhmm(int minutes) {
        return String.format(Locale.US, "%02d:%02d", minutes / 60, minutes % 60);
    }

    /** "15:30" -> "3:30 PM". */
    public static String pretty12(String hhmm) {
        int m = minutes(hhmm == null ? "" : hhmm);
        if (m < 0) return "";
        int h = m / 60, min = m % 60;
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return h12 + ":" + String.format(Locale.US, "%02d", min) + (h < 12 ? " AM" : " PM");
    }

    /** "2026-12-07" -> "Mon 7 Dec". */
    public static String prettyDate(String iso) {
        try {
            java.util.Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso);
            return new SimpleDateFormat("EEE d MMM", Locale.US).format(d);
        } catch (ParseException | NullPointerException e) {
            return iso == null ? "" : iso;
        }
    }

    /** 30-minute start times for one day. Past times are dropped when the date is today. */
    public static List<String> slots(String start, String end, String isoDate) {
        List<String> out = new ArrayList<>();
        int s = minutes(start), e = minutes(end);
        if (s < 0 || e < 0) return out;
        int nowMin = -1;
        if (Nav.today().equals(isoDate)) {
            Calendar n = Calendar.getInstance();
            nowMin = n.get(Calendar.HOUR_OF_DAY) * 60 + n.get(Calendar.MINUTE);
        }
        for (int m = s; m + SLOT_MINUTES <= e; m += SLOT_MINUTES) {
            if (m <= nowMin) continue;
            out.add(hhmm(m));
        }
        return out;
    }

    /** The next bookable working dates (those that still have at least one slot). */
    public static List<String> upcomingDates(List<String> workDays, String start, String end, int max) {
        List<String> out = new ArrayList<>();
        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat dow = new SimpleDateFormat("EEE", Locale.US);
        Calendar c = Calendar.getInstance();
        for (int i = 0; i < 28 && out.size() < max; i++) {
            String d = iso.format(c.getTime());
            if (workDays.contains(dow.format(c.getTime())) && !slots(start, end, d).isEmpty()) out.add(d);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return out;
    }
}
