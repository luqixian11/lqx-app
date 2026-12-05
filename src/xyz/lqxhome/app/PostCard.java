package xyz.lqxhome.app;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

/** 信息流里的一张帖子卡片。 */
public class PostCard {

    public interface OnOpen { void open(int postId); }

    public static View build(final Context c, final JSONObject p, View.OnLongClickListener lc) {
        LinearLayout card = Ui.col(c);
        card.setBackground(Ui.box(c, Ui.CARD, 16, Ui.LINE, 1));
        int pad = Ui.dp(c, 12);
        card.setPadding(pad, pad, pad, Ui.dp(c, 10));

        LinearLayout head = Ui.row(c);
        head.addView(Ui.avatar(c, p.optString("avatar"), p.optString("nickname"), 36));

        LinearLayout info = Ui.col(c);
        LinearLayout.LayoutParams ip = Ui.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        ip.leftMargin = Ui.dp(c, 9);
        head.addView(info, ip);

        LinearLayout nameRow = Ui.row(c);
        nameRow.addView(Ui.tv(c, p.optString("nickname"), Ui.FG, 13.5f, true));
        String badge = p.optString("badge");
        if (!badge.isEmpty()) nameRow.addView(Ui.badge(c, badge));
        info.addView(nameRow);
        info.addView(Ui.tv(c, p.optString("time"), Ui.DIM2, 11, false));

        TextView pin = null;
        if (p.optBoolean("is_pinned")) {
            pin = Ui.tv(c, "公告", 0xFF06101F, 10.5f, true);
            pin.setBackground(Ui.box(c, Ui.ACC, 20, 0, 0));
            pin.setPadding(Ui.dp(c, 7), Ui.dp(c, 2), Ui.dp(c, 7), Ui.dp(c, 2));
            head.addView(pin);
        }
        card.addView(head);

        String caption = p.optString("caption");
        if (!caption.isEmpty() && !"image".equals(p.optString("kind"))) {
            TextView t = Ui.tv(c, caption, Ui.FG2, 14.5f, false);
            LinearLayout.LayoutParams tp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            tp.topMargin = Ui.dp(c, 10);
            t.setLineSpacing(Ui.dp(c, 3), 1f);
            card.addView(t, tp);
        }

        if ("image".equals(p.optString("kind"))) {
            final String url = p.optString("thumb");
            ImageView iv = new ImageView(c);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackgroundColor(0xFF0A0C10);
            LinearLayout.LayoutParams ip2 = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                    Ui.dp(c, 210));
            ip2.topMargin = Ui.dp(c, 10);
            card.addView(iv, ip2);
            ImageLoader.load(iv, url, false);
            if (!caption.isEmpty()) {
                TextView t = Ui.tv(c, caption, Ui.FG2, 13.5f, false);
                LinearLayout.LayoutParams tp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                tp.topMargin = Ui.dp(c, 8);
                card.addView(t, tp);
            }
        }

        LinearLayout foot = Ui.row(c);
        LinearLayout.LayoutParams fp = Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        fp.topMargin = Ui.dp(c, 10);
        TextView like = Ui.tv(c, (p.optBoolean("liked") ? "♥ " : "♡ ") + p.optInt("like_count"),
                p.optBoolean("liked") ? Ui.PINK : Ui.DIM, 12.5f, false);
        TextView cmt = Ui.tv(c, "💬 " + p.optInt("comment_count"), Ui.DIM, 12.5f, false);
        foot.addView(like);
        LinearLayout.LayoutParams lp2 = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp2.leftMargin = Ui.dp(c, 16);
        foot.addView(cmt, lp2);
        TextView more = Ui.tv(c, "看评论 ›", Ui.DIM2, 12, false);
        LinearLayout.LayoutParams mp = Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        mp.leftMargin = Ui.dp(c, 16);
        foot.addView(more, mp);
        card.addView(foot, fp);

        card.setTag(p.optInt("id"));
        if (lc != null) card.setOnLongClickListener(lc);
        return card;
    }

    public static int idOf(View v) {
        Object t = v.getTag();
        return t instanceof Integer ? (Integer) t : 0;
    }
}
