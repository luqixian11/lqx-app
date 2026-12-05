package xyz.lqxhome.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 关注 / 粉丝列表（网页 /u/<name>/following|followers）。 */
public class FollowsActivity extends Activity {

    private String username;
    private String kind;
    private final List<JSONObject> people = new ArrayList<>();
    private ListView list;
    private Adapter adapter;
    private TextView tabFollowing, tabFollowers;
    private TextView title;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        App.ensure(this);
        Ui.applyFromPrefs(this);
        username = getIntent().getStringExtra("username");
        kind = getIntent().getStringExtra("kind");
        if (kind == null) kind = "following";
        build();
        load();
    }

    private void build() {
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        getWindow().setStatusBarColor(Ui.BG);

        LinearLayout bar = Ui.row(this);
        bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 6));
        TextView back = Ui.tv(this, "‹", Ui.FG, 22, false);
        back.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 8), 0);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        bar.addView(back);
        title = Ui.tv(this, "@" + username, Ui.FG, 15, true);
        bar.addView(title, Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        root.addView(bar);

        LinearLayout tabs = Ui.row(this);
        tabs.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 6));
        tabFollowing = tab("关注");
        tabFollowers = tab("粉丝");
        tabs.addView(tabFollowing);
        tabs.addView(tabFollowers);
        root.addView(tabs);

        list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 12));
        list.setClipToPadding(false);
        adapter = new Adapter();
        list.setAdapter(adapter);
        root.addView(list, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
    }

    private TextView tab(String text) {
        final String k = text.equals("关注") ? "following" : "followers";
        TextView t = Ui.tv(this, text, kind.equals(k) ? Ui.ACC : Ui.DIM, 13.5f, kind.equals(k));
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(this, 16), Ui.dp(this, 7), Ui.dp(this, 16), Ui.dp(this, 7));
        t.setBackground(Ui.box(this, kind.equals(k) ? Ui.ACC_SOFT : Ui.CARD2, 18,
                kind.equals(k) ? Ui.ACC : Ui.LINE, 1));
        LinearLayout.LayoutParams lp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = Ui.dp(this, 8);
        t.setLayoutParams(lp);
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                kind = k;
                recreate();
            }
        });
        return t;
    }

    private void load() {
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.get("/api/app/follows/" + android.net.Uri.encode(username) + "/" + kind);
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) {
                people.clear();
                JSONArray arr = o.optJSONArray("people");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject p = arr.optJSONObject(i);
                        if (p != null) people.add(p);
                    }
                }
                adapter.notifyDataSetChanged();
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) { App.toast(e.getMessage()); }
        });
    }

    private class Adapter extends BaseAdapter {
        @Override public int getCount() { return people.size(); }
        @Override public Object getItem(int i) { return people.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override public View getView(int i, View cv, ViewGroup parent) {
            final JSONObject p = people.get(i);
            LinearLayout row = Ui.row(FollowsActivity.this);
            row.setPadding(Ui.dp(FollowsActivity.this, 10), Ui.dp(FollowsActivity.this, 10),
                    Ui.dp(FollowsActivity.this, 10), Ui.dp(FollowsActivity.this, 10));
            row.setBackground(Ui.box(FollowsActivity.this, Ui.CARD, 12, Ui.LINE, 1));
            LinearLayout.LayoutParams rp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            rp.setMargins(0, Ui.dp(FollowsActivity.this, 4), 0, Ui.dp(FollowsActivity.this, 4));
            row.setLayoutParams(rp);

            row.addView(Ui.avatar(FollowsActivity.this, p.optString("avatar"),
                    p.optString("nickname"), 40));
            LinearLayout info = Ui.col(FollowsActivity.this);
            LinearLayout.LayoutParams ip = Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            ip.leftMargin = Ui.dp(FollowsActivity.this, 10);
            row.addView(info, ip);
            LinearLayout nr = Ui.row(FollowsActivity.this);
            nr.addView(Ui.tv(FollowsActivity.this, p.optString("nickname"), Ui.FG, 13.5f, true));
            if (!p.optString("badge").isEmpty()) nr.addView(Ui.badge(FollowsActivity.this, p.optString("badge")));
            if (p.optBoolean("mutual")) nr.addView(Ui.badge(FollowsActivity.this, "互关"));
            info.addView(nr);
            info.addView(Ui.tv(FollowsActivity.this, "@" + p.optString("username"), Ui.DIM2, 11.5f, false));

            if (!p.optBoolean("is_self")) {
                final TextView follow = Ui.tv(FollowsActivity.this,
                        p.optBoolean("i_follow") ? "已关注" : "关注",
                        p.optBoolean("i_follow") ? Ui.DIM : Ui.ACC, 12, true);
                follow.setGravity(Gravity.CENTER);
                follow.setBackground(Ui.box(FollowsActivity.this,
                        p.optBoolean("i_follow") ? Ui.CARD2 : Ui.ACC_SOFT, 16,
                        p.optBoolean("i_follow") ? Ui.LINE : Ui.ACC, 1));
                follow.setLayoutParams(Ui.lp(Ui.dp(FollowsActivity.this, 58),
                        Ui.dp(FollowsActivity.this, 30)));
                follow.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        App.bg(new App.Task<JSONObject>() {
                            @Override public JSONObject run() throws Exception {
                                return Api.post("/api/app/follow/" + p.optInt("id"), null);
                            }
                        }, new App.Cb<JSONObject>() {
                            @Override public void on(JSONObject o) {
                                boolean now = o.optBoolean("following");
                                follow.setText(now ? "已关注" : "关注");
                                follow.setTextColor(now ? Ui.DIM : Ui.ACC);
                            }
                        }, new App.Cb<Exception>() {
                            @Override public void on(Exception e) { App.toast(e.getMessage()); }
                        });
                    }
                });
                row.addView(follow);
            }

            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent it = new Intent(FollowsActivity.this, ProfileActivity.class);
                    it.putExtra("username", p.optString("username"));
                    startActivity(it);
                }
            });
            return row;
        }
    }
}
