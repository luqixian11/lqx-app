package xyz.lqxhome.app;

import android.content.Intent;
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

/** 私信会话列表（网页 /messages）。 */
public class MessagesPage implements MainActivity.Page {

    private final MainActivity act;
    private final LinearLayout root;
    private final ListView list;
    private final TextView empty;
    private final List<JSONObject> items = new ArrayList<>();
    private final Adapter adapter;

    public MessagesPage(MainActivity a) {
        act = a;
        root = Ui.col(a);
        root.setBackgroundColor(Ui.BG);

        TextView title = Ui.tv(a, "私信", Ui.FG, 16, true);
        title.setPadding(Ui.dp(a, 16), Ui.dp(a, 12), Ui.dp(a, 16), Ui.dp(a, 8));
        root.addView(title);

        empty = Ui.tv(a, "还没有私信\n去别人主页点「发私信」", Ui.DIM, 13, false);
        empty.setGravity(Gravity.CENTER);
        empty.setVisibility(View.GONE);

        list = new ListView(a);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 12));
        list.setClipToPadding(false);
        adapter = new Adapter();
        list.setAdapter(adapter);
        root.addView(list, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        root.addView(empty, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
    }

    @Override public View root() { return root; }

    @Override public void refresh() { load(); }

    private void load() {
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.get("/api/app/messages");
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) {
                items.clear();
                JSONArray arr = o.optJSONArray("convos");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject c = arr.optJSONObject(i);
                        if (c != null) items.add(c);
                    }
                }
                adapter.notifyDataSetChanged();
                boolean none = items.isEmpty();
                empty.setVisibility(none ? View.VISIBLE : View.GONE);
                list.setVisibility(none ? View.GONE : View.VISIBLE);
                act.setUnread(o.optInt("unread"));
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) { App.toast(e.getMessage()); }
        });
    }

    private class Adapter extends BaseAdapter {
        @Override public int getCount() { return items.size(); }
        @Override public Object getItem(int i) { return items.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override public View getView(int i, View cv, ViewGroup parent) {
            final JSONObject c = items.get(i);
            LinearLayout row = Ui.row(act);
            row.setBackground(Ui.box(act, Ui.CARD, 16, Ui.LINE, 1));
            row.setPadding(Ui.dp(act, 12), Ui.dp(act, 11), Ui.dp(act, 12), Ui.dp(act, 11));
            LinearLayout.LayoutParams rp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            rp.setMargins(0, Ui.dp(act, 4), 0, Ui.dp(act, 4));
            row.setLayoutParams(rp);

            row.addView(Ui.avatar(act, c.optString("avatar"), c.optString("nickname"), 44));

            LinearLayout info = Ui.col(act);
            LinearLayout.LayoutParams ip = Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            ip.leftMargin = Ui.dp(act, 10);
            row.addView(info, ip);

            LinearLayout top = Ui.row(act);
            top.addView(Ui.tv(act, c.optString("nickname"), Ui.FG, 14, true));
            if (c.optBoolean("mutual")) top.addView(Ui.badge(act, "互关"));
            TextView t = Ui.tv(act, c.optString("time"), Ui.DIM2, 10.5f, false);
            LinearLayout.LayoutParams tp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            tp.leftMargin = Ui.dp(act, 6);
            top.addView(t, tp);
            info.addView(top);

            String preview = (c.optBoolean("mine") ? "我：" : "") + c.optString("preview");
            info.addView(Ui.tv(act, preview, Ui.DIM, 12.5f, false));

            int unread = c.optInt("unread");
            if (unread > 0) {
                TextView dot = Ui.tv(act, unread > 99 ? "99+" : String.valueOf(unread),
                        0xFFFFFFFF, 10, true);
                dot.setBackground(Ui.box(act, 0xFFFF3B30, 20, 0, 0));
                dot.setPadding(Ui.dp(act, 6), Ui.dp(act, 1), Ui.dp(act, 6), Ui.dp(act, 1));
                row.addView(dot);
            }

            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent it = new Intent(act, ChatActivity.class);
                    it.putExtra("username", c.optString("username"));
                    it.putExtra("nickname", c.optString("nickname"));
                    act.startActivity(it);
                }
            });
            return row;
        }
    }
}
