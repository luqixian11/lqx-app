package xyz.lqxhome.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 聊天页（网页 /messages/<用户名>）：气泡 + 额度 + 8 秒轮询。 */
public class ChatActivity extends Activity {

    private String username;
    private LinearLayout msgBox;
    private ScrollView sv;
    private EditText input;
    private TextView quotaTv, sendBtn;
    private int lastId = 0;
    private boolean sending;
    private final Handler handler = new Handler();
    private Runnable poller;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        App.ensure(this);
        Ui.applyFromPrefs(this);
        username = getIntent().getStringExtra("username");
        String nickname = getIntent().getStringExtra("nickname");
        build(nickname == null ? username : nickname);
        load(true);
        startPolling();
    }

    private void build(String title) {
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        getWindow().setStatusBarColor(Ui.BG);

        LinearLayout bar = Ui.row(this);
        bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 8));
        TextView back = Ui.tv(this, "‹", Ui.FG, 22, false);
        back.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 10), 0);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        bar.addView(back);
        bar.addView(Ui.tv(this, title, Ui.FG, 16, true),
                Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        root.addView(bar);

        sv = new ScrollView(this);
        msgBox = Ui.col(this);
        msgBox.setPadding(Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 8));
        sv.addView(msgBox);
        root.addView(sv, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        quotaTv = Ui.tv(this, "", Ui.DIM2, 11, false);
        quotaTv.setPadding(Ui.dp(this, 14), Ui.dp(this, 2), Ui.dp(this, 14), 0);
        root.addView(quotaTv);

        LinearLayout inBar = Ui.row(this);
        inBar.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 10));
        input = new EditText(this);
        input.setHint("说点什么…");
        input.setHintTextColor(Ui.DIM2);
        input.setTextColor(Ui.FG);
        input.setTextSize(14);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setBackground(Ui.box(this, Ui.CARD2, 20, Ui.LINE, 1));
        input.setPadding(Ui.dp(this, 14), Ui.dp(this, 9), Ui.dp(this, 14), Ui.dp(this, 9));
        inBar.addView(input, Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        sendBtn = Ui.tv(this, "发", Ui.ACC_INK, 14, true);
        sendBtn.setGravity(Gravity.CENTER);
        sendBtn.setBackground(Ui.box(this, Ui.ACC, 20, 0, 0));
        Ui.glow(sendBtn, 0x557FB2FF, 10);
        LinearLayout.LayoutParams sp = Ui.lp(Ui.dp(this, 54), Ui.dp(this, 38));
        sp.leftMargin = Ui.dp(this, 8);
        inBar.addView(sendBtn, sp);
        sendBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { send(); }
        });
        root.addView(inBar);
        setContentView(root);
    }

    private void load(final boolean first) {
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.get("/api/app/messages/" + android.net.Uri.encode(username)
                        + "?after=" + (first ? 0 : lastId));
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) {
                JSONArray arr = o.optJSONArray("messages");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) addBubble(arr.optJSONObject(i));
                }
                paintQuota(o.optJSONObject("quota"));
                if (first) scrollDown();
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) { App.toast(e.getMessage()); }
        });
    }

    private void addBubble(JSONObject m) {
        if (m == null) return;
        int id = m.optInt("id");
        if (id > lastId) lastId = id;
        boolean mine = m.optBoolean("mine");

        LinearLayout wrap = Ui.col(this);
        wrap.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        wrap.setGravity(mine ? Gravity.END : Gravity.START);

        TextView bubble = Ui.tv(this, m.optString("body"), mine ? Ui.ACC_INK : Ui.FG, 14, false);
        bubble.setBackground(Ui.box(this, mine ? Ui.ACC : Ui.CARD2, 14,
                mine ? 0 : Ui.LINE, 1));
        bubble.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        bubble.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.72));
        wrap.addView(bubble);

        TextView time = Ui.tv(this, m.optString("time"), Ui.DIM2, 9.5f, false);
        time.setPadding(Ui.dp(this, 4), Ui.dp(this, 2), Ui.dp(this, 4), 0);
        wrap.addView(time);
        msgBox.addView(wrap);
    }

    private void paintQuota(JSONObject q) {
        if (q == null || quotaTv == null) return;
        if (q.optBoolean("unlimited")) {
            quotaTv.setText(q.optBoolean("mutual") ? "互关 · 字数不限" : "自己的对话");
            quotaTv.setTextColor(Ui.DIM2);
            input.setEnabled(true);
        } else {
            int left = q.optInt("remaining");
            int limit = q.optInt("limit");
            boolean out = left <= 0;
            quotaTv.setText(out
                    ? "今天的 " + limit + " 字用完了，明天再来；互关后不限"
                    : "未互关 · 每天 " + limit + " 字，今天还剩 " + left + " 字");
            quotaTv.setTextColor(out ? Ui.PINK : Ui.DIM2);
            input.setEnabled(!out);
        }
    }

    private void send() {
        if (sending) return;
        final String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        sending = true;
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                JSONObject b = new JSONObject();
                b.put("body", text);
                return Api.post("/api/app/messages/" + android.net.Uri.encode(username), b);
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) {
                sending = false;
                input.setText("");
                addBubble(o.optJSONObject("message"));
                paintQuota(o.optJSONObject("quota"));
                scrollDown();
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) {
                sending = false;
                App.toast(e.getMessage());
            }
        });
    }

    private void scrollDown() {
        sv.post(new Runnable() {
            @Override public void run() { sv.fullScroll(View.FOCUS_DOWN); }
        });
    }

    private void startPolling() {
        poller = new Runnable() {
            @Override public void run() {
                load(false);
                handler.postDelayed(this, 8000);
            }
        };
        handler.postDelayed(poller, 8000);
    }

    @Override protected void onPause() {
        super.onPause();
        if (poller != null) handler.removeCallbacks(poller);
    }

    @Override protected void onResume() {
        super.onResume();
        if (poller != null) {
            handler.removeCallbacks(poller);
            handler.postDelayed(poller, 8000);
        }
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
