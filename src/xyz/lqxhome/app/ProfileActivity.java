package xyz.lqxhome.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 别人 / 自己的主页（网页 /u/<name>）：资料头 + 关注/私信 + 帖子瀑布流。 */
public class ProfileActivity extends Activity implements PostCard.Host {

    private String username;
    private LinearLayout box;
    private JSONObject data;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        App.ensure(this);
        Ui.applyFromPrefs(this);
        username = getIntent().getStringExtra("username");
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        getWindow().setStatusBarColor(Ui.BG);
        box = Ui.col(this);
        box.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 24));
        sv.addView(box);
        setContentView(sv);
        load();
    }

    private void load() {
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.get("/api/app/user/" + android.net.Uri.encode(username));
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) { data = o; render(o); }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) { App.toast(e.getMessage()); finish(); }
        });
    }

    private void render(JSONObject o) {
        box.removeAllViews();
        final JSONObject u = o.optJSONObject("user");
        if (u == null) return;

        LinearLayout bar = Ui.row(this);
        TextView back = Ui.tv(this, "‹ 返回", Ui.DIM, 13.5f, false);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        bar.addView(back);
        box.addView(bar);

        LinearLayout head = Ui.row(this);
        LinearLayout.LayoutParams hp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        hp.topMargin = Ui.dp(this, 12);
        head.addView(Ui.avatar(this, u.optString("avatar"), u.optString("nickname"), 64));
        LinearLayout info = Ui.col(this);
        LinearLayout.LayoutParams ip = Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        ip.leftMargin = Ui.dp(this, 12);
        head.addView(info, ip);
        LinearLayout nr = Ui.row(this);
        nr.addView(Ui.tv(this, u.optString("nickname"), Ui.FG, 18, true));
        if (!u.optString("badge").isEmpty()) nr.addView(Ui.badge(this, u.optString("badge")));
        info.addView(nr);
        info.addView(Ui.tv(this, "@" + u.optString("username"), Ui.DIM, 12, false));
        info.addView(Ui.tv(this, o.optInt("post_count", 0) + " 帖 · "
                + o.optInt("following") + " 关注 · " + o.optInt("followers") + " 粉丝",
                Ui.DIM, 12, false));
        box.addView(head, hp);

        if (!o.optBoolean("is_self")) {
            LinearLayout acts = Ui.row(this);
            LinearLayout.LayoutParams ap = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            ap.topMargin = Ui.dp(this, 12);
            final TextView follow = Ui.tv(this, o.optBoolean("i_follow") ? "已关注" : "关注",
                    o.optBoolean("i_follow") ? Ui.DIM : Ui.ACC, 13, true);
            follow.setGravity(Gravity.CENTER);
            follow.setBackground(Ui.box(this, o.optBoolean("i_follow") ? Ui.CARD2 : Ui.ACC_SOFT,
                    18, o.optBoolean("i_follow") ? Ui.LINE : Ui.ACC, 1));
            follow.setPadding(Ui.dp(this, 22), Ui.dp(this, 8), Ui.dp(this, 22), Ui.dp(this, 8));
            follow.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    App.bg(new App.Task<JSONObject>() {
                        @Override public JSONObject run() throws Exception {
                            return Api.post("/api/app/follow/" + u.optInt("id"), null);
                        }
                    }, new App.Cb<JSONObject>() {
                        @Override public void on(JSONObject r) {
                            boolean now = r.optBoolean("following");
                            follow.setText(now ? "已关注" : "关注");
                            follow.setTextColor(now ? Ui.DIM : Ui.ACC);
                            follow.setBackground(Ui.box(ProfileActivity.this,
                                    now ? Ui.CARD2 : Ui.ACC_SOFT, 18, now ? Ui.LINE : Ui.ACC, 1));
                        }
                    }, new App.Cb<Exception>() {
                        @Override public void on(Exception e) { App.toast(e.getMessage()); }
                    });
                }
            });
            acts.addView(follow);

            TextView dm = Ui.tv(this, "发私信", Ui.DIM, 12.5f, false);
            dm.setPadding(Ui.dp(this, 18), Ui.dp(this, 8), Ui.dp(this, 18), Ui.dp(this, 8));
            dm.setBackground(Ui.box(this, Ui.CARD2, 18, Ui.LINE, 1));
            LinearLayout.LayoutParams dmp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            dmp.leftMargin = Ui.dp(this, 8);
            dm.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent it = new Intent(ProfileActivity.this, ChatActivity.class);
                    it.putExtra("username", u.optString("username"));
                    it.putExtra("nickname", u.optString("nickname"));
                    startActivity(it);
                }
            });
            acts.addView(dm, dmp);
            box.addView(acts, ap);
        }

        TextView t = Ui.tv(this, "帖子", Ui.DIM, 12.5f, false);
        LinearLayout.LayoutParams tp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.topMargin = Ui.dp(this, 18);
        box.addView(t, tp);

        int w = getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 28);
        JSONArray posts = o.optJSONArray("posts");
        if (posts == null || posts.length() == 0) {
            box.addView(Ui.tv(this, "还没有帖子", Ui.DIM2, 13, false));
            return;
        }
        for (int i = 0; i < posts.length(); i++) {
            JSONObject p = posts.optJSONObject(i);
            if (p == null) continue;
            View card = PostCard.build(this, p, w, this);
            LinearLayout.LayoutParams lp = Ui.lp(w, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 4);
            box.addView(card, lp);
        }
    }

    @Override public void openPost(int id) {
        Intent it = new Intent(this, PostActivity.class);
        it.putExtra("post_id", id);
        startActivity(it);
    }

    @Override public void onChanged() { load(); }

    @Override protected void onResume() {
        super.onResume();
        if (data != null) load();
    }
}
