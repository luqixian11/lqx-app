package xyz.lqxhome.app;

import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** 应用内更新：查版本 → 下载 APK → 用系统安装器装上。 */
public class UpdateManager {

    private static long lastCheck = 0;

    public static int versionCode(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    public static String versionName(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    /** 进 App 自动查一次（6 小时内不重复）。 */
    public static void autoCheck(final android.app.Activity act) {
        if (System.currentTimeMillis() - lastCheck < 6 * 3600 * 1000L) return;
        lastCheck = System.currentTimeMillis();
        check(act, false);
    }

    public static void check(final android.app.Activity act, final boolean manual) {
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.get("/version.json");
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) {
                final int code = o.optInt("versionCode", 0);
                final String ver = o.optString("versionName");
                final String url = o.optString("url");
                final String notes = o.optString("notes");
                int now = versionCode(act);
                if (code > now && !url.isEmpty()) {
                    prompt(act, ver, notes, url);
                } else if (manual) {
                    App.toast("已是最新版 " + versionName(act));
                }
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) {
                if (manual) App.toast(e.getMessage());
            }
        });
    }

    private static void prompt(final android.app.Activity act, String ver, String notes, final String url) {
        String msg = "新版本 " + ver + "（当前 " + versionName(act) + "）\n\n"
                + (notes == null || notes.isEmpty() ? "" : notes);
        new AlertDialog.Builder(act)
                .setTitle("有新版本")
                .setMessage(msg)
                .setPositiveButton("立即更新", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { downloadAndInstall(act, url); }
                })
                .setNegativeButton("以后再说", null)
                .show();
    }

    private static void downloadAndInstall(final android.app.Activity act, final String url) {
        App.toast("开始下载更新…");
        App.bg(new App.Task<File>() {
            @Override public File run() throws Exception {
                File out = new File(act.getFilesDir(), "update.apk");
                if (out.exists() && !out.delete()) throw new Exception("旧文件清不掉");
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(60000);
                InputStream in = c.getInputStream();
                FileOutputStream fos = new FileOutputStream(out);
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                fos.close();
                in.close();
                c.disconnect();
                if (out.length() < 10240) throw new Exception("下载的文件不对");
                return out;
            }
        }, new App.Cb<File>() {
            @Override public void on(File f) {
                try {
                    install(act, f);
                } catch (Exception e) {
                    App.toast("安装失败：" + e.getMessage());
                }
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) {
                App.toast("下载失败：" + e.getMessage());
            }
        });
    }

    /** Android 自带的 PackageInstaller，不需要 FileProvider。 */
    private static void install(Context ctx, File apk) throws Exception {
        PackageInstaller pi = ctx.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams sp =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        int id = pi.createSession(sp);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            FileInputStream in = new FileInputStream(apk);
            OutputStream out = s.openWrite("base.apk", 0, apk.length());
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.close();
            in.close();
            s.fsync(out);
            Intent status = new Intent(ctx, InstallReceiver.class);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            s.commit(PendingIntent.getBroadcast(ctx, id, status, flags).getIntentSender());
        }
    }
}
