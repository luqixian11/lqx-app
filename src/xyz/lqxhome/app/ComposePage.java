package xyz.lqxhome.app;

import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 发帖：文字 + 图片 + 身份牌 + 匿名。 */
public class ComposePage implements MainActivity.Page {

    static final int REQ_PICK = 1001;
    static final int REQ_AVATAR = 1002;

    private final MainActivity act;
    private final ScrollView root;
    private final LinearLayout box;
    private final EditText caption;
    private final LinearLayout badgeRow;
    private final CheckBox anon;
    private final TextView pickInfo;
    private final List<Uri> images = new ArrayList<>();
    private String picked = "";

    public ComposePage(MainActivity a) {
        act = a;
        root = new ScrollView(a);
        root.setBackgroundColor(Ui.BG);
        box = Ui.col(a);
        box.setPadding(Ui.dp(a, 16), Ui.dp(a, 16), Ui.dp(a, 16), Ui.dp(a, 24));
        root.addView(box);

        box.addView(Ui.tv(a, "发点什么", Ui.FG, 20, true));

        LinearLayout tabs = Ui.row(a);
        final TextView tImg = Ui.tv(a, "图片", Ui.ACC_INK, 13, true);
        final TextView tTxt = Ui.tv(a, "文字", Ui.DIM, 13, false);
        for (TextView t : new TextView[]{tImg, tTxt}) {
            t.setGravity(Gravity.CENTER);
            t.setPadding(Ui.dp(a, 16), Ui.dp(a, 8), Ui.dp(a, 16), Ui.dp(a, 8));
        }
        tImg.setBackground(Ui.box(a, Ui.ACC, 18, 0, 0));
        tTxt.setBackground(Ui.box(a, Ui.CARD2, 18, Ui.LINE, 1));
        LinearLayout.LayoutParams tp1 = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        tp1.topMargin = Ui.dp(a, 12);
        tp1.rightMargin = Ui.dp(a, 8);
        tabs.addView(tImg, tp1);
        tabs.addView(tTxt);
        box.addView(tabs);
        tImg.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                tImg.setBackground(Ui.box(a, Ui.ACC, 18, 0, 0));
                tImg.setTextColor(Ui.ACC_INK);
                tTxt.setBackground(Ui.box(a, Ui.CARD2, 18, Ui.LINE, 1));
                tTxt.setTextColor(Ui.DIM);
                images.clear();
                pickInfo.setText("＋ 添加图片（可选，最多 9 张）");
            }
        });
        tTxt.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                tTxt.setBackground(Ui.box(a, Ui.ACC, 18, 0, 0));
                tTxt.setTextColor(Ui.ACC_INK);
                tImg.setBackground(Ui.box(a, Ui.CARD2, 18, Ui.LINE, 1));
                tImg.setTextColor(Ui.DIM);
                images.clear();
                pickInfo.setText("＋ 添加图片（可选，最多 9 张）");
            }
        });

        caption = new EditText(a);
        caption.setHint("今天的光很好");
        caption.setHintTextColor(Ui.DIM2);
        caption.setTextColor(Ui.FG);
        caption.setTextSize(15);
        caption.setLines(6);
        caption.setGravity(Gravity.TOP);
        caption.setBackground(Ui.box(a, Ui.CARD, 14, Ui.LINE, 1));
        caption.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 12));
        LinearLayout.LayoutParams cp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                Ui.dp(a, 150));
        cp.topMargin = Ui.dp(a, 14);
        box.addView(caption, cp);

        LinearLayout pick = Ui.row(a);
        pick.setBackground(Ui.box(a, Ui.CARD2, 14, Ui.LINE, 1));
        pick.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
        pickInfo = Ui.tv(a, "＋ 添加图片（可选，最多 9 张）", Ui.DIM, 13.5f, false);
        pick.addView(pickInfo);
        pick.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickImages(); }
        });
        LinearLayout.LayoutParams pp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        pp.topMargin = Ui.dp(a, 12);
        box.addView(pick, pp);

        TextView bl = Ui.tv(a, "发布标签", Ui.DIM, 12.5f, false);
        LinearLayout.LayoutParams bp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        bp.topMargin = Ui.dp(a, 18);
        box.addView(bl, bp);

        badgeRow = Ui.row(a);
        badgeRow.setPadding(0, Ui.dp(a, 8), 0, 0);
        for (final String bg : AuthActivity.BADGES) {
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
        box.addView(badgeRow);

        anon = new CheckBox(a);
        anon.setText("匿名发布（别人只看到「匿名」）");
        anon.setTextColor(Ui.DIM);
        anon.setTextSize(13);
        anon.setButtonTintList(android.content.res.ColorStateList.valueOf(Ui.ACC));
        LinearLayout.LayoutParams ap = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        ap.topMargin = Ui.dp(a, 14);
        box.addView(anon, ap);

        TextView submit = Ui.tv(a, "发布", 0xFF06101F, 15.5f, true);
        submit.setGravity(Gravity.CENTER);
        submit.setBackground(Ui.box(a, Ui.ACC, 14, 0, 0));
        LinearLayout.LayoutParams sp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                Ui.dp(a, 50));
        sp.topMargin = Ui.dp(a, 20);
        box.addView(submit, sp);
        submit.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { submit(); }
        });

        TextView hint = Ui.tv(a, "发帖要标身份牌 · 图片会自动压缩", Ui.DIM2, 11.5f, false);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        hp.topMargin = Ui.dp(a, 12);
        box.addView(hint, hp);
    }

    @Override public View root() { return root; }

    @Override public void refresh() {
        // 默认把账号身份牌选上
        if (picked.isEmpty()) {
            App.bg(new App.Task<JSONObject>() {
                @Override public JSONObject run() throws Exception {
                    return Api.get("/api/app/me");
                }
            }, new App.Cb<JSONObject>() {
                @Override public void on(JSONObject o) {
                    JSONObject u = o.optJSONObject("user");
                    String b = u == null ? "" : u.optString("badge");
                    if (b.isEmpty() || !picked.isEmpty()) return;
                    picked = b;
                    for (int i = 0; i < badgeRow.getChildCount(); i++) {
                        TextView t = (TextView) badgeRow.getChildAt(i);
                        styleChip(t, t.getText().toString().equals(picked));
                    }
                }
            }, null);
        }
    }

    private TextView chip(String text) {
        TextView t = Ui.tv(act, text, Ui.DIM, 13, false);
        t.setPadding(Ui.dp(act, 15), Ui.dp(act, 7), Ui.dp(act, 15), Ui.dp(act, 7));
        styleChip(t, false);
        LinearLayout.LayoutParams lp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = Ui.dp(act, 8);
        t.setLayoutParams(lp);
        return t;
    }

    private void styleChip(TextView t, boolean on) {
        t.setTextColor(on ? Ui.ACC : Ui.DIM);
        t.setBackground(Ui.box(act, on ? Ui.ACC_SOFT : Ui.CARD2, 20,
                on ? Ui.ACC : Ui.LINE, 1));
    }

    private void pickImages() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        act.startActivityForResult(i, REQ_PICK);
    }

    public void onPickResult(Intent data) {
        if (data == null) return;
        images.clear();
        if (data.getClipData() != null) {
            int n = Math.min(9, data.getClipData().getItemCount());
            for (int i = 0; i < n; i++) images.add(data.getClipData().getItemAt(i).getUri());
        } else if (data.getData() != null) {
            images.add(data.getData());
        }
        pickInfo.setText(images.isEmpty() ? "＋ 添加图片（可选，最多 9 张）"
                : "已选 " + images.size() + " 张，点这里重选");
    }

    private void submit() {
        final String text = caption.getText().toString().trim();
        if (text.isEmpty() && images.isEmpty()) { App.toast("写点什么再发吧"); return; }
        if (picked.isEmpty()) { App.toast("选一个身份牌再发"); return; }
        final String mode = images.isEmpty() ? "text" : "image";
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.upload(text, picked, anon.isChecked(), mode, images,
                        act.getContentResolver());
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) {
                caption.setText("");
                images.clear();
                pickInfo.setText("＋ 添加图片（可选，最多 9 张）");
                anon.setChecked(false);
                act.onPosted();
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) { App.toast(e.getMessage()); }
        });
    }
}
