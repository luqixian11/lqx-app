package xyz.lqxhome.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 找人（网页 /search）。 */
public class SearchActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        App.ensure(this);
        Ui.applyFromPrefs(this);
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        getWindow().setStatusBarColor(Ui.BG);

        LinearLayout bar = Ui.row(this);
        bar.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 6));
        TextView back = Ui.tv(this, "‹ 返回", Ui.DIM, 14, false);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        bar.addView(back);
        root.addView(bar);

        SearchPage page = new SearchPage(this);
        root.addView(page.root(), Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
        page.refresh();
    }
}
