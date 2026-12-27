package com.visionprojector.os;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * 1-click GitHub Releases updater for VisionOS.
 * Checks the latest release, downloads VisionOS.apk, and launches Android's installer.
 */
public class UpdateManager {

    // Public GitHub repo hosting Releases with VisionOS.apk attached
    public static final String GITHUB_REPO = "gaomccow/vision-projector-os";
    private static final String LATEST_RELEASE_API = "https://api.github.com/repos/" + GITHUB_REPO + "/releases/latest";
    private static final String APK_FILE_NAME = "VisionOS-update.apk";

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile boolean busy = false;

    public static void checkAndInstall(final Activity activity) {
        if (busy) {
            toast(activity, "Already checking for updates...");
            return;
        }
        busy = true;
        toast(activity, "Checking GitHub for updates...");

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String currentVersion = getCurrentVersion(activity);
                    String json = httpGetText(LATEST_RELEASE_API);
                    JSONObject release = new JSONObject(json);
                    String tagName = release.optString("tag_name", "").trim();
                    String remoteVersion = normalizeVersion(tagName);

                    String apkUrl = findApkDownloadUrl(release);
                    if (apkUrl == null) {
                        toast(activity, "No VisionOS.apk found in latest release");
                        return;
                    }

                    if (!remoteVersion.isEmpty() && remoteVersion.equals(normalizeVersion(currentVersion))) {
                        toast(activity, "VisionOS v" + currentVersion + " is up to date");
                        return;
                    }

                    toast(activity, "Downloading v" + (remoteVersion.isEmpty() ? tagName : remoteVersion) + "...");
                    File outFile = new File(activity.getFilesDir(), APK_FILE_NAME);
                    downloadFile(apkUrl, outFile);

                    MAIN.post(new Runnable() {
                        @Override
                        public void run() {
                            promptInstall(activity);
                        }
                    });
                } catch (Exception e) {
                    String msg = e.getMessage();
                    if (msg != null && msg.contains("HTTP 404")) {
                        toast(activity, "No GitHub release published yet (" + GITHUB_REPO + ")");
                    } else {
                        toast(activity, "Update failed: " + (msg != null ? msg : "Network error"));
                    }
                } finally {
                    busy = false;
                }
            }
        }).start();
    }

    private static void promptInstall(Activity activity) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    && !activity.getPackageManager().canRequestPackageInstalls()) {
                toast(activity, "Allow 'Install unknown apps' for VisionOS, then tap Update again");
                Intent perm = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + activity.getPackageName()));
                perm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                activity.startActivity(perm);
                return;
            }

            Uri uri = ApkFileProvider.getUriForApk(APK_FILE_NAME);
            Intent install = new Intent(Intent.ACTION_VIEW);
            install.setDataAndType(uri, "application/vnd.android.package-archive");
            install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(install);
        } catch (Exception e) {
            toast(activity, "Could not launch installer");
        }
    }

    private static String findApkDownloadUrl(JSONObject release) {
        JSONArray assets = release.optJSONArray("assets");
        if (assets == null) return null;
        String fallback = null;
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.optJSONObject(i);
            if (asset == null) continue;
            String name = asset.optString("name", "");
            String url = asset.optString("browser_download_url", "");
            if (name.equalsIgnoreCase("VisionOS.apk") && !url.isEmpty()) {
                return url;
            }
            if (name.toLowerCase().endsWith(".apk") && !url.isEmpty() && fallback == null) {
                fallback = url;
            }
        }
        return fallback;
    }

    private static String httpGetText(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("Accept", "application/vnd.github+json");
        conn.setRequestProperty("User-Agent", "VisionOS-Projector-Updater");
        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) {
            conn.disconnect();
            throw new Exception("HTTP " + code);
        }
        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            sb.append(line);
        }
        br.close();
        conn.disconnect();
        return sb.toString();
    }

    private static void downloadFile(String urlStr, File dest) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setInstanceFollowRedirects(true);
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(30000);
        conn.setRequestProperty("User-Agent", "VisionOS-Projector-Updater");
        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) {
            conn.disconnect();
            throw new Exception("Download HTTP " + code);
        }
        File tmp = new File(dest.getParentFile(), dest.getName() + ".tmp");
        InputStream in = conn.getInputStream();
        FileOutputStream out = new FileOutputStream(tmp);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            out.write(buf, 0, n);
        }
        out.flush();
        out.close();
        in.close();
        conn.disconnect();
        if (dest.exists()) dest.delete();
        if (!tmp.renameTo(dest)) {
            throw new Exception("Failed to save APK");
        }
    }

    private static String getCurrentVersion(Context ctx) {
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return pi.versionName != null ? pi.versionName : "0";
        } catch (Exception e) {
            return "0";
        }
    }

    private static String normalizeVersion(String v) {
        if (v == null) return "";
        v = v.trim();
        if (v.startsWith("v") || v.startsWith("V")) {
            v = v.substring(1);
        }
        return v;
    }

    private static void toast(final Context ctx, final String msg) {
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
