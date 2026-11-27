package org.flexstudios.expenses;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import androidx.core.content.pm.PackageInfoCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Self-update: versions.json on the public repo says what's latest; the APK comes from that
 * version's GitHub release. Download and progress stay in our UI; only the final install
 * confirmation is the system package installer.
 */
public class UpdateChecker {

    private static final String REPO = "https://github.com/Shashwat-Gupta57/Expenses";
    private static final String VERSIONS_URL = "https://raw.githubusercontent.com/Shashwat-Gupta57/Expenses/master/versions.json";

    private static boolean checkedThisSession = false;

    /** Release asset URL for a version, or null if the name could escape the release path. */
    static String apkUrl(String versionName) {
        if (versionName == null || !versionName.matches("[0-9A-Za-z.\\-]+") || versionName.contains("..")) return null;
        return REPO + "/releases/download/v" + versionName + "/Expenses.apk";
    }

    public static void check(Activity activity, boolean userInitiated) {
        if (!userInitiated && checkedThisSession) return;
        checkedThisSession = true;

        new Thread(() -> {
            JSONObject latest = null;
            try {
                latest = new JSONObject(new String(readAll(open(VERSIONS_URL)), "UTF-8"));
            } catch (Exception ignored) {}
            JSONObject info = latest;
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                long code = info != null ? info.optLong("versionCode", 0) : 0;
                String name = info != null ? info.optString("versionName", null) : null;
                String url = apkUrl(name);
                if (code <= BuildConfig.VERSION_CODE || url == null) {
                    if (userInitiated) Toast.makeText(activity, info == null ? "Couldn't check for updates"
                            : "You're on the latest version", Toast.LENGTH_SHORT).show();
                    return;
                }
                String notes = info.optString("notes", "");
                new MaterialAlertDialogBuilder(activity)
                        .setTitle("Update available · v" + name)
                        .setMessage(notes.isEmpty() ? "A new version of Expenses is ready." : notes)
                        .setPositiveButton("Update", (d, w) -> download(activity, url, code))
                        .setNegativeButton("Later", null)
                        .show();
            });
        }).start();
    }

    private static void download(Activity activity, String url, long expectedCode) {
        LinearProgressIndicator bar = new LinearProgressIndicator(activity);
        bar.setIndeterminate(true);
        TextView status = new TextView(activity);
        status.setText("Starting download…");
        status.setPadding(0, 0, 0, 24);
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (24 * activity.getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(status);
        box.addView(bar);

        AtomicBoolean cancelled = new AtomicBoolean(false);
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle("Downloading update")
                .setView(box)
                .setCancelable(false)
                .setNegativeButton("Cancel", (d, w) -> cancelled.set(true))
                .show();

        File dir = new File(activity.getCacheDir(), "updates");
        File part = new File(dir, "Expenses.apk.part");
        File apk = new File(dir, "Expenses.apk");

        new Thread(() -> {
            String error = null;
            try {
                if (!dir.exists() && !dir.mkdirs()) throw new IOException("no cache dir");
                HttpURLConnection conn = open(url);
                if (conn.getResponseCode() == 404) throw new IOException("This update is still being published. Try again in a few minutes.");
                long total = conn.getContentLengthLong();
                try (InputStream in = conn.getInputStream(); OutputStream out = new FileOutputStream(part)) {
                    byte[] buf = new byte[64 * 1024];
                    long done = 0;
                    int n, lastPct = -1;
                    while ((n = in.read(buf)) != -1) {
                        if (cancelled.get()) return;
                        out.write(buf, 0, n);
                        done += n;
                        int pct = total > 0 ? (int) (done * 100 / total) : -1;
                        if (pct != lastPct) {
                            lastPct = pct;
                            long d = done;
                            activity.runOnUiThread(() -> {
                                if (pct >= 0) { bar.setIndeterminate(false); bar.setProgressCompat(pct, true); }
                                status.setText(String.format("%.1f MB%s", d / 1048576.0,
                                        total > 0 ? String.format(" of %.1f MB", total / 1048576.0) : ""));
                            });
                        }
                    }
                }
                // Reject truncated downloads, error pages, or an APK that isn't the promised version of this app.
                PackageInfo pi = activity.getPackageManager().getPackageArchiveInfo(part.getPath(), 0);
                if (pi == null || !activity.getPackageName().equals(pi.packageName)
                        || PackageInfoCompat.getLongVersionCode(pi) != expectedCode) {
                    throw new IOException("The downloaded file isn't a valid update.");
                }
                if (apk.exists() && !apk.delete()) throw new IOException("couldn't replace old download");
                if (!part.renameTo(apk)) throw new IOException("couldn't save download");
            } catch (Exception e) {
                error = e.getMessage() != null && e.getMessage().contains(" ") ? e.getMessage() : "Download failed. Check your connection.";
                part.delete();
            }
            String err = error;
            activity.runOnUiThread(() -> {
                if (cancelled.get() || activity.isFinishing() || activity.isDestroyed()) return;
                dialog.dismiss();
                if (err != null) {
                    new MaterialAlertDialogBuilder(activity).setTitle("Update failed").setMessage(err)
                            .setPositiveButton("OK", null).show();
                    return;
                }
                new MaterialAlertDialogBuilder(activity)
                        .setTitle("Update ready")
                        .setMessage("Install the new version now? Your trips are kept.")
                        .setCancelable(false)
                        .setPositiveButton("Install", (d, w) -> install(activity, apk))
                        .setNegativeButton("Later", null)
                        .show();
            });
        }).start();
    }

    private static void install(Activity activity, File apk) {
        if (Build.VERSION.SDK_INT >= 26 && !activity.getPackageManager().canRequestPackageInstalls()) {
            new MaterialAlertDialogBuilder(activity)
                    .setTitle("Allow updates")
                    .setMessage("Android needs your permission for Expenses to install its own updates. Turn on \"Allow from this source\", then come back and tap Update again.")
                    .setPositiveButton("Open settings", (d, w) -> activity.startActivity(new Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + activity.getPackageName()))))
                    .setNegativeButton("Cancel", null)
                    .show();
            return;
        }
        Uri uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".fileprovider", apk);
        activity.startActivity(new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setUseCaches(false);
        return c; // GitHub release downloads redirect https→https, which HttpURLConnection follows
    }

    private static byte[] readAll(HttpURLConnection c) throws IOException {
        if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            return out.toByteArray();
        }
    }
}
