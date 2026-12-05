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
    }

    public static String get(String k, String d) {
        return sp == null ? d : sp.getString(k, d);
    }

    public static void put(String k, String v) {
        if (sp != null) sp.edit().putString(k, v).apply();
    }

    public static String token() { return get("token", ""); }
    public static void setToken(String t) { put("token", t == null ? "" : t); }
    public static String base() { return get("base", "https://pic.lqxhome.xyz"); }
    public static void setBase(String b) { put("base", b); }

    public static void toast(final String s) {
        UI.post(new Runnable() {
            @Override public void run() {
                Toast.makeText(I, s, Toast.LENGTH_SHORT).show();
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
                } catch (final Exception e) {
                    if (err != null) UI.post(new Runnable() {
                        @Override public void run() { err.on(e); }
                    });
                }
            }
        });
    }
}
