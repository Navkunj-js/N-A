package com.navkunj.ishqify;

import android.content.Context;
import android.content.SharedPreferences;

public final class AppearancePreferences {

    public static final String THEME_LOVE_PINK = "pink_love";
    public static final String THEME_ROSE_RED = "rose_red";
    public static final String THEME_LAVENDER = "lavender";
    public static final String THEME_PURPLE_DREAM = "purple_dream";
    public static final String THEME_SUNSET = "sunset";
    public static final String THEME_OCEAN_BLUE = "ocean_blue";
    public static final String THEME_DARK_ROMANTIC = "dark_romantic";

    public static final String WALL_1 = "wall_1";
    public static final String WALL_2 = "wall_2";
    public static final String WALL_3 = "wall_3";
    public static final String WALL_4 = "wall_4";
    public static final String WALL_5 = "wall_5";
    public static final String WALL_6 = "wall_6";
    public static final String WALL_DEFAULT_ROMANTIC = "default_romantic";

    public static final String WALLPAPER_BUILT_IN = "built_in";
    public static final String WALLPAPER_GALLERY = "gallery";
    public static final String WALLPAPER_NONE = "none";

    public static final String CORNERS_DEFAULT = "default";
    public static final String CORNERS_ROUNDED = "rounded";
    public static final String CORNERS_EXTRA_ROUNDED = "extra_rounded";

    public static final String ANIMATION_MINIMAL = "minimal";
    public static final String ANIMATION_NORMAL = "normal";
    public static final String ANIMATION_RICH = "rich";

    public static final String FONT_SMALL = "small";
    public static final String FONT_MEDIUM = "medium";
    public static final String FONT_LARGE = "large";

    public static final String BUBBLE_CLASSIC = "classic";
    public static final String BUBBLE_MODERN = "modern";
    public static final String BUBBLE_ROMANTIC = "romantic";

    private static final String PREFS = "ishqify_appearance_preferences";
    private static final String KEY_THEME = "theme";
    private static final String KEY_GLOBAL_WALLPAPER = "global_wallpaper";
    private static final String KEY_CHAT_THEME = "chat_theme";
    private static final String KEY_CHAT_WALLPAPER = "chat_wallpaper";
    private static final String KEY_CHAT_WALLPAPER_TYPE = "chat_wallpaper_type";
    private static final String KEY_CHAT_WALLPAPER_URI = "chat_wallpaper_uri";
    private static final String KEY_CORNER_STYLE = "corner_style";
    private static final String KEY_ANIMATION_LEVEL = "animation_level";
    private static final String KEY_FONT_SIZE = "font_size";
    private static final String KEY_BUBBLE_STYLE = "bubble_style";

    private AppearancePreferences() {
    }

    public static String getTheme(Context context) {
        return prefs(context).getString(KEY_THEME, THEME_LOVE_PINK);
    }

    public static void setTheme(Context context, String theme) {
        prefs(context).edit().putString(KEY_THEME, theme).apply();
    }

    public static String getChatTheme(Context context) {
        return prefs(context).getString(KEY_CHAT_THEME, THEME_LOVE_PINK);
    }

    public static void setChatTheme(Context context, String theme) {
        prefs(context).edit().putString(KEY_CHAT_THEME, theme).apply();
    }

    public static String getGlobalWallpaper(Context context) {
        return prefs(context).getString(KEY_GLOBAL_WALLPAPER, WALL_6);
    }

    public static void setGlobalWallpaper(Context context, String wallpaper) {
        prefs(context).edit().putString(KEY_GLOBAL_WALLPAPER, wallpaper).apply();
    }

    public static String getChatWallpaperType(Context context) {
        return prefs(context).getString(KEY_CHAT_WALLPAPER_TYPE, WALLPAPER_BUILT_IN);
    }

    public static String getChatWallpaper(Context context) {
        return prefs(context).getString(KEY_CHAT_WALLPAPER, WALL_1);
    }

    public static String getChatWallpaperUri(Context context) {
        return prefs(context).getString(KEY_CHAT_WALLPAPER_URI, null);
    }

    public static void setChatBuiltInWallpaper(Context context) {
        setChatBuiltInWallpaper(context, WALL_1);
    }

    public static void setChatBuiltInWallpaper(Context context, String wallpaper) {
        prefs(context).edit()
                .putString(KEY_CHAT_WALLPAPER_TYPE, WALLPAPER_BUILT_IN)
                .putString(KEY_CHAT_WALLPAPER, wallpaper)
                .remove(KEY_CHAT_WALLPAPER_URI)
                .apply();
    }

    public static void setChatGalleryWallpaper(Context context, String uri) {
        prefs(context).edit()
                .putString(KEY_CHAT_WALLPAPER_TYPE, WALLPAPER_GALLERY)
                .putString(KEY_CHAT_WALLPAPER_URI, uri)
                .apply();
    }

    public static void removeChatWallpaper(Context context) {
        prefs(context).edit()
                .putString(KEY_CHAT_WALLPAPER_TYPE, WALLPAPER_NONE)
                .remove(KEY_CHAT_WALLPAPER_URI)
                .apply();
    }

    public static String getCornerStyle(Context context) {
        return prefs(context).getString(KEY_CORNER_STYLE, CORNERS_ROUNDED);
    }

    public static void setCornerStyle(Context context, String value) {
        prefs(context).edit().putString(KEY_CORNER_STYLE, value).apply();
    }

    public static String getAnimationLevel(Context context) {
        return prefs(context).getString(KEY_ANIMATION_LEVEL, ANIMATION_NORMAL);
    }

    public static void setAnimationLevel(Context context, String value) {
        prefs(context).edit().putString(KEY_ANIMATION_LEVEL, value).apply();
    }

    public static String getFontSize(Context context) {
        return prefs(context).getString(KEY_FONT_SIZE, FONT_MEDIUM);
    }

    public static void setFontSize(Context context, String value) {
        prefs(context).edit().putString(KEY_FONT_SIZE, value).apply();
    }

    public static String getBubbleStyle(Context context) {
        return prefs(context).getString(KEY_BUBBLE_STYLE, BUBBLE_ROMANTIC);
    }

    public static void setBubbleStyle(Context context, String value) {
        prefs(context).edit().putString(KEY_BUBBLE_STYLE, value).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
