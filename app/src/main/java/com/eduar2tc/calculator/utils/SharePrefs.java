package com.eduar2tc.calculator.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * SharedPreferences wrapper for app theme and general settings.
 */
public class SharePrefs {
    private static volatile SharePrefs instance;
    private final SharedPreferences prefs;

    private static final String PREFS_NAME = "calculator_prefs";
    private static final String KEY_HIBERNATION = "hibernation";
    private static final String KEY_ANIMATION = "animation";
    private static final String KEY_THEME = "theme";

    public static final String THEME_SYSTEM = "system";
    public static final String THEME_DARK = "dark";
    public static final String THEME_LIGHT = "light";

    private SharePrefs(Context context) {
        Context appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static SharePrefs getInstance(Context context) {
        if (instance == null) {
            synchronized (SharePrefs.class) {
                if (instance == null) {
                    instance = new SharePrefs(context);
                }
            }
        }
        return instance;
    }

    public void applySavedTheme() {
        switch (getTheme()) {
            case THEME_DARK:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            case THEME_LIGHT:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
        }
    }

    public void setTheme(String theme) {
        prefs.edit().putString(KEY_THEME, theme).apply();
    }

    public String getTheme() {
        return prefs.getString(KEY_THEME, THEME_SYSTEM);
    }

    public void setAnimationEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_ANIMATION, enabled).apply();
    }

    public boolean isAnimationEnabled() {
        return prefs.getBoolean(KEY_ANIMATION, true);
    }

    public void setHibernation(boolean enabled) {
        prefs.edit().putBoolean(KEY_HIBERNATION, enabled).apply();
    }

    public boolean isHibernationEnabled() {
        return prefs.getBoolean(KEY_HIBERNATION, false);
    }
}
