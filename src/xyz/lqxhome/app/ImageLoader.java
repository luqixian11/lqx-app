package xyz.lqxhome.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** 自带的内存图片缓存：不依赖任何第三方库。 */
public class ImageLoader {

    private static final LruCache<String, Bitmap> CACHE;
    static {
        int max = (int) (Runtime.getRuntime().maxMemory() / 8);
        CACHE = new LruCache<String, Bitmap>(Math.max(4 * 1024 * 1024, max)) {
            @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
        };
    }

    public static void load(final ImageView iv, final String url, final boolean circle) {
        if (iv == null) return;
        iv.setTag(url);
        if (url == null || url.isEmpty()) { iv.setImageDrawable(null); return; }
        Bitmap hit = CACHE.get(url);
        if (hit != null) { iv.setImageBitmap(circle ? round(hit) : hit); return; }

        iv.setImageDrawable(null);
        App.POOL.execute(new Runnable() {
            @Override public void run() {
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    c.setConnectTimeout(12000);
                    c.setReadTimeout(25000);
                    c.setRequestProperty("User-Agent", "LqxApp/1.0");
                    InputStream in = c.getInputStream();
                    Bitmap b = BitmapFactory.decodeStream(in);
                    in.close();
                    c.disconnect();
                    if (b == null) return;
                    // 太大就缩一下，省内存
                    if (b.getWidth() > 1080) {
                        float s = 1080f / b.getWidth();
                        Bitmap small = Bitmap.createScaledBitmap(b, 1080,
                                Math.max(1, (int) (b.getHeight() * s)), true);
                        if (small != b) { b.recycle(); b = small; }
                    }
                    CACHE.put(url, b);
                    final Bitmap fin = circle ? round(b) : b;
                    App.UI.post(new Runnable() {
                        @Override public void run() {
                            if (url.equals(iv.getTag())) iv.setImageBitmap(fin);
                        }
                    });
                } catch (Exception ignored) { }
            }
        });
    }

    public static Bitmap round(Bitmap src) {
        int s = Math.min(src.getWidth(), src.getHeight());
        Bitmap out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        canvas.drawCircle(s / 2f, s / 2f, s / 2f, p);
        return out;
    }
}
