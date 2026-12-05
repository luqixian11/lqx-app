package xyz.lqxhome.app;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 全局：配置、线程池、主线程回调。 */
public class App extends Application {

    public static final ExecutorService POOL = Executors.newFixedThreadPool(4);
    public static final Handler UI = new Handler(Looper.getMainLooper());
    public static App I;
    private static SharedPreferences sp;

    @Override
    public void onCreate() {
        super.onCreate();
        I = this;
        sp = getSharedPreferences("lqx", Context.MODE_PRIVATE);
        installCrashHandler();
    }

    /** 万一有的机型没走 Application，Activity 里调一下也能把配置拿回来。 */
    public static void ensure(Context c) {
        if (sp == null && c != null) {
            Context app = c.getApplicationContext();
            if (app instanceof App) I = (App) app;
            sp = app.getSharedPreferences("lqx", Context.MODE_PRIVATE);
        }
    }

    /** 崩溃时把堆栈写到 filesDir/crash.log，下次能在「我的 → 崩溃日志」里看到。 */
    private void installCrashHandler() {
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override public void uncaughtException(Thread t, Throwable e) {
                try {
                    java.io.StringWriter sw = new java.io.StringWriter();
                    e.printStackTrace(new java.io.PrintWriter(sw));
                    String head = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                            java.util.Locale.CHINA).format(new java.util.Date());
                    java.io.FileWriter w = new java.io.FileWriter(
                            new java.io.File(getFilesDir(), "crash.log"), false);
                    w.write(head + "\n" + sw.toString());
                    w.close();
                } catch (Throwable ignored) { }
                if (prev != null) prev.uncaughtException(t, e);
            }
        });
    }

    public static String lastCrash() {
        try {
            if (I == null) return "";
            java.io.File f = new java.io.File(I.getFilesDir(), "crash.log");
            if (!f.exists()) return "";
            java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader(f));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            r.close();
            return sb.length() > 4000 ? sb.substring(0, 4000) : sb.toString();
        } catch (Throwable e) {
            return "";
        }
    }

    public static String get(String k, String d) {
        return sp == null ? d : sp.getString(k, d);
    }

    public static void put(String k, String v) {
        if (sp != null) sp.edit().putString(k, v).apply();
    }

    public static String token() { return get("token", ""); }
    public static void setToken(String t) { put("token", t == null ? "" : t); }
    public static int themeMode() { return Integer.parseInt(get("theme", "0")); }
    public static void setThemeMode(int m) { put("theme", String.valueOf(m)); }
    public static String base() { return get("base", "https://pic.lqxhome.xyz"); }
    public static void setBase(String b) { put("base", b); }

    public static void toast(final String s) {
        UI.post(new Runnable() {
            @Override public void run() {
                if (I == null) return;
                try { Toast.makeText(I, s, Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) { }
            }
        });
    }

    public interface Cb<T> { void on(T v); }
    public interface Task<T> { T run() throws Exception; }


    public static <T> void bg(final Task<T> task, final Cb<T> ok, final Cb<Exception> err) {
        POOL.execute(new Runnable() {
            @Override public void run() {
                try {
                    final T v = task.run();
                    if (ok != null) UI.post(new Runnable() {
                        @Override public void run() { ok.on(v); }
                    });
                } catch (final Throwable t) {
                    final Exception e = (t instanceof Exception) ? (Exception) t
                            : new RuntimeException(t);
                    if (err != null) UI.post(new Runnable() {
                        @Override public void run() { err.on(e); }
                    });
                }
            }
        });
    }
}
