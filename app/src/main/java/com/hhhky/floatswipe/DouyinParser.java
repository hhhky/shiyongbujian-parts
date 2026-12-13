package com.hhhky.floatswipe;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 抖音分享链接解析：短链 -> 作品 ID -> 分享页 _ROUTER_DATA -> 无水印播放地址。
 *
 * 2026 年抖音给分享页加了风控：不带访客 cookie 时只返回空壳。先调用 ttwid 注册接口
 * 拿一个访客 cookie 再请求分享页，就能拿到完整的 play_addr；最终播放地址把
 * playwm 换成 play 即为无水印版本。
 */
public final class DouyinParser {

    public static final String MOBILE_UA =
            "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 "
                    + "(KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1";

    private static final String PREFS = "cfg";
    private static final String KEY_TTWID = "ttwid";

    private static final Pattern ID_PATTERN =
            Pattern.compile("(?:/video/|/share/video/|modal_id=|item_ids=)(\\d{8,})");

    private DouyinParser() {
    }

    public static class Result {
        public String title;
        public String coverUrl;
        public final List<String> videoUrls = new ArrayList<>();
        public String error;
    }

    public static String extractUrl(String text) {
        if (text == null) {
            return null;
        }
        Matcher m = Pattern.compile("https?://[\\w./?=&%#:+~\\-]+").matcher(text);
        while (m.find()) {
            String url = m.group();
            if (url.contains("douyin.com") || url.contains("iesdouyin.com")) {
                return url;
            }
        }
        return null;
    }

    public static Result parse(Context context, String shareTextOrUrl) {
        Result result = new Result();
        try {
            String url = extractUrl(shareTextOrUrl);
            if (url == null) {
                result.error = "没有找到抖音链接，请把完整分享内容粘贴进来";
                return result;
            }

            String awemeId = resolveAwemeId(url);
            if (awemeId == null) {
                result.error = "无法识别作品 ID，链接可能已失效";
                return result;
            }

            SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            String ttwid = prefs.getString(KEY_TTWID, "");
            JSONObject data = null;
            if (ttwid != null && !ttwid.isEmpty()) {
                data = fetchShareData(awemeId, ttwid);
            }
            if (!hasPlayAddr(data)) {
                // 缓存缺失或已失效：重新注册访客 cookie 再试一次
                String fresh = registerTtwid();
                if (fresh != null) {
                    data = fetchShareData(awemeId, fresh);
                    if (hasPlayAddr(data)) {
                        prefs.edit().putString(KEY_TTWID, fresh).apply();
                    }
                }
            }

            if (!hasPlayAddr(data)) {
                // 老接口兜底，部分账号仍可用
                try {
                    String json = fetch(
                            "https://www.iesdouyin.com/web/api/v2/aweme/iteminfo/?item_ids=" + awemeId,
                            2 * 1024 * 1024, null);
                    if (json.trim().startsWith("{")) {
                        JSONObject legacy = new JSONObject(json);
                        if (hasPlayAddr(legacy)) {
                            data = legacy;
                        }
                    }
                } catch (Exception ignored) {
                }
            }

            if (!hasPlayAddr(data)) {
                result.error = "没有解析到视频（作品可能已删除、私密，或抖音接口临时风控）";
                return result;
            }

            fill(result, data);
            return result;
        } catch (Exception e) {
            result.error = "解析失败：" + e.getMessage();
            return result;
        }
    }

    private static JSONObject fetchShareData(String awemeId, String ttwid) {
        try {
            String html = fetch(
                    "https://www.iesdouyin.com/share/video/" + awemeId + "/",
                    4 * 1024 * 1024, ttwid);
            return extractJson(html);
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean hasPlayAddr(JSONObject data) {
        return data != null && deepFind(data, "play_addr", 0) != null;
    }

    private static void fill(Result result, JSONObject data) {
        JSONObject playAddr = deepFind(data, "play_addr", 0);
        if (playAddr == null) {
            result.error = "没有解析到播放地址";
            return;
        }

        Set<String> candidates = new LinkedHashSet<>();
        String uri = playAddr.optString("uri", "");
        if (!uri.isEmpty()) {
            for (String ratio : new String[]{"1080p", "720p", "540p"}) {
                candidates.add("https://aweme.snssdk.com/aweme/v1/play/?video_id="
                        + uri + "&ratio=" + ratio + "&line=0");
            }
        }
        JSONArray urlList = playAddr.optJSONArray("url_list");
        if (urlList != null) {
            for (int i = 0; i < urlList.length(); i++) {
                String u = urlList.optString(i);
                if (u != null && !u.isEmpty()) {
                    candidates.add(cleanUrl(u));
                }
            }
        }
        result.videoUrls.addAll(candidates);
        if (result.videoUrls.isEmpty()) {
            result.error = "没有解析到可下载的视频地址";
            return;
        }

        result.title = deepFindString(data, "desc", 0);
        if (result.title == null || result.title.isEmpty()) {
            result.title = deepFindString(data, "title", 0);
        }
        JSONObject cover = deepFind(data, "origin_cover", 0);
        if (cover == null) {
            cover = deepFind(data, "cover", 0);
        }
        if (cover != null) {
            JSONArray list = cover.optJSONArray("url_list");
            if (list != null && list.length() > 0) {
                result.coverUrl = list.optString(0);
            }
        }
    }

    static String resolveAwemeId(String url) throws IOException {
        Matcher m = ID_PATTERN.matcher(url);
        if (m.find()) {
            return m.group(1);
        }

        HttpURLConnection conn = open(url, null);
        conn.setInstanceFollowRedirects(true);
        try {
            int code = conn.getResponseCode();
            String finalUrl = conn.getURL().toString();
            m = ID_PATTERN.matcher(finalUrl);
            if (m.find()) {
                return m.group(1);
            }
            if (code < 400) {
                try (InputStream in = conn.getInputStream()) {
                    String body = readLimited(in, 200 * 1024);
                    m = Pattern.compile("(?:aweme_id|modal_id)(?:=|%3D)(\\d{8,})").matcher(body);
                    if (m.find()) {
                        return m.group(1);
                    }
                } catch (Exception ignored) {
                }
            }
            return null;
        } finally {
            conn.disconnect();
        }
    }

    /** 访问 ttwid 注册接口，返回访客 cookie 的值（形如 1%7C...）。 */
    static String registerTtwid() {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(
                    "https://ttwid.bytedance.com/ttwid/union/register/").openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("User-Agent", MOBILE_UA);
            String body = "{\"region\":\"cn\",\"aid\":1768,\"needFid\":false,"
                    + "\"service\":\"www.ixigua.com\",\"migrate_info\":{\"ticket\":\"\","
                    + "\"source\":\"node\"},\"cbUrlProtocol\":\"https\",\"union\":true}";
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes("UTF-8"));
            }
            conn.getResponseCode();

            for (Map.Entry<String, List<String>> entry : conn.getHeaderFields().entrySet()) {
                String name = entry.getKey();
                if (name == null || !name.equalsIgnoreCase("Set-Cookie")) {
                    continue;
                }
                for (String cookie : entry.getValue()) {
                    int i = cookie.indexOf("ttwid=");
                    if (i < 0) {
                        continue;
                    }
                    String value = cookie.substring(i + 6);
                    int semi = value.indexOf(';');
                    if (semi >= 0) {
                        value = value.substring(0, semi);
                    }
                    if (!value.isEmpty()) {
                        return value;
                    }
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    static HttpURLConnection open(String url, String ttwid) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(20000);
        conn.setRequestProperty("User-Agent", MOBILE_UA);
        conn.setRequestProperty("Accept", "text/html,application/json,*/*");
        conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9");
        conn.setRequestProperty("Referer", "https://www.douyin.com/");
        if (ttwid != null && !ttwid.isEmpty()) {
            conn.setRequestProperty("Cookie", "ttwid=" + ttwid);
        }
        return conn;
    }

    public static String fetch(String url, int limit, String ttwid) throws IOException {
        HttpURLConnection conn = open(url, ttwid);
        conn.setInstanceFollowRedirects(true);
        try {
            int code = conn.getResponseCode();
            if (code >= 400) {
                throw new IOException("HTTP " + code);
            }
            try (InputStream in = conn.getInputStream()) {
                return readLimited(in, limit);
            }
        } finally {
            conn.disconnect();
        }
    }

    private static String readLimited(InputStream in, int limit) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[16 * 1024];
        int n;
        int total = 0;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
            total += n;
            if (total >= limit) {
                break;
            }
        }
        return out.toString("UTF-8");
    }

    private static JSONObject extractJson(String html) {
        // 2023 年之后：window._ROUTER_DATA = {...}
        JSONObject data = matchObject(html, "window\\._ROUTER_DATA\\s*=\\s*(\\{.*?\\})\\s*;?\\s*</script>");
        if (data != null) {
            return data;
        }
        // 部分页面：window._SSR_HYDRATED_DATA = {...}
        data = matchObject(html, "window\\._SSR_HYDRATED_DATA\\s*=\\s*(\\{.*?\\})\\s*;?\\s*</script>");
        if (data != null) {
            return data;
        }
        // 老版分享页：<script id="RENDER_DATA">URL 编码的 JSON</script>
        try {
            Matcher m = Pattern.compile(
                    "<script[^>]*id=\"RENDER_DATA\"[^>]*>(.*?)</script>",
                    Pattern.DOTALL).matcher(html);
            if (m.find()) {
                String raw = URLDecoder.decode(m.group(1).trim(), "UTF-8");
                return new JSONObject(raw);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static JSONObject matchObject(String html, String regex) {
        try {
            Matcher m = Pattern.compile(regex, Pattern.DOTALL).matcher(html);
            if (m.find()) {
                return new JSONObject(m.group(1));
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static JSONObject deepFind(Object node, String key, int depth) {
        if (node == null || depth > 20) {
            return null;
        }
        if (node instanceof JSONObject) {
            JSONObject obj = (JSONObject) node;
            JSONObject direct = obj.optJSONObject(key);
            if (direct != null && direct.length() > 0) {
                return direct;
            }
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                JSONObject found = deepFind(obj.opt(keys.next()), key, depth + 1);
                if (found != null) {
                    return found;
                }
            }
        } else if (node instanceof JSONArray) {
            JSONArray arr = (JSONArray) node;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject found = deepFind(arr.opt(i), key, depth + 1);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static String deepFindString(Object node, String key, int depth) {
        if (node == null || depth > 20) {
            return null;
        }
        if (node instanceof JSONObject) {
            JSONObject obj = (JSONObject) node;
            String direct = obj.optString(key, "");
            if (!direct.isEmpty()) {
                return direct;
            }
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String found = deepFindString(obj.opt(keys.next()), key, depth + 1);
                if (found != null) {
                    return found;
                }
            }
        } else if (node instanceof JSONArray) {
            JSONArray arr = (JSONArray) node;
            for (int i = 0; i < arr.length(); i++) {
                String found = deepFindString(arr.opt(i), key, depth + 1);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    static String cleanUrl(String url) {
        String u = url.replace("\\u002F", "/").replace("\\u0026", "&");
        if (u.contains("playwm")) {
            u = u.replace("playwm", "play");
        }
        if (u.contains("watermark=1")) {
            u = u.replace("watermark=1", "watermark=0");
        }
        return u;
    }
}
