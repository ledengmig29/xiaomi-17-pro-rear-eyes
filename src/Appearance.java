package local.reareyes.offline;

import java.util.Locale;

final class Appearance {
    static final String STORE = "appearance";
    static final String COLOR_KEY = "eye_color";
    static final String MOOD_KEY = "mood";
    static final String AUTO_BRIGHTNESS_KEY = "rear_brightness_follow_system";
    static final String BRIGHTNESS_KEY = "rear_brightness_percent";
    static final int DEFAULT_BRIGHTNESS = 50;
    static final String ORIGINAL = "original";

    enum Mood {
        CALM("平静", 5760), HAPPY("开心", 4200), CURIOUS("好奇", 5000), SLEEPY("困倦", 7900);

        final String label;
        final int periodMs;

        Mood(String label, int periodMs) {
            this.label = label;
            this.periodMs = periodMs;
        }

        static Mood fromId(String id) {
            for (Mood mood : values()) {
                if (mood.name().equals(id)) return mood;
            }
            return CALM;
        }
    }

    static String hexColor(String value) {
        if (value == null) return null;
        String digits = value.trim();
        if (digits.startsWith("#")) digits = digits.substring(1);
        if (!digits.matches("[0-9a-fA-F]{6}")) return null;
        return "#" + digits.toUpperCase(Locale.ROOT);
    }

    static float rearWindowBrightness(boolean followSystem, int percent) {
        return followSystem ? -1f : Math.max(1, Math.min(100, percent)) / 100f;
    }
}
