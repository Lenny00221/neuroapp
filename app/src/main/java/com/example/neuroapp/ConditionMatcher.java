package com.example.neuroapp;

import java.util.Locale;

/**
 * Maps free-text symptoms to one of the canonical conditions so hospitals can be matched.
 * This is a simple keyword helper for routing, NOT a diagnosis.
 */
public final class ConditionMatcher {
    private ConditionMatcher() {}

    private static final String[][] KEYWORDS = {
            // order matters: first match wins
            {"Stroke", "stroke", "one side", "face droop", "drooping", "slurred", "speech", "facial droop"},
            {"Spinal Cord Injury", "spinal", "spine", "back injury", "paraly", "paraplegi", "quadriplegi",
                    "cannot move my legs", "can't move my legs"},
            {"Traumatic Brain Injury", "head injury", "brain", "concussion", "head trauma", "hit my head", "skull"},
            {"Peripheral Nerve Injury", "nerve", "numb", "tingl", "pins and needles", "carpal", "sciatica",
                    "foot drop", "wrist drop"},
    };

    /** Returns a canonical condition, or "" when nothing matches. */
    public static String match(String text) {
        if (text == null) return "";
        String t = text.toLowerCase(Locale.US);
        for (String[] row : KEYWORDS)
            for (int i = 1; i < row.length; i++)
                if (t.contains(row[i])) return row[0];
        return "";
    }
}
