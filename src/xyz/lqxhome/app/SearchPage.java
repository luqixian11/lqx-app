package xyz.lqxhome.app;

import android.app.Activity;
import android.content.Intent;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 找人：按用户名 / 昵称搜索，点一下关注。 */
public class SearchPage implements MainActivity.Page {

    private final Activity act;
    private final LinearLayout root;
    private final EditText input;
    private final ListView list;
    private final List<JSONObject> people = new ArrayList<>();
    private final Adapter adapter;
    private final TextView tip;
    private boolean searchMode;

    public SearchPage(Activity a) {
        act = a;
        root = Ui.col(a);
        root.setBackgroundColor(Ui.BG);

        LinearLayout head = Ui.row(a);
        head.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 8));
        input = new EditText(a);
        input.setHint("输用户名或昵称找人");
        input.setHintTextColor(Ui.DIM2);
        input.setTextColor(Ui.FG);
        input.setTextSize(14);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setBackground(Ui.box(a, Ui.CARD2, 20, Ui.LINE, 1));
        input.setPadding(Ui.dp(a, 16), Ui.dp(a, 9), Ui.dp(a, 16), Ui.dp(a, 9));
        head.addView(input, Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView go = Ui.tv(a, "搜索", 0xFF06101F, 13.5f, true);
        go.setGravity(Gravity.CENTER);
        go.setBackground(Ui.box(a, Ui.ACC, 20, 0, 0));
        LinearLayout.LayoutParams gp = Ui.lp(Ui.dp(a, 66), Ui.dp(a, 38));
        gp.leftMargin = Ui.dp(a, 8);
        head.addView(go, gp);
        go.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { doSearch(); }
        });
        root.addView(head, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        tip = Ui.tv(a, "最近活跃", Ui.DIM2, 12, false);
        tip.setPadding(Ui.dp(a, 18), Ui.dp(a, 6), Ui.dp(a, 18), Ui.dp(a, 6));
        root.addView(tip);

        list = new ListView(a);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 12));
        list.setClipToPadding(false);
        adapter = new Adapter();
        list.setAdapter(adapter);
        root.addView(list, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
    }

    @Override public View root() { return root; }

    @Override public void refresh() { load(""); }

    private void doSearch() { load(input.getText().toString().trim()); }

    private void load(final String q) {
        searchMode = !q.isEmpty();
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.get("/api/app/search?q=" + android.net.Uri.encode(q));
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
                tip.setText(searchMode ? ("找到 " + people.size() + " 人")
                        : "最近活跃");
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
            LinearLayout row = Ui.row(act);
            row.setBackground(Ui.box(act, Ui.CARD, 14, Ui.LINE, 1));
            int pad = Ui.dp(act, 12);
            row.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams rp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            rp.setMargins(0, Ui.dp(act, 5), 0, Ui.dp(act, 5));
            row.setLayoutParams(rp);

            row.addView(Ui.avatar(act, p.optString("avatar"), p.optString("nickname"), 42));

            LinearLayout info = Ui.col(act);
            LinearLayout.LayoutParams ip = Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            ip.leftMargin = Ui.dp(act, 10);
            row.addView(info, ip);
            LinearLayout nr = Ui.row(act);
            nr.addView(Ui.tv(act, p.optString("nickname"), Ui.FG, 14, true));
            String b = p.optString("badge");
            if (!b.isEmpty()) nr.addView(Ui.badge(act, b));
            info.addView(nr);
            info.addView(Ui.tv(act, "@" + p.optString("username") + " · "
                    + p.optInt("followers") + " 粉丝", Ui.DIM2, 11.5f, false));

            if (p.optBoolean("is_self")) {
                row.addView(Ui.tv(act, "这是你", Ui.DIM2, 12, false));
            } else {
                final TextView follow = Ui.tv(act,
                        p.optBoolean("i_follow") ? "已关注" : "关注",
                        p.optBoolean("i_follow") ? Ui.DIM : Ui.ACC, 12.5f, true);
                int h = Ui.dp(act, 32), w = Ui.dp(act, 62);
                follow.setGravity(Gravity.CENTER);
                follow.setBackground(Ui.box(act, p.optBoolean("i_follow") ? Ui.CARD2 : Ui.ACC_SOFT,
                        18, p.optBoolean("i_follow") ? Ui.LINE : Ui.ACC, 1));
                follow.setLayoutParams(Ui.lp(w, h));
                follow.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { toggleFollow(p, follow); }
                });
                row.addView(follow);
            }

            row.setTag(p.optString("username"));
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent it = new Intent(act, ProfileActivity.class);
                    it.putExtra("username", p.optString("username"));
                    act.startActivity(it);
                }
            });
            return row;
        }
    }

    private void toggleFollow(final JSONObject p, final TextView btn) {
        final boolean was = p.optBoolean("i_follow");
        btn.setEnabled(false);
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.post("/api/app/follow/" + p.optInt("id"), null);
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) {
                btn.setEnabled(true);
                boolean now = o.optBoolean("following");
                try { p.put("i_follow", now); } catch (Exception ignored) { }
                btn.setText(now ? "已关注" : "关注");
                btn.setTextColor(now ? Ui.DIM : Ui.ACC);
                btn.setBackground(Ui.box(act, now ? Ui.CARD2 : Ui.ACC_SOFT, 18,
                        now ? Ui.LINE : Ui.ACC, 1));
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) {
                btn.setEnabled(true);
                btn.setText(was ? "已关注" : "关注");
                App.toast(e.getMessage());
            }
        });
    }
}
