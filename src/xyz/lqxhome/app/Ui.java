package xyz.lqxhome.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 手写 UI：dp / 圆角 / 常用控件 / 双主题调色板。 */
public class Ui {

    // 主题模式
    public static final int THEME_AUTO = 0;
    public static final int THEME_LIGHT = 1;
    public static final int THEME_DARK = 2;

    // 当前调色板（applyTheme 后变化，Activity 需要 recreate 才生效）
    public static int BG, CARD, CARD2, LINE, FG, FG2, DIM, DIM2, ACC, ACC_SOFT, PINK, ACC_INK;

    static { applyMode(THEME_DARK); }

    public static void applyMode(int mode) {
        if (mode == THEME_LIGHT) {
            BG = 0xFFF5F6F8;
            CARD = 0xCCFFFFFF;      // 白玻璃
            CARD2 = 0xCCF0F2F5;
            LINE = 0xFFE3E6EB;
            FG = 0xFF16191F; FG2 = 0xFF3D4553; DIM = 0xFF6B7280; DIM2 = 0xFF9AA1AE;
            ACC = 0xFF2F6FED; ACC_SOFT = 0xFFE7EFFD; PINK = 0xFFE35C86; ACC_INK = 0xFFFFFFFF;
        } else {
            BG = 0xFF0B0D11;
            CARD = 0xA8151A21;      // 半透明卡片，模拟磨砂玻璃
            CARD2 = 0xCC1C222B;
            LINE = 0xFF242A34;
            FG = 0xFFE9EDF4; FG2 = 0xFFC3CCDA; DIM = 0xFF8B95A6; DIM2 = 0xFF5F6A7D;
            ACC = 0xFF7FB2FF; ACC_SOFT = 0xFF1B2A44; PINK = 0xFFFF7FA8; ACC_INK = 0xFF06101F;
        }
    }

    /** 根据设置里的模式（跟随系统/亮/暗）选调色板。 */
    public static void applyFromPrefs(Context c) {
        int mode = Integer.parseInt(App.get("theme", String.valueOf(THEME_AUTO)));
        boolean systemLight = (c.getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_NO;
        int real = mode == THEME_AUTO ? (systemLight ? THEME_LIGHT : THEME_DARK) : mode;
        applyMode(real);
    }

    public static String themeName(Context c) {
        int mode = Integer.parseInt(App.get("theme", String.valueOf(THEME_AUTO)));
        return mode == THEME_LIGHT ? "亮色" : mode == THEME_DARK ? "暗色" : "跟随系统";
    }

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics());
    }

    public static GradientDrawable box(Context c, int fill, float radiusDp,
                                       int stroke, float strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(c, radiusDp));
        if (stroke != 0) d.setStroke(dp(c, strokeDp), stroke);
        return d;
    }

    public static TextView tv(Context c, String text, int color, float sizeSp, boolean bold) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextColor(color);
        t.setTextSize(sizeSp);
        if (bold) t.setTypeface(t.getTypeface(), Typeface.BOLD);
        return t;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    public static View line(Context c) {
        View v = new View(c);
        v.setBackgroundColor(LINE);
        v.setLayoutParams(lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(c, 1)));
        return v;
    }

    public static View space(Context c, int hDp) {
        View v = new View(c);
        v.setLayoutParams(lp(1, dp(c, hDp)));
        return v;
    }

    public static FrameLayout avatar(Context c, String url, String name, int sizeDp) {
        FrameLayout box = new FrameLayout(c);
        int s = dp(c, sizeDp);
        box.setLayoutParams(lp(s, s));
        TextView ph = tv(c, name == null || name.isEmpty() ? "?" : name.substring(0, 1),
                FG2, sizeDp * 0.42f, true);
        ph.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF3C4A63, 0xFF28313F});
        bg.setShape(GradientDrawable.OVAL);
        ph.setBackground(bg);
        box.addView(ph, lp(s, s));
        if (url != null && !url.isEmpty()) {
            android.widget.ImageView iv = new android.widget.ImageView(c);
            iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            box.addView(iv, lp(s, s));
            ImageLoader.load(iv, url, true);
        }
        return box;
    }

    public static TextView badge(Context c, String text) {
        TextView t = tv(c, text, ACC, 10.5f, false);
        t.setBackground(box(c, ACC_SOFT, 20, 0, 0));
        t.setPadding(dp(c, 7), dp(c, 2), dp(c, 7), dp(c, 2));
        LinearLayout.LayoutParams p = lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        p.leftMargin = dp(c, 6);
        t.setLayoutParams(p);
        return t;
    }

    /** 给 TextView/按钮加外发光阴影（模拟玻璃高光）。 */
    public static void glow(android.view.View v, int color, float radiusDp) {
        float r = dp(v.getContext(), radiusDp);
        v.setLayerType(android.view.View.LAYER_TYPE_SOFTWARE, null);
        android.graphics.Paint p = new android.graphics.Paint();
        p.setShadowLayer(r, 0, r * 0.35f, color);
        if (v instanceof TextView) {
            ((TextView) v).setShadowLayer(r, 0, r * 0.35f, color);
        }
    }

    public static TextView chip(Context c, String text, boolean on) {
        TextView t = tv(c, text, on ? ACC : DIM, 13, false);
        t.setPadding(dp(c, 15), dp(c, 7), dp(c, 15), dp(c, 7));
        t.setBackground(box(c, on ? ACC_SOFT : CARD2, 20, on ? ACC : LINE, 1));
        LinearLayout.LayoutParams lp = lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(c, 8);
        t.setLayoutParams(lp);
        return t;
    }

    public static void styleChip(TextView t, boolean on) {
        t.setTextColor(on ? ACC : DIM);
        t.setBackground(box(t.getContext(), on ? ACC_SOFT : CARD2, 20, on ? ACC : LINE, 1));
    }

    public static int color(String hex) {
        return Color.parseColor(hex);
    }
}
