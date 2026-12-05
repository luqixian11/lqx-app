package xyz.lqxhome.app;

import android.app.AlertDialog;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 我的（网页 /me）：资料头 + 帖子 + 账号面板。 */
public class MePage implements MainActivity.Page, PostCard.Host {

    private final MainActivity act;
    private final ScrollView root;
    private final LinearLayout box;
    private JSONObject me;

    public MePage(MainActivity a) {
        act = a;
        root = new ScrollView(a);
        root.setBackgroundColor(Ui.BG);
        box = Ui.col(a);
        box.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 28));
        root.addView(box);
    }

    @Override public View root() { return root; }

    @Override public void refresh() { load(); }

    private void load() {
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.get("/api/app/me");
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) { render(o); }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) {
                if (e instanceof Api.Err && ((Api.Err) e).code == 401) {
                    App.setToken("");
                    act.startActivity(new Intent(act, AuthActivity.class));
                    act.finish();
                }
                App.toast(e.getMessage());
            }
        });
    }

    private void render(JSONObject o) {
        me = o.optJSONObject("user");
        if (me == null) return;
        box.removeAllViews();

        // 资料头
        LinearLayout head = Ui.row(act);
        head.addView(Ui.avatar(act, me.optString("avatar"), me.optString("nickname"), 64));
        LinearLayout info = Ui.col(act);
        LinearLayout.LayoutParams ip = Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        ip.leftMargin = Ui.dp(act, 12);
        head.addView(info, ip);
        LinearLayout nr = Ui.row(act);
        nr.addView(Ui.tv(act, me.optString("nickname"), Ui.FG, 18, true));
        if (!me.optString("badge").isEmpty()) nr.addView(Ui.badge(act, me.optString("badge")));
        info.addView(nr);
        info.addView(Ui.tv(act, "@" + me.optString("username") + " · 加入于 " + o.optString("joined"),
                Ui.DIM, 12, false));
        info.addView(Ui.tv(act, o.optInt("post_count") + " 帖 · " + o.optInt("likes_got") + " 个赞",
                Ui.DIM, 12, false));
        box.addView(head);

        // 关注 / 粉丝
        LinearLayout counts = Ui.row(act);
        LinearLayout.LayoutParams cp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        cp.topMargin = Ui.dp(act, 10);
        TextView f1 = Ui.tv(act, o.optInt("following") + " 关注", Ui.DIM, 12.5f, false);
        f1.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openFollows("following"); }
        });
        TextView f2 = Ui.tv(act, o.optInt("followers") + " 粉丝", Ui.DIM, 12.5f, false);
        LinearLayout.LayoutParams f2p = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        f2p.leftMargin = Ui.dp(act, 16);
        f2.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openFollows("followers"); }
        });
        counts.addView(f1);
        counts.addView(f2, f2p);
        box.addView(counts, cp);

        // 换头像
        TextView av = Ui.tv(act, "换头像", Ui.ACC, 12.5f, false);
        LinearLayout.LayoutParams avp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        avp.topMargin = Ui.dp(act, 10);
        av.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("image/*");
                act.startActivityForResult(i, ComposePage.REQ_AVATAR);
            }
        });
        box.addView(av, avp);

        // 我的帖子
        JSONArray posts = o.optJSONArray("posts");
        int n = posts == null ? 0 : posts.length();
        box.addView(section("我的帖子 · " + n));
        if (n == 0) {
            box.addView(Ui.tv(act, "还没发过帖子", Ui.DIM2, 13, false));
        } else {
            int w = act.getResources().getDisplayMetrics().widthPixels - Ui.dp(act, 28);
            for (int i = 0; i < n; i++) {
                JSONObject p = posts.optJSONObject(i);
                if (p == null) continue;
                View card = PostCard.build(act, p, w, this);
                LinearLayout.LayoutParams lp = Ui.lp(w, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.topMargin = Ui.dp(act, 4);
                box.addView(card, lp);
            }
        }

        // 账号面板
        box.addView(section("账号"));
        box.addView(row("身份牌", me.optString("badge").isEmpty() ? "还没选" : me.optString("badge"),
                new View.OnClickListener() {
            @Override public void onClick(View v) { pickBadge(); }
        }));
        box.addView(row("用户名", "@" + me.optString("username"), new View.OnClickListener() {
            @Override public void onClick(View v) { editUsername(); }
        }));
        box.addView(row("昵称", me.optString("nickname"), new View.OnClickListener() {
            @Override public void onClick(View v) { editNickname(); }
        }));
        box.addView(row("密码", "修改", new View.OnClickListener() {
            @Override public void onClick(View v) { editPassword(); }
        }));
        box.addView(row("提意见", "用着不顺 / 想要的功能", new View.OnClickListener() {
            @Override public void onClick(View v) {
                act.startActivity(new Intent(act, FeedbackActivity.class));
            }
        }));
        box.addView(row("官方通知群", "QQ 1139043203", new View.OnClickListener() {
            @Override public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("qq", "1139043203"));
                App.toast("群号已复制：1139043203");
            }
        }));
        box.addView(row("外观", Ui.themeName(act), new View.OnClickListener() {
            @Override public void onClick(View v) { pickTheme(); }
        }));
        box.addView(row("服务器", App.base(), new View.OnClickListener() {
            @Override public void onClick(View v) { editBase(); }
        }));
        box.addView(row("检查更新", "当前 " + UpdateManager.versionName(act),
                new View.OnClickListener() {
            @Override public void onClick(View v) { UpdateManager.check(act, true); }
        }));
        box.addView(row("崩溃日志", "上次闪退的堆栈", new View.OnClickListener() {
            @Override public void onClick(View v) {
                String log = App.lastCrash();
                new AlertDialog.Builder(act).setTitle("上次崩溃日志")
                        .setMessage(log.isEmpty() ? "没有记录" : log)
                        .setPositiveButton("知道了", null).show();
            }
        }));
        box.addView(row("退出登录", "", new View.OnClickListener() {
            @Override public void onClick(View v) { logout(); }
        }));

        box.addView(Ui.tv(act, "校园墙 App · 官方通知群 1139043203", Ui.DIM2, 11, false));
    }

    private TextView section(String t) {
        TextView tv = Ui.tv(act, t, Ui.DIM, 12.5f, false);
        LinearLayout.LayoutParams lp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(act, 18);
        tv.setLayoutParams(lp);
        return tv;
    }

    private View row(String k, String v, View.OnClickListener l) {
        LinearLayout row = Ui.row(act);
        row.setBackground(Ui.box(act, Ui.CARD, 12, Ui.LINE, 1));
        row.setPadding(Ui.dp(act, 13), Ui.dp(act, 13), Ui.dp(act, 13), Ui.dp(act, 13));
        LinearLayout.LayoutParams rp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.topMargin = Ui.dp(act, 7);
        row.setLayoutParams(rp);
        row.addView(Ui.tv(act, k, Ui.FG2, 13.5f, false),
                Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        if (!v.isEmpty()) row.addView(Ui.tv(act, v, Ui.DIM2, 12.5f, false));
        row.addView(Ui.tv(act, "›", Ui.DIM2, 15, false));
        row.setOnClickListener(l);
        return row;
    }

    private void openFollows(String kind) {
        Intent it = new Intent(act, FollowsActivity.class);
        it.putExtra("username", me.optString("username"));
        it.putExtra("kind", kind);
        act.startActivity(it);
    }

    public void onAvatarPicked(Intent data) {
        if (data == null || data.getData() == null) return;
        final android.net.Uri uri = data.getData();
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.uploadAvatar(uri, act.getContentResolver());
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) { App.toast("头像换好了"); load(); }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) { App.toast(e.getMessage()); }
        });
    }

    private void pickBadge() {
        LinearLayout wrap = Ui.col(act);
        wrap.setPadding(Ui.dp(act, 6), Ui.dp(act, 8), Ui.dp(act, 6), 0);
        LinearLayout line1 = Ui.row(act);
        LinearLayout line2 = Ui.row(act);
        String[] bgs = AuthActivity.BADGES;
        String cur = me == null ? "" : me.optString("badge");
        for (int i = 0; i < bgs.length; i++) {
            final String bg = bgs[i];
            TextView chip = Ui.chip(act, bg, bg.equals(cur));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { setBadge(bg); }
            });
            (i < 3 ? line1 : line2).addView(chip);
        }
        wrap.addView(line1);
        wrap.addView(line2);
        new android.app.AlertDialog.Builder(act)
                .setTitle("身份牌（30 天只能改一次）")
                .setView(wrap)
                .setNegativeButton("取消", null)
                .show();
    }

    private void setBadge(final String bg) {
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                JSONObject b = new JSONObject();
                b.put("badge", bg);
                return Api.post("/api/app/badge", b);
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) { App.toast("身份牌改好了"); load(); }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) {
                // 429 = 冷却期内，接口已返回中文提示
                App.toast(e.getMessage());
                load();
            }
        });
    }

    private void pickTheme() {
        final String[] names = {"跟随系统", "亮色", "暗色"};
        new AlertDialog.Builder(act).setTitle("外观").setItems(names,
                new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        App.setThemeMode(which);
                        act.recreate();
                    }
                }).show();
    }

    private EditText dialogInput(String hint, String value, boolean password) {
        EditText e = new EditText(act);
        e.setText(value);
        e.setHint(hint);
        e.setTextColor(Ui.FG);
        e.setHintTextColor(Ui.DIM2);
        e.setSingleLine(true);
        if (password) e.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return e;
    }

    private void editNickname() {
        final EditText e = dialogInput("新的昵称", me.optString("nickname"), false);
        new AlertDialog.Builder(act).setTitle("改昵称").setView(e)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        App.bg(new App.Task<JSONObject>() {
                            @Override public JSONObject run() throws Exception {
                                JSONObject b = new JSONObject();
                                b.put("nickname", e.getText().toString().trim());
                                return Api.post("/api/app/me/nickname", b);
                            }
                        }, new App.Cb<JSONObject>() {
                            @Override public void on(JSONObject o) { App.toast("改好了"); load(); }
                        }, new App.Cb<Exception>() {
                            @Override public void on(Exception ex) { App.toast(ex.getMessage()); }
                        });
                    }
                }).setNegativeButton("取消", null).show();
    }

    private void editUsername() {
        final EditText name = dialogInput("3-20 位字母数字下划线", me.optString("username"), false);
        final EditText pw = dialogInput("当前密码", "", true);
        LinearLayout l = Ui.col(act);
        l.setPadding(Ui.dp(act, 18), 0, Ui.dp(act, 18), 0);
        l.addView(name);
        l.addView(pw);
        new AlertDialog.Builder(act).setTitle("改用户名（7 天一次）").setView(l)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        App.bg(new App.Task<JSONObject>() {
                            @Override public JSONObject run() throws Exception {
                                JSONObject b = new JSONObject();
                                b.put("username", name.getText().toString().trim());
                                b.put("password", pw.getText().toString());
                                return Api.post("/api/app/me/username", b);
                            }
                        }, new App.Cb<JSONObject>() {
                            @Override public void on(JSONObject o) { App.toast("用户名改好了"); load(); }
                        }, new App.Cb<Exception>() {
                            @Override public void on(Exception ex) { App.toast(ex.getMessage()); }
                        });
                    }
                }).setNegativeButton("取消", null).show();
    }

    private void editPassword() {
        final EditText oldPw = dialogInput("原来的密码", "", true);
        final EditText newPw = dialogInput("新密码（至少 6 位）", "", true);
        LinearLayout l = Ui.col(act);
        l.setPadding(Ui.dp(act, 18), 0, Ui.dp(act, 18), 0);
        l.addView(oldPw);
        l.addView(newPw);
        new AlertDialog.Builder(act).setTitle("改密码").setView(l)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        App.bg(new App.Task<JSONObject>() {
                            @Override public JSONObject run() throws Exception {
                                JSONObject b = new JSONObject();
                                b.put("old", oldPw.getText().toString());
                                b.put("new", newPw.getText().toString());
                                return Api.post("/api/app/me/password", b);
                            }
                        }, new App.Cb<JSONObject>() {
                            @Override public void on(JSONObject o) { App.toast("密码改好了"); }
                        }, new App.Cb<Exception>() {
                            @Override public void on(Exception ex) { App.toast(ex.getMessage()); }
                        });
                    }
                }).setNegativeButton("取消", null).show();
    }

    private void editBase() {
        final EditText e = dialogInput("服务器地址", App.base(), false);
        new AlertDialog.Builder(act).setTitle("服务器地址").setView(e)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String v = e.getText().toString().trim();
                        if (v.endsWith("/")) v = v.substring(0, v.length() - 1);
                        if (!v.isEmpty()) App.setBase(v);
                        load();
                    }
                }).setNegativeButton("取消", null).show();
    }

    private void logout() {
        App.bg(new App.Task<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Api.post("/api/app/logout", null);
            }
        }, new App.Cb<JSONObject>() {
            @Override public void on(JSONObject o) { go(); }
        }, new App.Cb<Exception>() {
            @Override public void on(Exception e) { go(); }
        });
    }

    private void go() {
        App.setToken("");
        act.startActivity(new Intent(act, AuthActivity.class));
        act.finish();
    }

    @Override public void openPost(int id) {
        Intent it = new Intent(act, PostActivity.class);
        it.putExtra("post_id", id);
        act.startActivity(it);
    }

    @Override public void onChanged() { load(); }
}
