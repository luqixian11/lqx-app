package xyz.lqxhome.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

/** 主界面：顶栏 + 内容 + 底部四栏（首页 / 私信 / 发布 / 我的）。 */
public class MainActivity extends Activity {

    public interface Page {
        View root();
        void refresh();
    }

    private FrameLayout content;
    private LinearLayout bar;
    private final TextView[] icons = new TextView[4];
    private final TextView[] labels = new TextView[4];
    private TextView dmBadge;
    private final Page[] pages = new Page[4];
    private int current = -1;
    private final Handler handler = new Handler();
    private int unread;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        App.ensure(this);
        Ui.applyFromPrefs(this);
        if (App.token().isEmpty()) {
            startActivity(new Intent(this, AuthActivity.class));
            finish();
            return;
        }
        build();
        show(0);
        startPolling();
        UpdateManager.autoCheck(this);
    }

    private void build() {
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        getWindow().setStatusBarColor(Ui.BG);

        // 顶栏
        LinearLayout top = Ui.row(this);
        top.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 8));
        TextView brand = Ui.tv(this, "校园墙", Ui.FG, 18, true);
        top.addView(brand, Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        top.addView(icon("🔍", new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SearchActivity.class));
            }
        }));
        LinearLayout mailWrap = Ui.col(this);
        mailWrap.setGravity(Gravity.CENTER);
        TextView mail = icon("✉", new View.OnClickListener() {
            @Override public void onClick(View v) { show(1); }
        });
        mailWrap.addView(mail);
        dmBadge = Ui.tv(this, "", 0xFFFFFFFF, 9, true);
        dmBadge.setBackground(Ui.box(this, 0xFFFF3B30, 20, 0, 0));
        dmBadge.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
        dmBadge.setVisibility(View.GONE);
        LinearLayout.LayoutParams bp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        bp.leftMargin = -Ui.dp(this, 10);
        mailWrap.addView(dmBadge, bp);
        top.addView(mailWrap);

        top.addView(text("赞赏", new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, RewardActivity.class));
            }
        }));
        top.addView(text(Ui.themeName(this).equals("亮色") ? "☀" : "◐", new View.OnClickListener() {
            @Override public void onClick(View v) { toggleTheme(); }
        }));
        top.addView(text("＋", new View.OnClickListener() {
            @Override public void onClick(View v) { show(2); }
        }));
        root.addView(top, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        content = new FrameLayout(this);
        root.addView(content, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        bar = Ui.row(this);
        bar.setBackgroundColor(Ui.CARD);
        bar.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 8));
        String[] ic = {"▤", "✉", "＋", "◉"};
        String[] tx = {"首页", "私信", "发布", "我的"};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout item = Ui.col(this);
            item.setGravity(Gravity.CENTER);
            icons[i] = Ui.tv(this, ic[i], Ui.DIM, 18, false);
            labels[i] = Ui.tv(this, tx[i], Ui.DIM2, 10.5f, false);
            icons[i].setGravity(Gravity.CENTER);
            labels[i].setGravity(Gravity.CENTER);
            item.addView(icons[i]);
            item.addView(labels[i]);
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { show(idx); }
            });
            bar.addView(item, Ui.lp(0, Ui.dp(this, 46), 1));
        }
        root.addView(bar, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        setContentView(root);
    }

    private TextView icon(String s, View.OnClickListener l) {
        TextView t = Ui.tv(this, s, Ui.FG2, 17, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        t.setOnClickListener(l);
        return t;
    }

    private TextView text(String s, View.OnClickListener l) {
        TextView t = Ui.tv(this, s, Ui.DIM, 13, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(this, 9), Ui.dp(this, 6), Ui.dp(this, 9), Ui.dp(this, 6));
        t.setOnClickListener(l);
        return t;
    }

    private void toggleTheme() {
        int mode = App.themeMode();
        int next = mode == Ui.THEME_AUTO ? Ui.THEME_LIGHT
                : mode == Ui.THEME_LIGHT ? Ui.THEME_DARK : Ui.THEME_AUTO;
        App.setThemeMode(next);
        recreate();
    }

    private void show(int idx) {
        if (current == idx) {
            if (pages[idx] != null) pages[idx].refresh();
            return;
        }
        current = idx;
        content.removeAllViews();
        if (pages[idx] == null) {
            switch (idx) {
                case 0: pages[idx] = new FeedPage(this); break;
                case 1: pages[idx] = new MessagesPage(this); break;
                case 2: pages[idx] = new ComposePage(this); break;
                default: pages[idx] = new MePage(this); break;
            }
        }
        content.addView(pages[idx].root(), Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT));
        pages[idx].refresh();
        for (int i = 0; i < 4; i++) {
            boolean on = i == idx;
            icons[i].setTextColor(on ? Ui.ACC : Ui.DIM);
            labels[i].setTextColor(on ? Ui.ACC : Ui.DIM2);
        }
    }

    public void showMessages() { show(1); }

    public void onPosted() {
        if (pages[0] != null) pages[0].refresh();
        show(0);
        App.toast("发好了");
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == ComposePage.REQ_PICK && res == RESULT_OK
                && pages[2] instanceof ComposePage) {
            ((ComposePage) pages[2]).onPickResult(data);
        }
        if (req == ComposePage.REQ_AVATAR && res == RESULT_OK
                && pages[3] instanceof MePage) {
            ((MePage) pages[3]).onAvatarPicked(data);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        App.ensure(this);
        if (App.token().isEmpty()) {
            startActivity(new Intent(this, AuthActivity.class));
            finish();
            return;
        }
        if (current >= 0 && pages[current] != null) pages[current].refresh();
        pollUnread();
    }

    private void startPolling() {
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                pollUnread();
                handler.postDelayed(this, 20000);
            }
        }, 20000);
    }

    private void pollUnread() {
        if (App.token().isEmpty()) return;
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.get("/api/app/me");
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) { setUnread(o.optInt("unread_dm")); }
        }, null);
    }

    public void setUnread(int n) {
        unread = n;
        if (dmBadge == null) return;
        if (n <= 0) {
            dmBadge.setVisibility(View.GONE);
        } else {
            dmBadge.setText(n > 99 ? "99+" : String.valueOf(n));
            dmBadge.setVisibility(View.VISIBLE);
        }
    }

    public int unread() { return unread; }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
