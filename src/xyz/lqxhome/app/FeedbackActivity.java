package xyz.lqxhome.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

/** 意见反馈（网页 /feedback）。 */
public class FeedbackActivity extends Activity {

    private EditText content, contact;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        App.ensure(this);
        Ui.applyFromPrefs(this);
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 20));
        getWindow().setStatusBarColor(Ui.BG);

        TextView back = Ui.tv(this, "‹ 返回", Ui.DIM, 13.5f, false);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        root.addView(back);

        root.addView(Ui.tv(this, "提意见", Ui.FG, 20, true),
                Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView hint = Ui.tv(this, "用着不顺、想要的功能、看到的 bug，都可以写这儿。", Ui.DIM, 12.5f, false);
        hint.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 12));
        root.addView(hint);

        content = new EditText(this);
        content.setHint("写点什么…");
        content.setHintTextColor(Ui.DIM2);
        content.setTextColor(Ui.FG);
        content.setTextSize(14.5f);
        content.setLines(6);
        content.setGravity(Gravity.TOP);
        content.setBackground(Ui.box(this, Ui.CARD, 16, Ui.LINE, 1));
        content.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        root.addView(content, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 170)));

        contact = new EditText(this);
        contact.setHint("联系方式（可选，QQ / 微信号）");
        contact.setHintTextColor(Ui.DIM2);
        contact.setTextColor(Ui.FG);
        contact.setTextSize(14);
        contact.setSingleLine(true);
        contact.setBackground(Ui.box(this, Ui.CARD2, 12, Ui.LINE, 1));
        contact.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        LinearLayout.LayoutParams cp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        cp.topMargin = Ui.dp(this, 12);
        root.addView(contact, cp);

        final TextView submit = Ui.tv(this, "提交", Ui.ACC_INK, 15, true);
        submit.setGravity(Gravity.CENTER);
        submit.setBackground(Ui.box(this, Ui.ACC, 14, 0, 0));
        LinearLayout.LayoutParams sp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                Ui.dp(this, 48));
        sp.topMargin = Ui.dp(this, 20);
        root.addView(submit, sp);
        submit.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { send(submit); }
        });
        setContentView(root);
    }

    private void send(final TextView btn) {
        final String text = content.getText().toString().trim();
        if (text.isEmpty()) { App.toast("随便写两句也行"); return; }
        btn.setEnabled(false);
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                JSONObject b = new JSONObject();
                b.put("content", text);
                b.put("contact", contact.getText().toString().trim());
                return Api.post("/api/app/feedback", b);
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) {
                App.toast("收到了，谢谢");
                finish();
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) {
                btn.setEnabled(true);
                App.toast(e.getMessage());
            }
        });
    }
}
