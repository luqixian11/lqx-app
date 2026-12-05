package xyz.lqxhome.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

/** 登录 / 注册。 */
public class AuthActivity extends Activity {

    static final String[] BADGES = {"一中", "郑高", "滨河", "清风路", "涟州", "金城"};

    private boolean register;
    private EditText inUser, inNick, inPass;
    private LinearLayout badgeRow, nickBox, badgeBoxView;
    private TextView errView, submit, tabLogin, tabReg;
    private String picked = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        App.ensure(this);
        Ui.applyFromPrefs(this);
        if (!App.token().isEmpty()) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        build();
    }

    private void build() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        LinearLayout root = Ui.col(this);
        int p = Ui.dp(this, 22);
        root.setPadding(p, Ui.dp(this, 46), p, p);
        sv.addView(root);

        LinearLayout brand = Ui.row(this);
        TextView logo = Ui.tv(this, "墙", 0xFFFFFFFF, 20, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(Ui.box(this, Ui.ACC, 14, 0, 0));
        logo.setLayoutParams(Ui.lp(Ui.dp(this, 46), Ui.dp(this, 46)));
        brand.addView(logo);
        TextView name = Ui.tv(this, "校园墙", Ui.FG, 21, true);
        LinearLayout.LayoutParams np = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        np.leftMargin = Ui.dp(this, 12);
        brand.addView(name, np);
        // 长按品牌改服务器地址（调试用）
        brand.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { editBase(); return true; }
        });
        root.addView(brand);

        TextView sub = Ui.tv(this, "有些话，写在这里", Ui.DIM, 13.5f, false);
        LinearLayout.LayoutParams sp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        sp.topMargin = Ui.dp(this, 8);
        root.addView(sub, sp);

        LinearLayout tabs = Ui.row(this);
        LinearLayout.LayoutParams tp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.topMargin = Ui.dp(this, 26);
        tabLogin = tab("登录", true);
        tabReg = tab("注册", false);
        tabs.addView(tabLogin, Ui.lp(0, Ui.dp(this, 40), 1));
        tabs.addView(tabReg, Ui.lp(0, Ui.dp(this, 40), 1));
        root.addView(tabs, tp);

        inUser = input("用户名（3-20 位字母数字下划线）", false);
        root.addView(inUser, gap(14));

        nickBox = Ui.col(this);
        inNick = input("昵称（显示给别人看，可留空）", false);
        nickBox.addView(inNick);
        nickBox.setVisibility(View.GONE);
        root.addView(nickBox, gap(12));

        inPass = input("密码（至少 6 位）", true);
        root.addView(inPass, gap(12));

        LinearLayout badgeBox = Ui.col(this);
        TextView bl = Ui.tv(this, "身份牌", Ui.DIM, 12.5f, false);
        badgeBox.addView(bl);
        badgeRow = Ui.row(this);
        badgeRow.setPadding(0, Ui.dp(this, 8), 0, 0);
        for (final String bg : BADGES) {
            final TextView chip = chip(bg);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    picked = bg;
                    for (int i = 0; i < badgeRow.getChildCount(); i++) {
                        TextView t = (TextView) badgeRow.getChildAt(i);
                        styleChip(t, t.getText().toString().equals(picked));
                    }
                }
            });
            badgeRow.addView(chip);
        }
        badgeBox.addView(badgeRow);
        TextView hint = Ui.tv(this, "六个里选一个，会挂在你主页和每条帖子上", Ui.DIM2, 11.5f, false);
        LinearLayout.LayoutParams hp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        hp.topMargin = Ui.dp(this, 8);
        badgeBox.addView(hint, hp);
        badgeBox.setVisibility(View.GONE);
        root.addView(badgeBox, gap(16));
        badgeBoxView = badgeBox;

        errView = Ui.tv(this, "", Ui.PINK, 12.5f, false);
        errView.setVisibility(View.GONE);
        root.addView(errView, gap(10));

        submit = Ui.tv(this, "登录", 0xFF06101F, 15.5f, true);
        submit.setGravity(Gravity.CENTER);
        submit.setBackground(Ui.box(this, Ui.ACC, 13, 0, 0));
        submit.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { doSubmit(); }
        });
        root.addView(submit, gap(18, 50));

        TextView foot = Ui.tv(this, "服务器：" + App.base(), Ui.DIM2, 11, false);
        foot.setGravity(Gravity.CENTER);
        foot.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { editBase(); }
        });
        root.addView(foot, gap(18));

        // 上次启动崩过就把入口摆出来，方便把堆栈发出来
        final String crash = App.lastCrash();
        if (!crash.isEmpty()) {
            TextView dbg = Ui.tv(this, "上次启动崩溃过 · 点这里看日志", Ui.PINK, 11.5f, false);
            dbg.setGravity(Gravity.CENTER);
            dbg.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    new AlertDialog.Builder(AuthActivity.this)
                            .setTitle("崩溃日志")
                            .setMessage(crash)
                            .setPositiveButton("知道了", null)
                            .show();
                }
            });
            root.addView(dbg, gap(14));
        }

        setContentView(sv);
    }

    private TextView tab(String text, boolean on) {
        TextView t = Ui.tv(this, text, on ? Ui.FG : Ui.DIM, 14.5f, on);
        t.setGravity(Gravity.CENTER);
        if (on) t.setBackground(Ui.box(this, Ui.CARD2, 11, Ui.LINE, 1));
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setMode(!register); }
        });
        return t;
    }

    private void setMode(boolean reg) {
        register = reg;
        tabLogin.setTextColor(reg ? Ui.DIM : Ui.FG);
        tabLogin.setTypeface(null, reg ? Typeface.NORMAL : Typeface.BOLD);
        tabReg.setTextColor(reg ? Ui.FG : Ui.DIM);
        tabReg.setTypeface(null, reg ? Typeface.BOLD : Typeface.NORMAL);
        tabLogin.setBackground(reg ? null : Ui.box(this, Ui.CARD2, 11, Ui.LINE, 1));
        tabReg.setBackground(reg ? Ui.box(this, Ui.CARD2, 11, Ui.LINE, 1) : null);
        nickBox.setVisibility(reg ? View.VISIBLE : View.GONE);
        if (badgeBoxView != null) badgeBoxView.setVisibility(reg ? View.VISIBLE : View.GONE);
        submit.setText(reg ? "创建账号" : "登录");
        errView.setVisibility(View.GONE);
    }

    private EditText input(String hint, boolean password) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextColor(Ui.FG);
        e.setHintTextColor(Ui.DIM2);
        e.setTextSize(14.5f);
        e.setSingleLine(true);
        e.setBackground(Ui.box(this, Ui.CARD2, 12, Ui.LINE, 1));
        e.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        if (password) e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return e;
    }

    private TextView chip(String text) {
        TextView t = Ui.tv(this, text, Ui.DIM, 13, false);
        t.setPadding(Ui.dp(this, 15), Ui.dp(this, 7), Ui.dp(this, 15), Ui.dp(this, 7));
        styleChip(t, false);
        LinearLayout.LayoutParams lp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = Ui.dp(this, 8);
        t.setLayoutParams(lp);
        return t;
    }

    private void styleChip(TextView t, boolean on) {
        t.setTextColor(on ? Ui.ACC : Ui.DIM);
        t.setBackground(Ui.box(this, on ? Ui.ACC_SOFT : Ui.CARD2, 20, on ? Ui.ACC : Ui.LINE, 1));
    }

    private LinearLayout.LayoutParams gap(int top) { return gap(top, -1); }

    private LinearLayout.LayoutParams gap(int top, int heightDp) {
        LinearLayout.LayoutParams lp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                heightDp < 0 ? LinearLayout.LayoutParams.WRAP_CONTENT : Ui.dp(this, heightDp));
        lp.topMargin = Ui.dp(this, top);
        return lp;
    }

    private void doSubmit() {
        final String u = inUser.getText().toString().trim();
        final String n = inNick.getText().toString().trim();
        final String pw = inPass.getText().toString();
        if (!u.matches("[A-Za-z0-9_]{3,20}")) { showErr("用户名只能是 3-20 位字母、数字或下划线"); return; }
        if (pw.length() < 6) { showErr("密码至少 6 位"); return; }
        if (register && picked.isEmpty()) { showErr("先选一个身份牌"); return; }

        submit.setEnabled(false);
        submit.setText(register ? "创建中…" : "登录中…");
        final String path = register ? "/api/app/register" : "/api/app/login";
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                JSONObject body = new JSONObject();
                body.put("username", u);
                body.put("password", pw);
                if (register) {
                    body.put("nickname", n);
                    body.put("badge", picked);
                }
                return Api.post(path, body);
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) {
                App.setToken(o.optString("token"));
                startActivity(new Intent(AuthActivity.this, MainActivity.class));
                finish();
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) {
                submit.setEnabled(true);
                submit.setText(register ? "创建账号" : "登录");
                showErr(e.getMessage());
            }
        });
    }

    private void showErr(String msg) {
        errView.setText(msg == null ? "出错了" : msg);
        errView.setVisibility(View.VISIBLE);
    }

    private void editBase() {
        final EditText e = new EditText(this);
        e.setText(App.base());
        e.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle("服务器地址")
                .setMessage("默认 https://pic.lqxhome.xyz；局域网调试可填 http://192.168.x.x:8081")
                .setView(e)
                .setPositiveButton("保存", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        String v = e.getText().toString().trim();
                        if (v.endsWith("/")) v = v.substring(0, v.length() - 1);
                        if (!v.isEmpty()) App.setBase(v);
                        recreate();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }
}
