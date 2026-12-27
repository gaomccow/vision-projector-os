package com.visionprojector.os;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AppHelper {

    public static class AppItem {
        public final String label;
        public final String packageName;
        public final Drawable icon;

        public AppItem(String label, String packageName, Drawable icon) {
            this.label = label;
            this.packageName = packageName;
            this.icon = icon;
        }
    }

    public static final String[] YOUTUBE_PACKAGES = {
            "com.teamsmart.videomanager.tv",
            "com.liskovsoft.smarttubetv.beta",
            "com.liskovsoft.smarttubetv",
            "com.google.android.youtube.tv",
            "com.google.android.youtube"
    };

    public static final String[] SPOTIFY_PACKAGES = {
            "com.spotify.tv.android",
            "com.spotify.music",
            "com.spotify.lite"
    };

    public static final String[] BROWSER_PACKAGES = {
            "mark.via.gp",
            "mark.via",
            "org.mozilla.focus",
            "com.duckduckgo.mobile.android",
            "com.brave.browser",
            "org.mozilla.firefox",
            "com.android.chrome"
    };

    public static final String[] STORE_PACKAGES = {
            "com.android.vending",
            "org.fdroid.fdroid",
            "com.aurora.store"
    };

    public static final String[] FILES_PACKAGES = {
            "com.google.android.documentsui",
            "com.android.documentsui",
            "com.softwinner.TvdFileManager",
            "com.fb.FileBrower",
            "com.estrongs.android.pop",
            "com.alphainventor.filemanager"
    };

    public static boolean launchFirstInstalled(Context ctx, String[] packages, String fallbackPlayStoreId, String friendlyName) {
        PackageManager pm = ctx.getPackageManager();
        for (String pkg : packages) {
            if (launchPackage(ctx, pm, pkg)) {
                return true;
            }
        }
        if (fallbackPlayStoreId != null) {
            Toast.makeText(ctx, friendlyName + " not installed — opening Store", Toast.LENGTH_SHORT).show();
            openPlayStoreApp(ctx, fallbackPlayStoreId);
        } else {
            Toast.makeText(ctx, friendlyName + " not found", Toast.LENGTH_SHORT).show();
        }
        return false;
    }

    public static boolean launchPackage(Context ctx, PackageManager pm, String pkg) {
        try {
            Intent intent = pm.getLeanbackLaunchIntentForPackage(pkg);
            if (intent == null) {
                intent = pm.getLaunchIntentForPackage(pkg);
            }
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                ctx.startActivity(intent);
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    public static void launchYouTube(Context ctx) {
        launchFirstInstalled(ctx, YOUTUBE_PACKAGES, "com.google.android.youtube.tv", "YouTube");
    }

    public static void launchSpotify(Context ctx) {
        launchFirstInstalled(ctx, SPOTIFY_PACKAGES, "com.spotify.tv.android", "Spotify");
    }

    public static void launchBrowser(Context ctx) {
        launchFirstInstalled(ctx, BROWSER_PACKAGES, "org.mozilla.focus", "Privacy Browser");
    }

    public static void launchStore(Context ctx) {
        launchFirstInstalled(ctx, STORE_PACKAGES, null, "App Store");
    }

    public static void launchFiles(Context ctx) {
        if (!launchFirstInstalled(ctx, FILES_PACKAGES, null, "Files")) {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW);
                i.setType("resource/folder");
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
            } catch (Exception ignored) {
            }
        }
    }

    public static void openAndroidSettings(Context ctx) {
        try {
            Intent i = new Intent(Settings.ACTION_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception e) {
            Toast.makeText(ctx, "Cannot open Settings", Toast.LENGTH_SHORT).show();
        }
    }

    public static void openAccessibilitySettings(Context ctx) {
        try {
            Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception e) {
            openAndroidSettings(ctx);
        }
    }

    public static void openPlayStoreApp(Context ctx, String packageId) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + packageId));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception e) {
            try {
                Intent web = new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + packageId));
                web.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(web);
            } catch (Exception ignored) {
            }
        }
    }

    public static List<AppItem> getAllLaunchableApps(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        Set<String> seen = new HashSet<>();
        List<AppItem> items = new ArrayList<>();

        Intent[] queries = new Intent[] {
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        };

        String myPkg = ctx.getPackageName();
        for (Intent q : queries) {
            List<ResolveInfo> resolved = pm.queryIntentActivities(q, 0);
            if (resolved == null) continue;
            for (ResolveInfo ri : resolved) {
                String pkg = ri.activityInfo.packageName;
                if (pkg.equals(myPkg) || seen.contains(pkg)) continue;
                seen.add(pkg);
                CharSequence labelSeq = ri.loadLabel(pm);
                String label = labelSeq != null ? labelSeq.toString().trim() : pkg;
                Drawable icon = null;
                try {
                    icon = ri.loadIcon(pm);
                } catch (Exception ignored) {
                }
                items.add(new AppItem(label, pkg, icon));
            }
        }

        Collections.sort(items, new Comparator<AppItem>() {
            @Override
            public int compare(AppItem a, AppItem b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
        return items;
    }
}
