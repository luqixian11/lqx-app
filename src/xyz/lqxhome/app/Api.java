package xyz.lqxhome.app;

import android.content.ContentResolver;
import android.net.Uri;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

/** 极简 JSON / multipart 客户端，只依赖 java.net + org.json。 */
public class Api {

    public static class Err extends Exception {
        public final int code;
        public Err(int code, String msg) { super(msg); this.code = code; }
    }

    private static HttpURLConnection open(String path, String method) throws IOException {
        URL u = new URL(App.base() + path);
        HttpURLConnection c = (HttpURLConnection) u.openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(12000);
        c.setReadTimeout(25000);
        c.setRequestProperty("Accept", "application/json");
        String t = App.token();
        if (t != null && !t.isEmpty()) c.setRequestProperty("Authorization", "Bearer " + t);
        return c;
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return bos.toByteArray();
    }

    public static JSONObject req(String path, String method, JSONObject body) throws Exception {
        Exception last = null;
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                return reqOnce(path, method, body);
            } catch (Err e) {
                // 4xx 是业务错误，重试没意义
                if (e.code < 500) throw e;
                last = e;
            } catch (java.io.IOException e) {
                last = e;
            }
            try { Thread.sleep(attempt == 0 ? 400 : 1200); } catch (InterruptedException ignored) { }
        }
        throw friendly(last);
    }

    /** 把 5xx / 断网 / 超时翻译成能看懂的话。 */
    private static Err friendly(Exception e) {
        if (e instanceof Err) {
            Err er = (Err) e;
            if (er.code == 502 || er.code == 503 || er.code == 504) {
                return new Err(er.code, "服务器正在重启，稍等一下再试");
            }
            return er;
        }
        String msg = e == null ? "" : String.valueOf(e.getMessage()).toLowerCase();
        if (msg.contains("timeout") || msg.contains("timed out")) {
            return new Err(0, "网络有点慢，重试一下");
        }
        if (msg.contains("refused") || msg.contains("unreachable") || msg.contains("unknown host")) {
            return new Err(0, "连不上服务器，检查一下网络");
        }
        return new Err(0, "请求失败，稍后再试（" + (e == null ? "未知错误" : e.getClass().getSimpleName()) + "）");
    }

    private static JSONObject reqOnce(String path, String method, JSONObject body) throws Exception {
        HttpURLConnection c = open(path, method);
        try {
            if (body != null) {
                byte[] b = body.toString().getBytes("UTF-8");
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                c.setFixedLengthStreamingMode(b.length);
                OutputStream os = c.getOutputStream();
                os.write(b);
                os.flush();
                os.close();
            }
            int code = c.getResponseCode();
            InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
            String text = is == null ? "" : new String(readAll(is), "UTF-8");
            JSONObject o;
            try {
                o = text.isEmpty() ? new JSONObject() : new JSONObject(text);
            } catch (Exception pe) {
                if (code >= 400) throw new Err(code, "服务器返回异常（" + code + "）");
                throw new Err(code, "服务器返回格式不对（" + code + "）");
            }
            boolean ok = o.optBoolean("ok", code < 400);
            if (code >= 400 || !ok) {
                throw new Err(code, o.optString("error", "请求失败（" + code + "）"));
            }
            return o;
        } finally {
            c.disconnect();
        }
    }

    public static JSONObject get(String path) throws Exception {
        return req(path, "GET", null);
    }

    public static JSONObject post(String path, JSONObject body) throws Exception {
        return req(path, "POST", body == null ? new JSONObject() : body);
    }

    /** 发帖：文字 + 最多 9 张图。 */
    public static JSONObject upload(String caption, String badge, boolean anon,
                                    String mode, List<Uri> images, ContentResolver cr)
            throws Exception {
        String boundary = "----lqx" + System.currentTimeMillis();
        HttpURLConnection c = open("/api/app/upload", "POST");
        try {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
            OutputStream os = c.getOutputStream();

            writeField(os, boundary, "mode", mode);
            writeField(os, boundary, "caption", caption == null ? "" : caption);
            writeField(os, boundary, "badge", badge == null ? "" : badge);
            if (anon) writeField(os, boundary, "anon", "1");

            if (images != null) {
                for (Uri u : images) {
                    InputStream is = cr.openInputStream(u);
                    if (is == null) continue;
                    byte[] data = readAll(is);
                    os.write(("--" + boundary + "\r\n").getBytes("UTF-8"));
                    os.write(("Content-Disposition: form-data; name=\"images\"; filename=\"upload.jpg\"\r\n")
                            .getBytes("UTF-8"));
                    os.write("Content-Type: image/jpeg\r\n\r\n".getBytes("UTF-8"));
                    os.write(data);
                    os.write("\r\n".getBytes("UTF-8"));
                }
            }
            os.write(("--" + boundary + "--\r\n").getBytes("UTF-8"));
            os.flush();
            os.close();

            int code = c.getResponseCode();
            InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
            String text = is == null ? "" : new String(readAll(is), "UTF-8");
            JSONObject o = text.isEmpty() ? new JSONObject() : new JSONObject(text);
            if (code >= 400 || !o.optBoolean("ok", false)) {
                throw new Err(code, o.optString("error", "发送失败（" + code + "）"));
            }
            return o;
        } finally {
            c.disconnect();
        }
    }

    /** 换头像：单文件 multipart。 */
    public static JSONObject uploadAvatar(Uri uri, ContentResolver cr) throws Exception {
        String boundary = "----lqxav" + System.currentTimeMillis();
        HttpURLConnection c = open("/api/app/avatar", "POST");
        try {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
            OutputStream os = c.getOutputStream();
            byte[] data = readAll(cr.openInputStream(uri));
            os.write(("--" + boundary + "\r\n").getBytes("UTF-8"));
            os.write(("Content-Disposition: form-data; name=\"avatar\"; filename=\"a.jpg\"\r\n")
                    .getBytes("UTF-8"));
            os.write("Content-Type: image/jpeg\r\n\r\n".getBytes("UTF-8"));
            os.write(data);
            os.write(("\r\n--" + boundary + "--\r\n").getBytes("UTF-8"));
            os.flush();
            os.close();
            int code = c.getResponseCode();
            InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
            String text = is == null ? "" : new String(readAll(is), "UTF-8");
            JSONObject o = text.isEmpty() ? new JSONObject() : new JSONObject(text);
            if (code >= 400 || !o.optBoolean("ok", false)) {
                throw new Err(code, o.optString("error", "上传失败（" + code + "）"));
            }
            return o;
        } finally {
            c.disconnect();
        }
    }

    private static void writeField(OutputStream os, String boundary, String k, String v)
            throws IOException {
        os.write(("--" + boundary + "\r\n").getBytes("UTF-8"));
        os.write(("Content-Disposition: form-data; name=\"" + k + "\"\r\n\r\n").getBytes("UTF-8"));
        os.write(v.getBytes("UTF-8"));
        os.write("\r\n".getBytes("UTF-8"));
    }
}
