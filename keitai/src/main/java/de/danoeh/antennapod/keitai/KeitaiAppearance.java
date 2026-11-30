package de.danoeh.antennapod.keitai;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import dev.keitai.devkit.theme.KeitaiColorTheme;
import dev.keitai.devkit.theme.KeitaiTextPreset;
import dev.keitai.devkit.theme.KeitaiThemes;

final class KeitaiAppearance {
    private static final String PREFERENCES = "keitai_appearance";
    private static final String COLOR_THEME = "color_theme";
    private static final String TEXT_PRESET = "text_preset";

    private KeitaiAppearance() {
    }

    static void apply(Activity activity) {
        KeitaiThemes.apply(activity, colorTheme(activity), textPreset(activity));
    }

    static String signature(Context context) {
        return colorTheme(context).name() + ":" + textPreset(context).name();
    }

    static KeitaiColorTheme colorTheme(Context context) {
        String value = preferences(context).getString(COLOR_THEME, KeitaiColorTheme.SILVER_BLUE.name());
        return KeitaiColorTheme.valueOf(value);
    }

    static KeitaiTextPreset textPreset(Context context) {
        String value = preferences(context).getString(TEXT_PRESET, KeitaiTextPreset.STANDARD.name());
        return KeitaiTextPreset.valueOf(value);
    }

    static void cycleColorTheme(Context context) {
        KeitaiColorTheme next = colorTheme(context) == KeitaiColorTheme.SILVER_BLUE
                ? KeitaiColorTheme.MIDNIGHT_PURPLE : KeitaiColorTheme.SILVER_BLUE;
        preferences(context).edit().putString(COLOR_THEME, next.name()).apply();
    }

    static void cycleTextPreset(Context context) {
        KeitaiTextPreset next;
        switch (textPreset(context)) {
            case SMALL:
                next = KeitaiTextPreset.STANDARD;
                break;
            case STANDARD:
                next = KeitaiTextPreset.LARGE;
                break;
            case LARGE:
            default:
                next = KeitaiTextPreset.SMALL;
                break;
        }
        preferences(context).edit().putString(TEXT_PRESET, next.name()).apply();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
    }
}
