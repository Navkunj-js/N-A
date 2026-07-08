package com.navkunj.ishqify;

import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

public final class AppearanceManager {

    public static final class Palette {
        public final int primary;
        public final int secondary;
        public final int background;
        public final int overlay;
        public final String label;

        Palette(String label, int primary, int secondary, int background, int overlay) {
            this.label = label;
            this.primary = primary;
            this.secondary = secondary;
            this.background = background;
            this.overlay = overlay;
        }
    }

    private AppearanceManager() {
    }

    public static Palette palette(Context context) {
        return paletteFor(AppearancePreferences.getTheme(context));
    }

    public static Palette chatPalette(Context context) {
        return paletteFor(AppearancePreferences.getChatTheme(context));
    }

    public static Palette paletteFor(String theme) {
        switch (theme) {
            case AppearancePreferences.THEME_ROSE_RED:
                return new Palette("Rose Red", Color.parseColor("#FF496A"), Color.parseColor("#FFD0D8"), Color.parseColor("#26070E"), Color.parseColor("#55300010"));
            case AppearancePreferences.THEME_LAVENDER:
                return new Palette("Lavender", Color.parseColor("#B58CFF"), Color.parseColor("#F0E6FF"), Color.parseColor("#160D2D"), Color.parseColor("#55251358"));
            case AppearancePreferences.THEME_PURPLE_DREAM:
                return new Palette("Purple Dream", Color.parseColor("#9B5CFF"), Color.parseColor("#F0D7FF"), Color.parseColor("#170622"), Color.parseColor("#552D0F52"));
            case AppearancePreferences.THEME_SUNSET:
                return new Palette("Sunset Orange", Color.parseColor("#FF8A3D"), Color.parseColor("#FFE0B8"), Color.parseColor("#2A1008"), Color.parseColor("#55401600"));
            case AppearancePreferences.THEME_OCEAN_BLUE:
                return new Palette("Ocean Blue", Color.parseColor("#52C7E8"), Color.parseColor("#D7F8FF"), Color.parseColor("#061923"), Color.parseColor("#5510394C"));
            case AppearancePreferences.THEME_DARK_ROMANTIC:
                return new Palette("Dark Romantic", Color.parseColor("#D64B82"), Color.parseColor("#FFD7E8"), Color.parseColor("#100810"), Color.parseColor("#77000000"));
            case AppearancePreferences.THEME_LOVE_PINK:
            default:
                return new Palette("Pink Love", Color.parseColor("#FF8DBD"), Color.parseColor("#FFE0EF"), Color.parseColor("#210715"), Color.parseColor("#55300020"));
        }
    }

    public static void tintOverlay(Context context, View overlay) {
        if (overlay != null) {
            overlay.setBackgroundColor(palette(context).overlay);
        }
    }

    public static void tintChatOverlay(Context context, View overlay) {
        if (overlay != null) {
            overlay.setBackgroundColor(chatPalette(context).overlay);
        }
    }

    public static void applyGlobalWallpaper(Context context, ImageView background) {
        if (background == null) return;
        background.setImageResource(wallpaperRes(context, AppearancePreferences.getGlobalWallpaper(context)));
    }

    public static int wallpaperRes(Context context, String wallpaper) {
        String resourceName = wallpaperResourceName(wallpaper);
        int id = context.getResources().getIdentifier(resourceName, "drawable", context.getPackageName());
        return id != 0 ? id : R.drawable.wall1;
    }

    public static int wallpaperRes(String wallpaper) {
        switch (wallpaper) {
            case AppearancePreferences.WALL_2: return R.drawable.wall2;
            case AppearancePreferences.WALL_3: return R.drawable.wall3;
            case AppearancePreferences.WALL_4: return R.drawable.wall4;
            case AppearancePreferences.WALL_5: return R.drawable.wall5;
            case AppearancePreferences.WALL_DEFAULT_ROMANTIC: return R.drawable.bg_romantic;
            case AppearancePreferences.WALL_1:
            default: return R.drawable.wall1;
        }
    }

    private static String wallpaperResourceName(String wallpaper) {
        switch (wallpaper) {
            case AppearancePreferences.WALL_2: return "wall2";
            case AppearancePreferences.WALL_3: return "wall3";
            case AppearancePreferences.WALL_4: return "wall4";
            case AppearancePreferences.WALL_5: return "wall5";
            case AppearancePreferences.WALL_6: return "wall6";
            case AppearancePreferences.WALL_DEFAULT_ROMANTIC: return "bg_romantic";
            case AppearancePreferences.WALL_1:
            default: return "wall1";
        }
    }

    public static String wallpaperLabel(String wallpaper) {
        switch (wallpaper) {
            case AppearancePreferences.WALL_2: return "Wall 2";
            case AppearancePreferences.WALL_3: return "Wall 3";
            case AppearancePreferences.WALL_4: return "Wall 4";
            case AppearancePreferences.WALL_5: return "Wall 5";
            case AppearancePreferences.WALL_6: return "Wall 6";
            case AppearancePreferences.WALL_DEFAULT_ROMANTIC: return "Default Romantic";
            case AppearancePreferences.WALL_1:
            default: return "Wall 1";
        }
    }

    public static void applyAccentBackground(Context context, View view) {
        if (view == null) return;
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(palette(context).primary);
        drawable.setCornerRadius(dp(context, 22));
        view.setBackground(drawable);
    }

    public static void applyAccentBackground(Context context, View view, int radiusDp) {
        if (view == null) return;
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(palette(context).primary);
        drawable.setCornerRadius(dp(context, radiusDp));
        view.setBackground(drawable);
    }

    public static void applyAccentStroke(Context context, View view) {
        if (view == null) return;
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(Color.parseColor("#33FFFFFF"));
        drawable.setStroke(dp(context, 1), palette(context).primary);
        drawable.setCornerRadius(dp(context, 20));
        view.setBackground(drawable);
    }

    public static void applyAccentText(Context context, TextView textView) {
        if (textView != null) textView.setTextColor(palette(context).primary);
    }

    public static ColorStateList accentTint(Context context) {
        return ColorStateList.valueOf(palette(context).primary);
    }

    public static ColorStateList chatAccentTint(Context context) {
        return ColorStateList.valueOf(chatPalette(context).primary);
    }

    public static void applyChatAccentBackground(Context context, View view) {
        if (view == null) return;
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(chatPalette(context).primary);
        drawable.setCornerRadius(dp(context, 22));
        view.setBackground(drawable);
    }

    public static void applyChatAccentText(Context context, TextView textView) {
        if (textView != null) textView.setTextColor(chatPalette(context).primary);
    }

    public static void applyChatBubble(Context context, View view, boolean sentByCurrentUser) {
        if (view == null) return;
        Palette palette = chatPalette(context);
        GradientDrawable drawable = new GradientDrawable();
        drawable.setCornerRadius(dp(context, 18));
        drawable.setColor(sentByCurrentUser ? palette.primary : Color.parseColor("#AA2A1B2D"));
        drawable.setStroke(dp(context, 1), sentByCurrentUser ? palette.secondary : palette.primary);
        view.setBackground(drawable);
    }

    private static int dp(Context context, int value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static void applyChatWallpaper(Context context, ImageView background) {
        if (background == null) return;
        String type = AppearancePreferences.getChatWallpaperType(context);
        if (AppearancePreferences.WALLPAPER_GALLERY.equals(type)) {
            applyUri(background, AppearancePreferences.getChatWallpaperUri(context));
        } else if (AppearancePreferences.WALLPAPER_NONE.equals(type)) {
            background.setImageResource(R.drawable.bg_romantic);
        } else {
            background.setImageResource(wallpaperRes(context, AppearancePreferences.getChatWallpaper(context)));
        }
    }

    private static void applyUri(ImageView background, String uri) {
        if (uri == null || uri.trim().isEmpty()) {
            background.setImageResource(R.drawable.bg_romantic);
            return;
        }

        try {
            background.setImageURI(Uri.parse(uri));
        } catch (Exception ignored) {
            background.setImageResource(R.drawable.bg_romantic);
        }
    }
}
