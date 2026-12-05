package xyz.lqxhome.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 手写 UI 的小工具：dp、圆角背景、常用控件。 */
public class Ui {

    public static final int BG = 0xFF0B0D11;
    public static final int CARD = 0xFF161A21;
    public static final int CARD2 = 0xFF1C222B;
    public static final int LINE = 0xFF242A34;
    public static final int FG = 0xFFE9EDF4;
    public static final int FG2 = 0xFFC3CCDA;
    public static final int DIM = 0xFF8B95A6;
    public static final int DIM2 = 0xFF5F6A7D;
    public static final int ACC = 0xFF7FB2FF;
    public static final int ACC_SOFT = 0xFF1B2A44;
    public static final int PINK = 0xFFFF7FA8;

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics());
    }

    public static int sp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v,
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
        if (bold) t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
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

    /** 头像：有图显示图片，没图显示首字。 */
    public static android.widget.FrameLayout avatar(Context c, String url, String name, int sizeDp) {
        android.widget.FrameLayout box = new android.widget.FrameLayout(c);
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
        GradientDrawable d = box(c, ACC_SOFT, 20, 0, 0);
        t.setBackground(d);
        t.setPadding(dp(c, 7), dp(c, 2), dp(c, 7), dp(c, 2));
        LinearLayout.LayoutParams p = lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        p.leftMargin = dp(c, 6);
        t.setLayoutParams(p);
        return t;
    }

    public static int color(String hex) {
        return Color.parseColor(hex);
    }
}
