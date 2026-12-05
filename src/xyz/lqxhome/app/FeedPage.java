package xyz.lqxhome.app;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 首页：两列瀑布流（对齐网页 .masonry）。 */
public class FeedPage implements MainActivity.Page, PostCard.Host {

    private final MainActivity act;
    private final FrameLayout root;
    private final ScrollView sv;
    private final LinearLayout cols;
    private final LinearLayout colA, colB;
    private final TextView empty;
    private final int cardW;
    private int page = 1;
    private boolean loading;
    private boolean hasMore = true;
    private float hA, hB;

    public FeedPage(MainActivity a) {
        act = a;
        int screen = a.getResources().getDisplayMetrics().widthPixels;
        cardW = (screen - Ui.dp(a, 20)) / 2;

        root = new FrameLayout(a);
        root.setBackgroundColor(Ui.BG);

        sv = new ScrollView(a);
        sv.setFillViewport(true);
        cols = Ui.row(a);
        cols.setPadding(Ui.dp(a, 5), Ui.dp(a, 4), Ui.dp(a, 5), Ui.dp(a, 12));
        cols.setGravity(Gravity.TOP);
        colA = Ui.col(a);
        colB = Ui.col(a);
        cols.addView(colA, Ui.lp(cardW + Ui.dp(a, 10), LinearLayout.LayoutParams.WRAP_CONTENT));
        cols.addView(colB, Ui.lp(cardW + Ui.dp(a, 10), LinearLayout.LayoutParams.WRAP_CONTENT));
        sv.addView(cols, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(sv, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT));

        empty = Ui.tv(a, "还没人发帖", Ui.DIM, 14, false);
        empty.setGravity(Gravity.CENTER);
        empty.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { refresh(); }
        });
        empty.setVisibility(View.GONE);
        root.addView(empty, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        sv.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            @Override public void onScrollChange(View v, int x, int y, int ox, int oy) {
                View child = sv.getChildAt(0);
                if (child != null && !loading && hasMore
                        && y + sv.getHeight() >= child.getHeight() - Ui.dp(act, 200)) {
                    load(false);
                }
            }
        });
    }

    @Override public View root() { return root; }

    @Override public void refresh() {
        page = 1;
        hasMore = true;
        colA.removeAllViews();
        colB.removeAllViews();
        hA = 0; hB = 0;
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
                    for (int i = 0; i < arr.length(); i++) add(arr.optJSONObject(i));
                }
                hasMore = o.optBoolean("has_more");
                if (hasMore) page++;
                boolean isEmpty = colA.getChildCount() + colB.getChildCount() == 0;
                empty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
                if (isEmpty) empty.setText(first ? "还没有帖子\n点这里刷新" : "没有更多了");
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) {
                loading = false;
                App.toast(e.getMessage());
                if (colA.getChildCount() + colB.getChildCount() == 0) {
                    empty.setText("网络不太好\n点这里重试");
                    empty.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    private void add(JSONObject p) {
        if (p == null) return;
        View card = PostCard.build(act, p, cardW, this);
        float est = estimate(p);
        if (hA <= hB) { colA.addView(card); hA += est; }
        else { colB.addView(card); hB += est; }
    }

    private float estimate(JSONObject p) {
        float h = 150;
        if ("image".equals(p.optString("kind"))) {
            int w = Math.max(1, p.optInt("width", 3));
            int ih = Math.max(1, p.optInt("height", 4));
            float r = Math.max(0.6f, Math.min(1.7f, (float) ih / w));
            h = cardW * r + 90;
        } else {
            h = 90 + Math.min(240, p.optString("caption").length() * 2);
        }
        return h;
    }

    @Override public void openPost(int id) {
        Intent it = new Intent(act, PostActivity.class);
        it.putExtra("post_id", id);
        act.startActivity(it);
    }

    @Override public void onChanged() { refresh(); }
}
