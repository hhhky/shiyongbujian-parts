package com.hhhky.floatswipe;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/** 远程公告与自动更新：与「卷王课桌」同一套 announce.json 机制。 */
public final class UpdateChecker {

    private static final String[] ANNOUNCE_URLS = {
            "https://hhhky.github.io/shiyongbujian-parts/announce.json",
            "https://raw.githubusercontent.com/hhhky/shiyongbujian-parts/main/announce.json",
            "https://ghfast.top/https://raw.githubusercontent.com/hhhky/shiyongbujian-parts/main/announce.json",
            "https://gh-proxy.org/https://raw.githubusercontent.com/hhhky/shiyongbujian-parts/main/announce.json"
    };

    private static final String PREFS = "cfg";
    private static final String KEY_SEEN = "announce_seen";

    private static boolean checking;

    public static class Info {
        public long id;
        public String title = "";
        public String body = "";
        public String notes = "";
        public String version = "";
        public String minVersion = "";
        public String button = "";
        public boolean force;
        public final List<String> urls = new ArrayList<>();
    }

    private UpdateChecker() {
    }

    public static String appVersion(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "0";
        }
    }

    /** manual=true 时没有新版本会给提示；自动检查则静默。 */
    public static void check(Activity activity, boolean manual) {
        check(activity, manual, null);
    }

    public static void check(Activity activity, boolean manual, Runnable done) {
        if (checking || activity.isFinishing()) {
            if (done != null) {
                done.run();
            }
            return;
        }
        checking = true;
        new Thread(() -> {
            String json = fetchAnnounce();
            activity.runOnUiThread(() -> {
                checking = false;
                try {
                    if (activity.isFinishing()) {
                        return;
                    }
                    if (json == null) {
                        if (manual) {
                            toast(activity, "检查失败，请检查网络后重试");
                        }
                        return;
                    }
                    List<Info> items = parse(json);
                    Info update = newestUpdate(items, appVersion(activity));
                    if (update != null) {
                        UpdateDialog.showUpdate(activity, update);
                        return;
                    }
                    if (manual) {
                        toast(activity, "已是最新版本 v" + appVersion(activity));
                        return;
                    }
                    Info notice = pickUnseenNotice(activity, items);
                    if (notice != null) {
                        UpdateDialog.showNotice(activity, notice);
                    }
                } finally {
                    if (done != null) {
                        done.run();
                    }
                }
            });
        }, "announce-check").start();
    }

    private static String fetchAnnounce() {
        for (String base : ANNOUNCE_URLS) {
            HttpURLConnection conn = null;
            try {
                String url = base + (base.contains("?") ? "&" : "?") + "t=" + System.currentTimeMillis();
                conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(12000);
                conn.setInstanceFollowRedirects(true);
                conn.setRequestProperty("User-Agent", "shiyongbujian-parts");
                conn.setRequestProperty("Cache-Control", "no-cache");
                int code = conn.getResponseCode();
                if (code != 200) {
                    continue;
                }
                try (InputStream in = conn.getInputStream()) {
                    String text = read(in, 512 * 1024).trim();
                    if (text.startsWith("﻿")) {
                        text = text.substring(1);
                    }
                    if (!text.startsWith("{") && !text.startsWith("[")) {
                        continue;
                    }
                    return text;
                }
            } catch (Exception ignored) {
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        }
        return null;
    }

    private static String read(InputStream in, int limit) throws Exception {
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

    private static List<Info> parse(String json) {
        List<Info> list = new ArrayList<>();
        try {
            JSONArray arr;
            if (json.startsWith("[")) {
                arr = new JSONArray(json);
            } else {
                arr = new JSONArray().put(new JSONObject(json));
            }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) {
                    continue;
                }
                Info info = new Info();
                info.id = o.optLong("id", 0);
                info.title = o.optString("title", "");
                info.body = o.optString("body", "");
                info.notes = o.optString("notes", "");
                info.version = o.optString("version", "");
                info.minVersion = o.optString("minVersion", "");
                info.button = o.optString("button", "");
                info.force = o.optBoolean("force", false);
                JSONArray urls = o.optJSONArray("urls");
                if (urls != null) {
                    for (int j = 0; j < urls.length(); j++) {
                        String u = urls.optString(j, "");
                        if (!u.isEmpty()) {
                            info.urls.add(u);
                        }
                    }
                }
                String single = o.optString("url", "");
                if (!single.isEmpty()) {
                    info.urls.add(single);
                }
                if (!info.title.isEmpty() || !info.version.isEmpty()) {
                    list.add(info);
                }
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private static Info newestUpdate(List<Info> items, String current) {
        Info best = null;
        for (Info i : items) {
            if (i.version.isEmpty() || !versionLess(current, i.version)) {
                continue;
            }
            if (best == null || versionLess(best.version, i.version)) {
                best = i;
            }
        }
        return best;
    }

    private static Info pickUnseenNotice(Activity a, List<Info> items) {
        SharedPreferences p = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String seen = "|" + p.getString(KEY_SEEN, "") + "|";
        String current = appVersion(a);
        for (Info i : items) {
            if (i.id == 0 || i.title.isEmpty()) {
                continue;
            }
            if (!i.version.isEmpty() && versionLess(current, i.version)) {
                continue; // 这条已经作为更新提示过
            }
            if (!i.minVersion.isEmpty() && !versionLess(current, i.minVersion)) {
                continue;
            }
            if (seen.contains("|" + i.id + "|")) {
                continue;
            }
            return i;
        }
        return null;
    }

    public static void markSeen(Activity a, long id) {
        if (id == 0) {
            return;
        }
        SharedPreferences p = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = p.getString(KEY_SEEN, "");
        if (("|" + raw + "|").contains("|" + id + "|")) {
            return;
        }
        String next = raw.isEmpty() ? String.valueOf(id) : raw + "," + id;
        String[] parts = next.split(",");
        if (parts.length > 50) {
            StringBuilder sb = new StringBuilder();
            for (int i = parts.length - 50; i < parts.length; i++) {
                if (sb.length() > 0) {
                    sb.append(',');
                }
                sb.append(parts[i]);
            }
            next = sb.toString();
        }
        p.edit().putString(KEY_SEEN, next).apply();
    }

    static boolean versionLess(String current, String target) {
        String[] a = String.valueOf(current).split("\\.");
        String[] b = String.valueOf(target).split("\\.");
        int n = Math.max(a.length, b.length);
        for (int i = 0; i < n; i++) {
            int x = i < a.length ? parseInt(a[i]) : 0;
            int y = i < b.length ? parseInt(b[i]) : 0;
            if (x != y) {
                return x < y;
            }
        }
        return false;
    }

    private static int parseInt(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private static void toast(Activity a, String msg) {
        Toast.makeText(a, msg, Toast.LENGTH_SHORT).show();
    }
}
