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

/** 别人的主页：资料 + 关注 + TA 的帖子。 */
public class ProfileActivity extends Activity {

    private String username;
    private LinearLayout box;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        App.ensure(this);
        username = getIntent().getStringExtra("username");
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        box = Ui.col(this);
        box.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 24));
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
            @Override public void on(JSONObject o) { render(o); }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) {
                App.toast(e.getMessage());
                finish();
            }
        });
    }

    private void render(final JSONObject o) {
        box.removeAllViews();
        JSONObject u = o.optJSONObject("user");
        if (u == null) return;

        LinearLayout back = Ui.row(this);
        TextView b = Ui.tv(this, "‹ 返回", Ui.DIM, 13.5f, false);
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        back.addView(b);
        box.addView(back);

        LinearLayout head = Ui.row(this);
        LinearLayout.LayoutParams hp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        hp.topMargin = Ui.dp(this, 12);
        head.addView(Ui.avatar(this, u.optString("avatar"), u.optString("nickname"), 62));
        LinearLayout info = Ui.col(this);
        LinearLayout.LayoutParams ip = Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        ip.leftMargin = Ui.dp(this, 12);
        head.addView(info, ip);
        LinearLayout nr = Ui.row(this);
        nr.addView(Ui.tv(this, u.optString("nickname"), Ui.FG, 18, true));
        String badge = u.optString("badge");
        if (!badge.isEmpty()) nr.addView(Ui.badge(this, badge));
        info.addView(nr);
        info.addView(Ui.tv(this, "@" + u.optString("username") + " · " + o.optInt("followers")
                + " 粉丝 · " + o.optInt("following") + " 关注", Ui.DIM2, 11.5f, false));
        box.addView(head, hp);

        if (!o.optBoolean("is_self")) {
            final TextView follow = Ui.tv(this, o.optBoolean("i_follow") ? "已关注" : "关注",
                    o.optBoolean("i_follow") ? Ui.DIM : 0xFF06101F, 13.5f, true);
            follow.setGravity(Gravity.CENTER);
            follow.setBackground(Ui.box(this, o.optBoolean("i_follow") ? Ui.CARD2 : Ui.ACC,
                    22, o.optBoolean("i_follow") ? Ui.LINE : 0, 1));
            LinearLayout.LayoutParams fp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                    Ui.dp(this, 42));
            fp.topMargin = Ui.dp(this, 14);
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
                            follow.setTextColor(now ? Ui.DIM : 0xFF06101F);
                            follow.setBackground(Ui.box(ProfileActivity.this,
                                    now ? Ui.CARD2 : Ui.ACC, 22, now ? Ui.LINE : 0, 1));
                        }
                    }, new App.Cb<Exception>() {
                        @Override public void on(Exception e) { App.toast(e.getMessage()); }
                    });
                }
            });
            box.addView(follow, fp);
        }

        JSONArray posts = o.optJSONArray("posts");
        TextView t = Ui.tv(this, "帖子", Ui.DIM, 12.5f, false);
        LinearLayout.LayoutParams tp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.topMargin = Ui.dp(this, 20);
        box.addView(t, tp);
        if (posts == null || posts.length() == 0) {
            box.addView(Ui.tv(this, "还没有帖子", Ui.DIM2, 13, false));
            return;
        }
        for (int i = 0; i < posts.length(); i++) {
            final JSONObject p = posts.optJSONObject(i);
            if (p == null) continue;
            View card = PostCard.build(this, p, null);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent it = new Intent(ProfileActivity.this, PostActivity.class);
                    it.putExtra("post_id", p.optInt("id"));
                    startActivity(it);
                }
            });
            LinearLayout.LayoutParams cp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            cp.topMargin = Ui.dp(this, 10);
            box.addView(card, cp);
        }
    }
}
