package xyz.lqxhome.app;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

/** 信息流卡片：与网页 .card 结构一致（角标 / 图或文字 / 作者行 / 操作行）。 */
public class PostCard {

    public interface Host {
        void openPost(int id);
        void onChanged();
    }

    public static View build(final Context c, final JSONObject p, int widthPx, final Host host) {
        final int pid = p.optInt("id");
        boolean anon = p.optBoolean("is_anon");
        boolean pinned = p.optBoolean("is_pinned");

        LinearLayout card = Ui.col(c);
        card.setBackground(Ui.box(c, Ui.CARD, 16, Ui.LINE, 1));
        LinearLayout.LayoutParams clp = Ui.lp(widthPx, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.setMargins(Ui.dp(c, 5), Ui.dp(c, 5), Ui.dp(c, 5), Ui.dp(c, 5));
        card.setLayoutParams(clp);

        // 图片 / 文字（角标浮在左上角，跟网页一样）
        FrameLayout media = new FrameLayout(c);
        if ("image".equals(p.optString("kind"))) {
            int w = Math.max(1, p.optInt("width", 3));
            int h = Math.max(1, p.optInt("height", 4));
            float ratio = (float) h / w;
            ratio = Math.max(0.6f, Math.min(1.7f, ratio));
            ImageView iv = new ImageView(c);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackgroundColor(0xFF0A0C10);
            final String full = p.optString("image");
            iv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showImage(c, full); }
            });
            media.addView(iv, Ui.lp(widthPx, (int) (widthPx * ratio)));
            ImageLoader.load(iv, p.optString("thumb"), false);
        } else {
            TextView body = Ui.tv(c, p.optString("caption"), Ui.FG2, 13.5f, false);
            body.setPadding(Ui.dp(c, 11), Ui.dp(c, 11), Ui.dp(c, 11), Ui.dp(c, 8));
            body.setLineSpacing(Ui.dp(c, 3), 1f);
            media.addView(body, Ui.lp(widthPx, LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        // 角标（浮在图片/文字块左上角）
        if (pinned) {
            FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.START);
            fp.leftMargin = Ui.dp(c, 9);
            fp.topMargin = Ui.dp(c, 9);
            media.addView(pill(c, "公告", Ui.ACC, Ui.ACC_INK, 0, 0), fp);
        }
        if (anon) {
            FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.START);
            fp.leftMargin = Ui.dp(c, pinned ? 62 : 9);
            fp.topMargin = Ui.dp(c, 9);
            media.addView(pill(c, "匿名", Ui.CARD2, Ui.DIM, 0, 0), fp);
        }
        card.addView(media, Ui.lp(widthPx, LinearLayout.LayoutParams.WRAP_CONTENT));

        // caption（图片帖）
        if ("image".equals(p.optString("kind"))) {
            String cap = p.optString("caption");
            if (!cap.isEmpty()) {
                TextView t = Ui.tv(c, cap, Ui.FG2, 13, false);
                t.setPadding(Ui.dp(c, 11), Ui.dp(c, 8), Ui.dp(c, 11), 0);
                t.setLineSpacing(Ui.dp(c, 2), 1f);
                card.addView(t);
            }
        }

        // 作者行
        LinearLayout meta = Ui.row(c);
        meta.setPadding(Ui.dp(c, 10), Ui.dp(c, 8), Ui.dp(c, 10), Ui.dp(c, 4));
        meta.addView(Ui.avatar(c, p.optString("avatar"), p.optString("nickname"), 20));
        TextView who = Ui.tv(c, p.optString("nickname"), Ui.DIM, 12, false);
        LinearLayout.LayoutParams wp = Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        wp.leftMargin = Ui.dp(c, 5);
        meta.addView(who, wp);
        String badge = p.optString("badge");
        if (!badge.isEmpty() && !anon) meta.addView(Ui.badge(c, badge));
        TextView time = Ui.tv(c, p.optString("time"), Ui.DIM2, 10.5f, false);
        LinearLayout.LayoutParams tp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.leftMargin = Ui.dp(c, 4);
        meta.addView(time, tp);
        card.addView(meta);

        // 操作行
        LinearLayout acts = Ui.row(c);
        acts.setPadding(Ui.dp(c, 6), Ui.dp(c, 2), Ui.dp(c, 6), Ui.dp(c, 6));

        final TextView like = Ui.tv(c, (p.optBoolean("liked") ? "♥ " : "♡ ") + p.optInt("like_count"),
                p.optBoolean("liked") ? Ui.PINK : Ui.DIM, 12, false);
        like.setPadding(Ui.dp(c, 5), Ui.dp(c, 4), Ui.dp(c, 5), Ui.dp(c, 4));
        like.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleLike(c, pid, like); }
        });
        acts.addView(like);

        TextView cmt = Ui.tv(c, "💬 " + p.optInt("comment_count"), Ui.DIM, 12, false);
        cmt.setPadding(Ui.dp(c, 6), Ui.dp(c, 4), Ui.dp(c, 6), Ui.dp(c, 4));
        cmt.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (host != null) host.openPost(pid); }
        });
        acts.addView(cmt);

        TextView link = Ui.tv(c, "🔗", Ui.DIM2, 12, false);
        link.setPadding(Ui.dp(c, 6), Ui.dp(c, 4), Ui.dp(c, 6), Ui.dp(c, 4));
        link.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("link", p.optString("link")));
                App.toast("链接已复制");
            }
        });
        acts.addView(link);

        if (!p.optBoolean("mine")) {
            TextView rep = Ui.tv(c, "⚑", Ui.DIM2, 12, false);
            rep.setPadding(Ui.dp(c, 6), Ui.dp(c, 4), Ui.dp(c, 6), Ui.dp(c, 4));
            rep.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { report(c, pid); }
            });
            acts.addView(rep);
        } else {
            TextView del = Ui.tv(c, "✕", Ui.DIM2, 12, false);
            del.setPadding(Ui.dp(c, 6), Ui.dp(c, 4), Ui.dp(c, 6), Ui.dp(c, 4));
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(final View v) {
                    new AlertDialog.Builder(c).setMessage("删掉这条帖子？")
                            .setPositiveButton("删", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface d, int w) { doDelete(c, pid, host); }
                            }).setNegativeButton("算了", null).show();
                }
            });
            acts.addView(del);
        }
        card.addView(acts);

        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (host != null) host.openPost(pid); }
        });
        return card;
    }

    /** 兼容旧调用。 */
    public static View build(Context c, JSONObject p, View.OnLongClickListener lc) {
        int w = c.getResources().getDisplayMetrics().widthPixels - Ui.dp(c, 44);
        return build(c, p, w, null);
    }

    private static TextView pill(Context c, String text, int bg, int fg,
                                 int leftDp, int topDp) {
        TextView t = Ui.tv(c, text, fg, 10.5f, true);
        t.setBackground(Ui.box(c, bg, 20, 0, 0));
        t.setPadding(Ui.dp(c, 8), Ui.dp(c, 2), Ui.dp(c, 8), Ui.dp(c, 2));
        LinearLayout.LayoutParams lp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(c, leftDp);
        lp.topMargin = Ui.dp(c, topDp);
        t.setLayoutParams(lp);
        return t;
    }

    private static void toggleLike(final Context c, int pid, final TextView tv) {
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.post("/api/app/like/" + pid, null);
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) {
                boolean liked = o.optBoolean("liked");
                tv.setText((liked ? "♥ " : "♡ ") + o.optInt("count"));
                tv.setTextColor(liked ? Ui.PINK : Ui.DIM);
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) { App.toast(e.getMessage()); }
        });
    }

    private static void report(final Context c, int pid) {
        final String[] reasons = {"人身攻击", "造谣", "泄露隐私", "广告", "其他"};
        new AlertDialog.Builder(c).setTitle("举报原因")
                .setItems(reasons, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        App.bg(new App.Task<JSONObject>() {
                            @Override public JSONObject run() throws Exception {
                                JSONObject b = new JSONObject();
                                b.put("reason", reasons[which]);
                                return Api.post("/api/app/report/" + pid, b);
                            }
                        }, new App.Cb<JSONObject>() {
                            @Override public void on(JSONObject o) { App.toast("收到，管理员会处理"); }
                        }, new App.Cb<Exception>() {
                            @Override public void on(Exception e) { App.toast(e.getMessage()); }
                        });
                    }
                }).show();
    }

    private static void doDelete(final Context c, int pid, final Host host) {
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.req("/api/app/post/" + pid, "DELETE", null);
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) {
                App.toast("删掉了");
                if (host != null) host.onChanged();
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) { App.toast(e.getMessage()); }
        });
    }

    /** 全屏看图。 */
    public static void showImage(Context c, String url) {
        if (url == null || url.isEmpty()) return;
        android.app.Dialog d = new android.app.Dialog(c,
                android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        ImageView iv = new ImageView(c);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setBackgroundColor(0xF2000000);
        d.setContentView(iv);
        ImageLoader.load(iv, url, false);
        iv.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { d.dismiss(); }
        });
        d.show();
    }

    public static int idOf(View v) {
        Object t = v.getTag();
        return t instanceof Integer ? (Integer) t : 0;
    }
}
