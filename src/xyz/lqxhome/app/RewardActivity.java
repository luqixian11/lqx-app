package xyz.lqxhome.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 赞赏页（网页 /reward）。 */
public class RewardActivity extends Activity {

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        App.ensure(this);
        Ui.applyFromPrefs(this);
        final LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        root.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 20));
        getWindow().setStatusBarColor(Ui.BG);
        setContentView(root);

        TextView back = Ui.tv(this, "‹ 返回", Ui.DIM, 13.5f, false);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        root.addView(back);

        TextView title = Ui.tv(this, "赞赏", Ui.FG, 22, true);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 14));
        root.addView(title);

        final ImageView img = new ImageView(this);
        img.setAdjustViewBounds(true);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        img.setBackground(Ui.box(this, Ui.CARD, 16, Ui.LINE, 1));
        LinearLayout.LayoutParams ip = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                Ui.dp(this, 300));
        img.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        root.addView(img, ip);

        final TextView tip = Ui.tv(this, "", Ui.DIM, 12.5f, false);
        tip.setGravity(Gravity.CENTER);
        tip.setPadding(0, Ui.dp(this, 14), 0, 0);
        root.addView(tip);

        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.get("/api/app/reward");
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) {
                final String url = o.optString("image");
                ImageLoader.load(img, url, false);
                img.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { PostCard.showImage(RewardActivity.this, url); }
                });
                JSONArray tips = o.optJSONArray("tips");
                StringBuilder sb = new StringBuilder();
                if (tips != null) for (int i = 0; i < tips.length(); i++) sb.append(tips.optString(i)).append("\n");
                tip.setText(sb.toString().trim());
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) { App.toast(e.getMessage()); }
        });
    }
}
