package xyz.lqxhome.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 帖子详情：正文、大图、评论区、点赞、复制链接、分享。 */
public class PostActivity extends Activity {

    private int postId;
    private int commentCount;
    private JSONObject post;
    private LinearLayout commentBox;
    private TextView likeTv, cmtCount;
    private EditText input;
    private ScrollView sv;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        App.ensure(this);
        Ui.applyFromPrefs(this);
        postId = getIntent().getIntExtra("post_id", 0);
        buildSkeleton();
        load();
    }

    private void buildSkeleton() {
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);

        LinearLayout bar = Ui.row(this);
        bar.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 8));
        TextView back = Ui.tv(this, "‹ 返回", Ui.DIM, 14, false);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        bar.addView(back);
        TextView copy = Ui.tv(this, "复制链接", Ui.DIM2, 12.5f, false);
        LinearLayout.LayoutParams cp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        cp.leftMargin = Ui.dp(this, 16);
        bar.addView(copy, cp);
        copy.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (post == null) return;
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("link", post.optString("link")));
                App.toast("链接已复制");
            }
        });
        TextView share = Ui.tv(this, "分享", Ui.DIM2, 12.5f, false);
        LinearLayout.LayoutParams shp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        shp.leftMargin = Ui.dp(this, 14);
        bar.addView(share, shp);
        share.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (post == null) return;
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, post.optString("nickname") + "："
                        + post.optString("caption") + "\n" + post.optString("link"));
                startActivity(Intent.createChooser(i, "分享到"));
            }
        });
        root.addView(bar);

        sv = new ScrollView(this);
        LinearLayout body = Ui.col(this);
        body.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 16));
        sv.addView(body);
        root.addView(sv, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        // 底部输入
        LinearLayout inputBar = Ui.row(this);
        inputBar.setBackgroundColor(0xF20D1015);
        inputBar.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 10));
        input = new EditText(this);
        input.setHint("说点什么…");
        input.setHintTextColor(Ui.DIM2);
        input.setTextColor(Ui.FG);
        input.setTextSize(14);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setBackground(Ui.box(this, Ui.CARD2, 20, Ui.LINE, 1));
        input.setPadding(Ui.dp(this, 14), Ui.dp(this, 9), Ui.dp(this, 14), Ui.dp(this, 9));
        inputBar.addView(input, Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView send = Ui.tv(this, "发", 0xFF06101F, 14, true);
        send.setGravity(Gravity.CENTER);
        send.setBackground(Ui.box(this, Ui.ACC, 20, 0, 0));
        LinearLayout.LayoutParams sendP = Ui.lp(Ui.dp(this, 56), Ui.dp(this, 38));
        sendP.leftMargin = Ui.dp(this, 8);
        inputBar.addView(send, sendP);
        send.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sendComment(); }
        });
        root.addView(inputBar);

        setContentView(root);
        this.bodyBox = body;
    }

    private LinearLayout bodyBox;

    private void load() {
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.get("/api/app/post/" + postId);
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) { render(o); }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) { App.toast(e.getMessage()); }
        });
    }

    private void render(JSONObject o) {
        post = o.optJSONObject("post");
        if (post == null) return;
        bodyBox.removeAllViews();

        LinearLayout head = Ui.row(this);
        head.addView(Ui.avatar(this, post.optString("avatar"), post.optString("nickname"), 42));
        LinearLayout info = Ui.col(this);
        LinearLayout.LayoutParams ip = Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        ip.leftMargin = Ui.dp(this, 10);
        head.addView(info, ip);
        LinearLayout nr = Ui.row(this);
        nr.addView(Ui.tv(this, post.optString("nickname"), Ui.FG, 15, true));
        String badge = post.optString("badge");
        if (!badge.isEmpty()) nr.addView(Ui.badge(this, badge));
        info.addView(nr);
        info.addView(Ui.tv(this, post.optString("time"), Ui.DIM2, 11.5f, false));
        LinearLayout.LayoutParams hp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        bodyBox.addView(head, hp);

        String caption = post.optString("caption");
        if (!caption.isEmpty() && !"image".equals(post.optString("kind"))) {
            TextView t = Ui.tv(this, caption, Ui.FG, 15.5f, false);
            t.setLineSpacing(Ui.dp(this, 4), 1f);
            LinearLayout.LayoutParams tp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            tp.topMargin = Ui.dp(this, 14);
            bodyBox.addView(t, tp);
        }

        if ("image".equals(post.optString("kind"))) {
            ImageView iv = new ImageView(this);
            iv.setAdjustViewBounds(true);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            LinearLayout.LayoutParams ip2 = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                    Ui.dp(this, 320));
            ip2.topMargin = Ui.dp(this, 12);
            bodyBox.addView(iv, ip2);
            ImageLoader.load(iv, post.optString("image"), false);
            if (!caption.isEmpty()) {
                TextView t = Ui.tv(this, caption, Ui.FG2, 14, false);
                LinearLayout.LayoutParams tp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                tp.topMargin = Ui.dp(this, 10);
                bodyBox.addView(t, tp);
            }
        }

        LinearLayout stats = Ui.row(this);
        LinearLayout.LayoutParams stp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        stp.topMargin = Ui.dp(this, 14);
        likeTv = Ui.tv(this, (post.optBoolean("liked") ? "♥ " : "♡ ") + post.optInt("like_count"),
                post.optBoolean("liked") ? Ui.PINK : Ui.DIM, 13, false);
        likeTv.setBackground(Ui.box(this, Ui.CARD2, 18, Ui.LINE, 1));
        likeTv.setPadding(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 6));
        likeTv.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleLike(); }
        });
        stats.addView(likeTv);
        commentCount = post.optInt("comment_count");
        cmtCount = Ui.tv(this, "💬 " + commentCount, Ui.DIM, 13, false);
        LinearLayout.LayoutParams cc = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        cc.leftMargin = Ui.dp(this, 12);
        stats.addView(cmtCount, cc);
        bodyBox.addView(stats, stp);

        // 关注 / 私信 / 举报（自己则是删除）
        LinearLayout acts = Ui.row(this);
        LinearLayout.LayoutParams ap = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        ap.topMargin = Ui.dp(this, 10);
        if (!post.optBoolean("is_self")) {
            final TextView follow = Ui.tv(this,
                    post.optBoolean("i_follow") ? "已关注" : "关注",
                    post.optBoolean("i_follow") ? Ui.DIM : Ui.ACC, 12.5f, true);
            follow.setGravity(Gravity.CENTER);
            follow.setBackground(Ui.box(this,
                    post.optBoolean("i_follow") ? Ui.CARD2 : Ui.ACC_SOFT, 16,
                    post.optBoolean("i_follow") ? Ui.LINE : Ui.ACC, 1));
            follow.setPadding(Ui.dp(this, 18), Ui.dp(this, 7), Ui.dp(this, 18), Ui.dp(this, 7));
            follow.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    App.bg(new App.Task<JSONObject>() {
                        @Override public JSONObject run() throws Exception {
                            return Api.post("/api/app/follow/" + post.optInt("user_id"), null);
                        }
                    }, new App.Cb<JSONObject>() {
                        @Override public void on(JSONObject o) {
                            boolean now = o.optBoolean("following");
                            follow.setText(now ? "已关注" : "关注");
                            follow.setTextColor(now ? Ui.DIM : Ui.ACC);
                        }
                    }, new App.Cb<Exception>() {
                        @Override public void on(Exception e) { App.toast(e.getMessage()); }
                    });
                }
            });
            acts.addView(follow);

            TextView dm = Ui.tv(this, "私信", Ui.DIM, 12.5f, false);
            dm.setPadding(Ui.dp(this, 16), Ui.dp(this, 7), Ui.dp(this, 16), Ui.dp(this, 7));
            dm.setBackground(Ui.box(this, Ui.CARD2, 16, Ui.LINE, 1));
            LinearLayout.LayoutParams dmp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            dmp.leftMargin = Ui.dp(this, 8);
            dm.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent it = new Intent(PostActivity.this, ChatActivity.class);
                    it.putExtra("username", post.optString("username"));
                    it.putExtra("nickname", post.optString("nickname"));
                    startActivity(it);
                }
            });
            acts.addView(dm, dmp);

            TextView rep = Ui.tv(this, "举报", Ui.DIM2, 12, false);
            rep.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
            rep.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    final String[] rs = {"人身攻击", "造谣", "泄露隐私", "广告", "其他"};
                    new android.app.AlertDialog.Builder(PostActivity.this)
                            .setTitle("举报原因").setItems(rs, new android.content.DialogInterface.OnClickListener() {
                                @Override public void onClick(android.content.DialogInterface d, int w) {
                                    App.bg(new App.Task<JSONObject>() {
                                        @Override public JSONObject run() throws Exception {
                                            JSONObject b = new JSONObject();
                                            b.put("reason", rs[w]);
                                            return Api.post("/api/app/report/" + postId, b);
                                        }
                                    }, new App.Cb<JSONObject>() {
                                        @Override public void on(JSONObject o) { App.toast("收到，管理员会处理"); }
                                    }, new App.Cb<Exception>() {
                                        @Override public void on(Exception e) { App.toast(e.getMessage()); }
                                    });
                                }
                            }).show();
                }
            });
            acts.addView(rep);
        } else {
            TextView del = Ui.tv(this, "删除这条", Ui.PINK, 12.5f, false);
            del.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    new android.app.AlertDialog.Builder(PostActivity.this)
                            .setMessage("删掉这条帖子？")
                            .setPositiveButton("删", new android.content.DialogInterface.OnClickListener() {
                                @Override public void onClick(android.content.DialogInterface d, int w) {
                                    App.bg(new App.Task<JSONObject>() {
                                        @Override public JSONObject run() throws Exception {
                                            return Api.req("/api/app/post/" + postId, "DELETE", null);
                                        }
                                    }, new App.Cb<JSONObject>() {
                                        @Override public void on(JSONObject o) { App.toast("删掉了"); finish(); }
                                    }, new App.Cb<Exception>() {
                                        @Override public void on(Exception e) { App.toast(e.getMessage()); }
                                    });
                                }
                            }).setNegativeButton("算了", null).show();
                }
            });
            acts.addView(del);
        }
        bodyBox.addView(acts, ap);

        bodyBox.addView(Ui.tv(this, "评论", Ui.DIM, 12.5f, false), gap(18));

        commentBox = Ui.col(this);
        LinearLayout.LayoutParams cb = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        cb.topMargin = Ui.dp(this, 8);
        bodyBox.addView(commentBox, cb);

        JSONArray cmts = o.optJSONArray("comments");
        if (cmts == null || cmts.length() == 0) {
            commentBox.addView(Ui.tv(this, "还没有人说话", Ui.DIM2, 13, false));
        } else {
            for (int i = 0; i < cmts.length(); i++) addCommentRow(cmts.optJSONObject(i));
        }
    }

    private LinearLayout.LayoutParams gap(int top) {
        LinearLayout.LayoutParams lp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, top);
        return lp;
    }

    private void addCommentRow(JSONObject c) {
        if (c == null) return;
        LinearLayout row = Ui.row(this);
        row.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        row.setGravity(Gravity.TOP);
        row.addView(Ui.avatar(this, c.optString("avatar"), c.optString("nickname"), 28));
        LinearLayout main = Ui.col(this);
        LinearLayout.LayoutParams mp = Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        mp.leftMargin = Ui.dp(this, 9);
        row.addView(main, mp);
        LinearLayout top2 = Ui.row(this);
        top2.addView(Ui.tv(this, c.optString("nickname"), Ui.ACC, 12.5f, false));
        TextView tm = Ui.tv(this, c.optString("time"), Ui.DIM2, 10.5f, false);
        LinearLayout.LayoutParams tp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.leftMargin = Ui.dp(this, 8);
        top2.addView(tm, tp);
        main.addView(top2);
        TextView body = Ui.tv(this, c.optString("body"), Ui.FG2, 13.5f, false);
        body.setLineSpacing(Ui.dp(this, 2), 1f);
        main.addView(body);
        commentBox.addView(row);
    }

    private void toggleLike() {
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.post("/api/app/like/" + postId, null);
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) {
                boolean liked = o.optBoolean("liked");
                int n = o.optInt("count");
                likeTv.setText((liked ? "♥ " : "♡ ") + n);
                likeTv.setTextColor(liked ? Ui.PINK : Ui.DIM);
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) { App.toast(e.getMessage()); }
        });
    }

    private void sendComment() {
        final String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        input.setText("");
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                JSONObject b = new JSONObject();
                b.put("body", text);
                return Api.post("/api/app/comment/" + postId, b);
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) {
                if (commentBox.getChildCount() == 1
                        && commentBox.getChildAt(0) instanceof TextView) {
                    commentBox.removeAllViews();
                }
                addCommentRow(o.optJSONObject("comment"));
                if (cmtCount != null && post != null) {
                    commentCount++;
                    try { post.put("comment_count", commentCount); } catch (Exception ignored) { }
                    cmtCount.setText("💬 " + commentCount);
                }
                sv.post(new Runnable() {
                    @Override public void run() { sv.fullScroll(View.FOCUS_DOWN); }
                });
            }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) { App.toast(e.getMessage()); }
        });
    }
}
