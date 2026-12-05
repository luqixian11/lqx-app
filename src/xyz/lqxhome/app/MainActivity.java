package xyz.lqxhome.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 主界面：底部四栏。 */
public class MainActivity extends Activity {

    public interface Page {
        View root();
        void refresh();
    }

    private FrameLayout content;
    private TextView[] tabs = new TextView[4];
    private final Page[] pages = new Page[4];
    private int current = -1;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        App.ensure(this);
        if (App.token().isEmpty()) {
            startActivity(new android.content.Intent(this, AuthActivity.class));
            finish();
            return;
        }
        build();
        show(0);
    }

    private void build() {
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);

        content = new FrameLayout(this);
        root.addView(content, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout bar = Ui.row(this);
        bar.setBackgroundColor(0xF20D1015);
        bar.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 8));

        String[] icons = {"▤", "🔍", "＋", "◉"};
        String[] names = {"首页", "找人", "发布", "我的"};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout item = Ui.col(this);
            item.setGravity(Gravity.CENTER);
            TextView ic = Ui.tv(this, icons[i], Ui.DIM, 18, false);
            ic.setGravity(Gravity.CENTER);
            TextView tv = Ui.tv(this, names[i], Ui.DIM2, 10.5f, false);
            tv.setGravity(Gravity.CENTER);
            item.addView(ic);
            item.addView(tv);
            item.setTag(new TextView[]{ic, tv});
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { show(idx); }
            });
            bar.addView(item, Ui.lp(0, Ui.dp(this, 48), 1));
            tabs[i] = ic;
            item.setContentDescription(names[i]);
            textOf[i] = tv;
        }
        root.addView(bar, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        setContentView(root);
    }

    private final TextView[] textOf = new TextView[4];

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
                case 1: pages[idx] = new SearchPage(this); break;
                case 2: pages[idx] = new ComposePage(this); break;
                default: pages[idx] = new MePage(this); break;
            }
        }
        content.addView(pages[idx].root(), Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT));
        pages[idx].refresh();
        for (int i = 0; i < 4; i++) {
            boolean on = i == idx;
            tabs[i].setTextColor(on ? Ui.ACC : Ui.DIM);
            textOf[i].setTextColor(on ? Ui.ACC : Ui.DIM2);
        }
    }

    public void openTab(int idx) { show(idx); }

    @Override protected void onResume() {
        super.onResume();
        if (App.token().isEmpty()) {
            startActivity(new android.content.Intent(this, AuthActivity.class));
            finish();
            return;
        }
        if (current >= 0 && pages[current] != null) pages[current].refresh();
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == ComposePage.REQ_PICK && res == RESULT_OK
                && pages[2] instanceof ComposePage) {
            ((ComposePage) pages[2]).onPickResult(data);
        }
    }

    /** 发帖成功后回到首页并刷新。 */
    public void onPosted() {
        if (pages[0] != null) pages[0].refresh();
        show(0);
        App.toast("发好了");
    }
}
