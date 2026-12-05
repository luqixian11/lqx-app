package xyz.lqxhome.app;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 我的：资料、身份牌、我的帖子、官方通知群、退出。 */
public class MePage implements MainActivity.Page {

    private final MainActivity act;
    private final ScrollView root;
    private final LinearLayout box;
    private LinearLayout badgeRow;
    private JSONObject me;

    public MePage(MainActivity a) {
        act = a;
        root = new ScrollView(a);
        root.setBackgroundColor(Ui.BG);
        box = Ui.col(a);
        box.setPadding(Ui.dp(a, 16), Ui.dp(a, 18), Ui.dp(a, 16), Ui.dp(a, 28));
        root.addView(box);
    }

    @Override public View root() { return root; }

    @Override public void refresh() { load(); }

    private void load() {
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.get("/api/app/me");
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) { render(o); }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) {
                if (e instanceof Api.Err && ((Api.Err) e).code == 401) {
                    App.setToken("");
                    act.startActivity(new Intent(act, AuthActivity.class));
                    act.finish();
                }
                App.toast(e.getMessage());
            }
        });
    }

    private void render(JSONObject o) {
        me = o.optJSONObject("user");
        if (me == null) return;
        box.removeAllViews();

        LinearLayout head = Ui.row(act);
        head.addView(Ui.avatar(act, me.optString("avatar"), me.optString("nickname"), 62));
        LinearLayout info = Ui.col(act);
        LinearLayout.LayoutParams ip = Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        ip.leftMargin = Ui.dp(act, 12);
        head.addView(info, ip);
        LinearLayout nr = Ui.row(act);
        nr.addView(Ui.tv(act, me.optString("nickname"), Ui.FG, 18, true));
        String b = me.optString("badge");
        if (!b.isEmpty()) nr.addView(Ui.badge(act, b));
        info.addView(nr);
        info.addView(Ui.tv(act, "@" + me.optString("username"), Ui.DIM, 12.5f, false));
        box.addView(head);

        LinearLayout stats = Ui.row(act);
        LinearLayout.LayoutParams sp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        sp.topMargin = Ui.dp(act, 16);
        stats.setBackground(Ui.box(act, Ui.CARD, 14, Ui.LINE, 1));
        stats.setPadding(Ui.dp(act, 16), Ui.dp(act, 12), Ui.dp(act, 16), Ui.dp(act, 12));
        stats.addView(stat("关注", o.optInt("following")));
        stats.addView(stat("粉丝", o.optInt("followers")));
        box.addView(stats, sp);

        box.addView(sectionTitle("身份牌", 22));

        badgeRow = Ui.row(act);
        badgeRow.setPadding(0, Ui.dp(act, 8), 0, 0);
        for (final String bg : AuthActivity.BADGES) {
            final TextView chip = chip(bg, bg.equals(b));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { setBadge(bg); }
            });
            badgeRow.addView(chip);
        }
        box.addView(badgeRow);

        JSONArray posts = o.optJSONArray("posts");
        int n = posts == null ? 0 : posts.length();
        box.addView(sectionTitle("我的帖子 · " + n, 24));
        if (n == 0) {
            box.addView(Ui.tv(act, "还没发过帖子", Ui.DIM2, 13, false));
        } else {
            for (int i = 0; i < n; i++) {
                final JSONObject p = posts.optJSONObject(i);
                if (p == null) continue;
                View card = PostCard.build(act, p, null);
                card.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Intent it = new Intent(act, PostActivity.class);
                        it.putExtra("post_id", p.optInt("id"));
                        act.startActivity(it);
                    }
                });
                LinearLayout.LayoutParams cp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                cp.topMargin = Ui.dp(act, 10);
                box.addView(card, cp);
            }
        }

        box.addView(sectionTitle("设置", 24));
        box.addView(rowItem("官方通知群", "QQ 1139043203", new View.OnClickListener() {
            @Override public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("qq", "1139043203"));
                App.toast("群号已复制：1139043203");
            }
        }));
        box.addView(rowItem("崩溃日志", "上次闪退的堆栈", new View.OnClickListener() {
            @Override public void onClick(View v) {
                String log = App.lastCrash();
                new AlertDialog.Builder(act)
                        .setTitle("上次崩溃日志")
                        .setMessage(log.isEmpty() ? "没有记录，说明最近一次是正常退出的" : log)
                        .setPositiveButton("知道了", null)
                        .show();
            }
        }));
        box.addView(rowItem("服务器", App.base(), new View.OnClickListener() {
            @Override public void onClick(View v) { editBase(); }
        }));
        box.addView(rowItem("退出登录", "", new View.OnClickListener() {
            @Override public void onClick(View v) { logout(); }
        }));
    }

    private View stat(String label, int value) {
        LinearLayout c = Ui.col(act);
        c.addView(Ui.tv(act, String.valueOf(value), Ui.FG, 17, true));
        c.addView(Ui.tv(act, label, Ui.DIM2, 11.5f, false));
        LinearLayout.LayoutParams lp = Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        c.setLayoutParams(lp);
        return c;
    }

    private TextView sectionTitle(String t, int topDp) {
        TextView tv = Ui.tv(act, t, Ui.DIM, 12.5f, false);
        LinearLayout.LayoutParams lp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(act, topDp);
        tv.setLayoutParams(lp);
        return tv;
    }

    private View rowItem(String k, String v, View.OnClickListener l) {
        LinearLayout row = Ui.row(act);
        row.setBackground(Ui.box(act, Ui.CARD, 12, Ui.LINE, 1));
        row.setPadding(Ui.dp(act, 14), Ui.dp(act, 14), Ui.dp(act, 14), Ui.dp(act, 14));
        LinearLayout.LayoutParams rp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.topMargin = Ui.dp(act, 8);
        row.setLayoutParams(rp);
        row.addView(Ui.tv(act, k, Ui.FG2, 13.5f, false),
                Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        if (!v.isEmpty()) row.addView(Ui.tv(act, v, Ui.DIM2, 12.5f, false));
        row.addView(Ui.tv(act, "›", Ui.DIM2, 16, false));
        row.setOnClickListener(l);
        return row;
    }

    private TextView chip(String text, boolean on) {
        TextView t = Ui.tv(act, text, on ? Ui.ACC : Ui.DIM, 13, false);
        t.setPadding(Ui.dp(act, 15), Ui.dp(act, 7), Ui.dp(act, 15), Ui.dp(act, 7));
        t.setBackground(Ui.box(act, on ? Ui.ACC_SOFT : Ui.CARD2, 20,
                on ? Ui.ACC : Ui.LINE, 1));
        LinearLayout.LayoutParams lp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = Ui.dp(act, 8);
        t.setLayoutParams(lp);
        return t;
    }

    private void setBadge(final String bg) {
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                JSONObject b = new JSONObject();
                b.put("badge", bg);
                return Api.post("/api/app/badge", b);
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) {
                App.toast("身份牌改好了");
                load();
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) { App.toast(e.getMessage()); }
        });
    }

    private void logout() {
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.post("/api/app/logout", null);
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) { go(); }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) { go(); }
        });
    }

    private void go() {
        App.setToken("");
        act.startActivity(new Intent(act, AuthActivity.class));
        act.finish();
    }

    private void editBase() {
        final EditText e = new EditText(act);
        e.setText(App.base());
        e.setSingleLine(true);
        e.setTextColor(Ui.FG);
        new AlertDialog.Builder(act)
                .setTitle("服务器地址")
                .setView(e)
                .setPositiveButton("保存", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        String v = e.getText().toString().trim();
                        if (v.endsWith("/")) v = v.substring(0, v.length() - 1);
                        if (!v.isEmpty()) App.setBase(v);
                        load();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }
}
