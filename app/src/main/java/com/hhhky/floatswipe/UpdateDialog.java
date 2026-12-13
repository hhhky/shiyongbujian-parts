package com.hhhky.floatswipe;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

/** 更新/公告弹窗：玻璃卡片风格，支持多线路下载并拉起系统安装。 */
public final class UpdateDialog {

    private static boolean showing;

    private UpdateDialog() {
    }

    public static void showUpdate(Activity a, UpdateChecker.Info info) {
        if (showing) {
            return;
        }

        Dialog dlg = new Dialog(a);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        FrameLayout container = new FrameLayout(a);
        int margin = Ui.dp(a, 24);
        container.setPadding(margin, margin, margin, margin);

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(a, 22), Ui.dp(a, 20), Ui.dp(a, 22), Ui.dp(a, 18));
        card.setBackground(Ui.solid(a, 0xFFF9FAFD, 26));
        card.setElevation(Ui.dp(a, 18));

        TextView kicker = new TextView(a);
        kicker.setText("发现新版本");
        kicker.setTextSize(12);
        kicker.setTypeface(Typeface.DEFAULT_BOLD);
        kicker.setTextColor(0xFF7C3AED);
        card.addView(kicker);

        TextView version = new TextView(a);
        version.setText("v" + info.version);
        version.setTextSize(24);
        version.setTypeface(Typeface.DEFAULT_BOLD);
        version.setTextColor(Ui.INK);
        LinearLayout.LayoutParams versionLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        versionLp.topMargin = Ui.dp(a, 4);
        card.addView(version, versionLp);

        if (!info.body.isEmpty()) {
            TextView body = new TextView(a);
            body.setText(info.body);
            body.setTextSize(13);
            body.setTextColor(Ui.SUB);
            body.setLineSpacing(Ui.dp(a, 4), 1f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(a, 8);
            card.addView(body, lp);
        }

        if (!info.notes.isEmpty()) {
            TextView notes = new TextView(a);
            notes.setText(bulletText(info.notes));
            notes.setTextSize(12.5f);
            notes.setTextColor(0xFF4B5563);
            notes.setLineSpacing(Ui.dp(a, 4), 1f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(a, 12);
            card.addView(notes, lp);
        }

        LinearLayout buttons = new LinearLayout(a);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams buttonsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        buttonsLp.topMargin = Ui.dp(a, 18);
        card.addView(buttons, buttonsLp);

        TextView update = Ui.primaryButton(a,
                info.button.isEmpty() ? "立即更新" : info.button, 0xFF8B5CF6, 0xFF6366F1);
        TextView later = Ui.ghostButton(a, "稍后");
        buttons.addView(update, new LinearLayout.LayoutParams(0, Ui.dp(a, 46), 1f));
        LinearLayout.LayoutParams laterLp = new LinearLayout.LayoutParams(Ui.dp(a, 84), Ui.dp(a, 46));
        laterLp.leftMargin = Ui.dp(a, 10);
        buttons.addView(later, laterLp);

        later.setOnClickListener(v -> dlg.dismiss());

        if (info.urls.isEmpty()) {
            update.setText("暂无下载地址");
            update.setEnabled(false);
            update.setAlpha(0.6f);
        } else {
            update.setOnClickListener(v -> attempt(a, dlg, info, 0, update));
        }

        container.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dlg.setContentView(container);
        dlg.setCanceledOnTouchOutside(true);
        dlg.setOnDismissListener(d -> showing = false);

        showing = true;
        dlg.show();
        styleWindow(dlg);
    }

    public static void showNotice(Activity a, UpdateChecker.Info info) {
        if (showing) {
            return;
        }

        Dialog dlg = new Dialog(a);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        FrameLayout container = new FrameLayout(a);
        int margin = Ui.dp(a, 24);
        container.setPadding(margin, margin, margin, margin);

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(a, 22), Ui.dp(a, 20), Ui.dp(a, 22), Ui.dp(a, 18));
        card.setBackground(Ui.solid(a, 0xFFF9FAFD, 26));
        card.setElevation(Ui.dp(a, 18));

        TextView kicker = new TextView(a);
        kicker.setText("公告");
        kicker.setTextSize(12);
        kicker.setTypeface(Typeface.DEFAULT_BOLD);
        kicker.setTextColor(0xFF7C3AED);
        card.addView(kicker);

        TextView title = new TextView(a);
        title.setText(info.title);
        title.setTextSize(19);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Ui.INK);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = Ui.dp(a, 6);
        card.addView(title, titleLp);

        if (!info.body.isEmpty()) {
            TextView body = new TextView(a);
            body.setText(info.body);
            body.setTextSize(13);
            body.setTextColor(Ui.SUB);
            body.setLineSpacing(Ui.dp(a, 4), 1f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(a, 10);
            card.addView(body, lp);
        }

        TextView ok = Ui.primaryButton(a, "知道了", 0xFF8B5CF6, 0xFF6366F1);
        ok.setOnClickListener(v -> dlg.dismiss());
        LinearLayout.LayoutParams okLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 46));
        okLp.topMargin = Ui.dp(a, 18);
        card.addView(ok, okLp);

        container.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dlg.setContentView(container);
        dlg.setCanceledOnTouchOutside(!info.force);
        dlg.setCancelable(!info.force);
        dlg.setOnDismissListener(d -> {
            showing = false;
            UpdateChecker.markSeen(a, info.id);
        });

        showing = true;
        dlg.show();
        styleWindow(dlg);
    }

    private static void styleWindow(Dialog dlg) {
        Window w = dlg.getWindow();
        if (w == null) {
            return;
        }
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.setDimAmount(0.35f);
        w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
        w.setGravity(Gravity.CENTER);
    }

    private static String bulletText(String notes) {
        StringBuilder sb = new StringBuilder();
        for (String line : notes.split("\\n")) {
            String s = line.trim();
            if (s.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append("· ").append(s);
        }
        return sb.toString();
    }

    // ---------------- 下载与安装 ----------------

    private interface Progress {
        void onProgress(int pct);
    }

    private static void attempt(Activity a, Dialog dlg, UpdateChecker.Info info,
                                int index, TextView btn) {
        if (index >= info.urls.size()) {
            return;
        }
        final String url = info.urls.get(index);
        final boolean more = index + 1 < info.urls.size();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !a.getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(a, "请先允许「安装未知应用」后重试", Toast.LENGTH_SHORT).show();
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + a.getPackageName()));
                a.startActivity(i);
            } catch (Exception ignored) {
            }
            btn.setText("请允许安装应用后重试");
            btn.setEnabled(true);
            btn.setOnClickListener(v -> attempt(a, dlg, info, index, btn));
            return;
        }

        btn.setEnabled(false);
        btn.setAlpha(0.85f);
        btn.setText(index == 0 ? "准备下载…" : "换线路重试…");

        final String fileName = "shiyongbujian-parts-" + info.version + ".apk";

        new Thread(() -> {
            try {
                File apk = download(a, url, fileName, more,
                        pct -> a.runOnUiThread(() -> btn.setText("下载中 " + pct + "%")));
                a.runOnUiThread(() -> {
                    btn.setText("正在打开安装程序…");
                    install(a, apk);
                    dlg.dismiss();
                });
            } catch (Exception e) {
                final String msg = e.getMessage() == null ? "下载失败" : e.getMessage();
                a.runOnUiThread(() -> {
                    if (more) {
                        attempt(a, dlg, info, index + 1, btn);
                    } else {
                        btn.setText("下载失败，点此重试");
                        btn.setEnabled(true);
                        btn.setAlpha(1f);
                        btn.setOnClickListener(v -> attempt(a, dlg, info, 0, btn));
                        Toast.makeText(a, msg, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }, "apk-download").start();
    }

    private static File download(Activity a, String url, String fileName,
                                 boolean strict, Progress progress) throws Exception {
        File dir = new File(a.getCacheDir(), "updates");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new Exception("无法创建下载目录");
        }
        String name = fileName.replaceAll("[^A-Za-z0-9._-]", "_");
        File target = new File(dir, name);
        File part = new File(dir, name + ".part");

        HttpURLConnection conn = null;
        String current = url;
        for (int hop = 0; hop < 6; hop++) {
            conn = (HttpURLConnection) new URL(current).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.setInstanceFollowRedirects(false);
            conn.setRequestProperty("User-Agent", "shiyongbujian-parts");
            conn.setRequestProperty("Accept-Encoding", "identity");
            int code = conn.getResponseCode();
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                String next = conn.getHeaderField("Location");
                conn.disconnect();
                conn = null;
                if (next == null) {
                    throw new Exception("下载地址跳转失败");
                }
                current = next;
                continue;
            }
            if (code != 200) {
                throw new Exception("下载失败（HTTP " + code + "）");
            }
            break;
        }
        if (conn == null) {
            throw new Exception("下载地址跳转失败");
        }

        long total = conn.getContentLength();
        long done = 0;
        long startedAt = System.currentTimeMillis();
        int lastPct = -1;
        byte[] buf = new byte[65536];
        try (InputStream in = conn.getInputStream();
             FileOutputStream out = new FileOutputStream(part)) {
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                done += n;

                if (strict) {
                    long elapsed = System.currentTimeMillis() - startedAt;
                    if (elapsed > 8000 && done * 1000 / elapsed < 40960) {
                        throw new Exception("线路太慢");
                    }
                }
                if (total > 0) {
                    int pct = (int) (done * 100 / total);
                    if (pct != lastPct && pct % 2 == 0) {
                        lastPct = pct;
                        progress.onProgress(pct);
                    }
                }
            }
        } finally {
            conn.disconnect();
        }

        if (part.length() <= 0) {
            throw new Exception("下载内容为空");
        }
        if (target.exists() && !target.delete()) {
            throw new Exception("无法覆盖旧安装包");
        }
        if (!part.renameTo(target)) {
            throw new Exception("安装包保存失败");
        }
        return target;
    }

    private static void install(Activity a, File apk) {
        try {
            Uri uri = Uri.parse("content://" + a.getPackageName()
                    + ".apkprovider/" + apk.getName());
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Exception e) {
            Toast.makeText(a, "无法启动安装程序", Toast.LENGTH_SHORT).show();
        }
    }
}
