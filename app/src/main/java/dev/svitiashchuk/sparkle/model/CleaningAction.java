package dev.svitiashchuk.sparkle.model;

import dev.svitiashchuk.sparkle.R;

public enum CleaningAction {
    RESTING(0, R.string.action_resting, "resting", "#9E9E9E",
            R.drawable.ic_resting),
    SWEEPING(1, R.string.action_sweeping, "sweeping", "#FF9800",
            R.drawable.ic_sweeping),
    WIPING(2, R.string.action_wiping, "wiping", "#03A9F4",
            R.drawable.ic_wiping),
    VACUUMING(3, R.string.action_vacuuming, "vacuuming", "#4CAF50",
            R.drawable.ic_vacuum),
    TRASH(4, R.string.action_trash, "trash", "#F44336",
            R.drawable.ic_trash);

    private final int id;
    private final int nameResId;
    private final String label;
    private final String colorHex;
    private final int iconResId;

    CleaningAction(int id, int nameResId, String label,
                   String colorHex, int iconResId) {
        this.id = id;
        this.nameResId = nameResId;
        this.label = label;
        this.colorHex = colorHex;
        this.iconResId = iconResId;
    }

    public int getId() { return id; }
    public int getNameResId() { return nameResId; }
    public String getLabel() { return label; }
    public String getColorHex() { return colorHex; }
    public int getIconResId() { return iconResId; }

    public static CleaningAction fromId(int id) {
        CleaningAction[] values = values();
        if (id >= 0 && id < values.length) {
            return values[id];
        }
        return RESTING;
    }

    public static CleaningAction fromLabel(String label) {
        if (label == null) return RESTING;
        for (CleaningAction action : values()) {
            if (action.label.equalsIgnoreCase(label.trim())) {
                return action;
            }
        }
        return RESTING;
    }
}