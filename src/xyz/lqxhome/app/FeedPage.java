package xyz.lqxhome.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 首页：信息流 + 分页 + 下拉到底自动加载。 */
public class FeedPage implements MainActivity.Page {

    private final MainActivity act;
    private final FrameLayout root;
    private final ListView list;
    private final List<JSONObject> items = new ArrayList<>();
    private final Adapter adapter;
    private final TextView empty;
    private boolean loading;
    private int page = 1;
    private boolean hasMore = true;

    public FeedPage(MainActivity a) {
        this.act = a;
        root = new FrameLayout(a);
        root.setBackgroundColor(Ui.BG);
        list = new ListView(a);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setPadding(Ui.dp(a, 12), Ui.dp(a, 8), Ui.dp(a, 12), Ui.dp(a, 8));
        list.setClipToPadding(false);
        list.setBackgroundColor(Ui.BG);
        adapter = new Adapter();
        list.setAdapter(adapter);
        list.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView v, int s) { }
            @Override public void onScroll(AbsListView v, int first, int visible, int total) {
                if (!loading && hasMore && total > 0 && first + visible >= total - 2) {
                    load(false);
                }
            }
        });
        empty = Ui.tv(a, "这里还什么都没有", Ui.DIM, 14, false);
        empty.setGravity(android.view.Gravity.CENTER);
        empty.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                empty.setText("正在重试…");
                refresh();
            }
        });
        root.addView(list, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT));
        root.addView(empty, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    @Override public View root() { return root; }

    @Override public void refresh() {
        page = 1;
        hasMore = true;
        items.clear();
        adapter.notifyDataSetChanged();
        load(true);
    }

    private void load(final boolean first) {
        if (loading) return;
        loading = true;
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.get("/api/app/feed?page=" + page + "&per=12");
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) {
                loading = false;
                JSONArray arr = o.optJSONArray("posts");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject p = arr.optJSONObject(i);
                        if (p != null) items.add(p);
                    }
                }
                hasMore = o.optBoolean("has_more");
                if (hasMore) page++;
                adapter.notifyDataSetChanged();
                empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                if (first && items.isEmpty()) empty.setText("还没有人发帖，去发第一条");
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) {
                loading = false;
                App.toast(e.getMessage());
                if (items.isEmpty()) {
                    empty.setText("网络不太好\n点这里重试");
                    empty.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    private class Adapter extends BaseAdapter {
        @Override public int getCount() { return items.size(); }
        @Override public Object getItem(int i) { return items.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override public View getView(int i, View convert, ViewGroup parent) {
            final JSONObject p = items.get(i);
            FrameLayout wrap = new FrameLayout(act);
            int m = Ui.dp(act, 5);
            wrap.setPadding(0, m, 0, m);
            View card = PostCard.build(act, p, new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    ClipboardManager cm = (ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("link", p.optString("link")));
                    App.toast("链接已复制");
                    return true;
                }
            });
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent it = new Intent(act, PostActivity.class);
                    it.putExtra("post_id", p.optInt("id"));
                    act.startActivity(it);
                }
            });
            wrap.addView(card, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT));
            return wrap;
        }
    }
}
