package com.hhhky.floatswipe;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** 视频去水印部件：复制抖音分享链接后解析并保存到相册。 */
public class WatermarkActivity extends Activity {

    private EditText etLink;
    private TextView tvStatus;
    private TextView btnParse;
    private TextView btnPaste;
    private ProgressBar progress;
    private LinearLayout resultCard;
    private ImageView ivCover;
    private TextView tvTitle;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private boolean busy;
    private boolean autoParseStarted;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        getWindow().setStatusBarColor(0xFFEFF1F6);
        buildUi();

        String clip = readClipboard();
        if (clip != null && DouyinParser.extractUrl(clip) != null) {
            etLink.setText(clip);
            autoParseStarted = true;
            startParseAndSave();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (autoParseStarted || busy) {
            return;
        }
        boolean empty = etLink.getText() == null || etLink.getText().length() == 0;
        if (empty) {
            String clip = readClipboard();
            if (clip != null && DouyinParser.extractUrl(clip) != null) {
                etLink.setText(clip);
                tvStatus.setText("已从剪贴板读取到抖音链接，点「解析并保存」");
            }
        }
    }

    private void buildUi() {
        FrameLayout root = Ui.pageRoot(this);
        LinearLayout content = Ui.content(this, root);

        content.addView(Ui.header(this, "视频去水印"));

        TextView subtitle = new TextView(this);
        subtitle.setText("复制抖音分享链接，自动解析并保存无水印视频。");
        subtitle.setTextSize(12);
        subtitle.setTextColor(Ui.SUB);
        LinearLayout.LayoutParams subtitleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleLp.topMargin = Ui.dp(this, 10);
        content.addView(subtitle, subtitleLp);

        LinearLayout card = Ui.card(this);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = Ui.dp(this, 16);
        card.setLayoutParams(cardLp);

        TextView label = new TextView(this);
        label.setText("分享链接 / 分享内容");
        label.setTextSize(15);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setTextColor(Ui.INK);
        card.addView(label);

        TextView hint = new TextView(this);
        hint.setText("从抖音复制的整段分享内容直接粘贴即可，短链会自动展开。");
        hint.setTextSize(12);
        hint.setTextColor(Ui.SUB);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintLp.topMargin = Ui.dp(this, 6);
        card.addView(hint, hintLp);

        etLink = new EditText(this);
        etLink.setHint("例如：7.43 复制打开抖音…… https://v.douyin.com/xxxx/");
        etLink.setHintTextColor(0xFFA1A7B3);
        etLink.setTextSize(13);
        etLink.setTextColor(Ui.INK);
        etLink.setMinLines(2);
        etLink.setMaxLines(5);
        etLink.setGravity(Gravity.TOP | Gravity.START);
        etLink.setPadding(Ui.dp(this, 14), Ui.dp(this, 12),
                Ui.dp(this, 14), Ui.dp(this, 12));
        etLink.setBackground(Ui.solid(this, 0xB3F1F2F7, 14));
        LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        inputLp.topMargin = Ui.dp(this, 12);
        card.addView(etLink, inputLp);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams buttonsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        buttonsLp.topMargin = Ui.dp(this, 14);
        card.addView(buttons, buttonsLp);

        btnPaste = Ui.ghostButton(this, "读取剪贴板");
        btnPaste.setOnClickListener(v -> {
            String clip = readClipboard();
            if (clip == null || clip.isEmpty()) {
                toast("剪贴板是空的");
                return;
            }
            etLink.setText(clip);
            if (DouyinParser.extractUrl(clip) == null) {
                tvStatus.setText("剪贴板里没有识别到抖音链接");
            } else {
                tvStatus.setText("已读取，点「解析并保存」");
            }
        });
        buttons.addView(btnPaste, new LinearLayout.LayoutParams(0, Ui.dp(this, 46), 1f));

        LinearLayout.LayoutParams parseLp = new LinearLayout.LayoutParams(0, Ui.dp(this, 46), 1.4f);
        parseLp.leftMargin = Ui.dp(this, 10);
        btnParse = Ui.primaryButton(this, "解析并保存", Ui.BLUE_1, Ui.BLUE_2);
        btnParse.setOnClickListener(v -> startParseAndSave());
        buttons.addView(btnParse, parseLp);

        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams statusRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusRowLp.topMargin = Ui.dp(this, 14);
        card.addView(statusRow, statusRowLp);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleSmall);
        progress.setIndeterminate(true);
        progress.setVisibility(View.GONE);
        statusRow.addView(progress, new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));

        tvStatus = new TextView(this);
        tvStatus.setText("等待解析");
        tvStatus.setTextSize(12);
        tvStatus.setTextColor(Ui.SUB);
        tvStatus.setLineSpacing(Ui.dp(this, 3), 1f);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusLp.leftMargin = Ui.dp(this, 8);
        statusRow.addView(tvStatus, statusLp);

        content.addView(card);

        resultCard = Ui.card(this);
        LinearLayout.LayoutParams resultLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        resultLp.topMargin = Ui.dp(this, 14);
        resultCard.setLayoutParams(resultLp);
        resultCard.setVisibility(View.GONE);

        ivCover = new ImageView(this);
        ivCover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable coverBg = new GradientDrawable();
        coverBg.setColor(0x33FFFFFF);
        coverBg.setCornerRadius(Ui.dp(this, 14));
        ivCover.setBackground(coverBg);
        ivCover.setClipToOutline(true);
        resultCard.addView(ivCover, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 200)));

        tvTitle = new TextView(this);
        tvTitle.setTextSize(13);
        tvTitle.setTextColor(Ui.INK);
        tvTitle.setLineSpacing(Ui.dp(this, 3), 1f);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = Ui.dp(this, 12);
        resultCard.addView(tvTitle, titleLp);

        TextView savedHint = new TextView(this);
        savedHint.setText("已保存到相册（相册 → Movies → 实用部件）");
        savedHint.setTextSize(12);
        savedHint.setTextColor(0xFF047857);
        LinearLayout.LayoutParams savedLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        savedLp.topMargin = Ui.dp(this, 8);
        resultCard.addView(savedHint, savedLp);

        content.addView(resultCard);

        TextView footer = new TextView(this);
        footer.setText("仅支持视频作品，图文暂不支持。解析结果仅供个人学习使用，请勿用于商业传播。");
        footer.setTextSize(11);
        footer.setTextColor(Ui.TERTIARY);
        footer.setLineSpacing(Ui.dp(this, 4), 1f);
        LinearLayout.LayoutParams footerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        footerLp.topMargin = Ui.dp(this, 18);
        content.addView(footer, footerLp);

        setContentView(root);
    }

    // ---------------- 解析与下载 ----------------

    private void startParseAndSave() {
        if (busy) {
            return;
        }
        final String input = etLink.getText() == null ? "" : etLink.getText().toString().trim();
        if (input.isEmpty()) {
            toast("请先粘贴抖音分享链接");
            return;
        }
        setBusy(true, "正在解析…");
        resultCard.setVisibility(View.GONE);
        ivCover.setImageDrawable(null);

        new Thread(() -> {
            DouyinParser.Result result = DouyinParser.parse(WatermarkActivity.this, input);
            if (result.error != null) {
                post(() -> setBusy(false, result.error));
                return;
            }
            final String title = result.title == null ? "" : result.title;
            post(() -> tvTitle.setText(title));
            if (result.coverUrl != null) {
                loadCover(result.coverUrl);
            }

            Uri saved = null;
            String lastError = null;
            for (String url : result.videoUrls) {
                try {
                    post(() -> setBusy(true, "正在下载视频…"));
                    saved = saveVideo(url);
                    if (saved != null) {
                        break;
                    }
                } catch (Exception e) {
                    lastError = e.getMessage();
                }
            }

            final Uri finalSaved = saved;
            final String finalError = lastError;
            post(() -> {
                if (finalSaved != null) {
                    setBusy(false, "已保存成功");
                    resultCard.setVisibility(View.VISIBLE);
                } else {
                    setBusy(false, "下载失败：" + (finalError == null ? "未知错误" : finalError));
                }
            });
        }, "douyin-parse").start();
    }

    private void loadCover(String url) {
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                conn.setRequestProperty("User-Agent", DouyinParser.MOBILE_UA);
                conn.setInstanceFollowRedirects(true);
                try (InputStream in = conn.getInputStream()) {
                    BitmapFactory.Options opts = new BitmapFactory.Options();
                    opts.inSampleSize = 2;
                    Bitmap bmp = BitmapFactory.decodeStream(in, null, opts);
                    if (bmp != null) {
                        post(() -> {
                            ivCover.setImageBitmap(bmp);
                            resultCard.setVisibility(View.VISIBLE);
                        });
                    }
                }
                conn.disconnect();
            } catch (Exception ignored) {
            }
        }, "douyin-cover").start();
    }

    private Uri saveVideo(String url) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(30000);
        conn.setInstanceFollowRedirects(true);
        conn.setRequestProperty("User-Agent", DouyinParser.MOBILE_UA);
        conn.setRequestProperty("Referer", "https://www.douyin.com/");

        int code = conn.getResponseCode();
        if (code != 200) {
            conn.disconnect();
            throw new IOException("HTTP " + code);
        }
        String type = conn.getContentType();
        if (type != null && type.contains("text/html")) {
            conn.disconnect();
            throw new IOException("返回的是网页而不是视频");
        }
        long length = conn.getContentLengthLong();
        if (length > 0 && length < 50 * 1024) {
            conn.disconnect();
            throw new IOException("视频数据异常");
        }

        ContentValues values = new ContentValues();
        values.put(MediaStore.Video.Media.DISPLAY_NAME,
                "douyin_" + System.currentTimeMillis() + ".mp4");
        values.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
        values.put(MediaStore.Video.Media.RELATIVE_PATH,
                Environment.DIRECTORY_MOVIES + "/实用部件");
        values.put(MediaStore.Video.Media.IS_PENDING, 1);

        Uri uri = getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) {
            conn.disconnect();
            throw new IOException("无法创建相册文件");
        }

        try (InputStream in = conn.getInputStream();
             OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) {
                throw new IOException("无法写入相册");
            }
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
        } catch (Exception e) {
            getContentResolver().delete(uri, null, null);
            conn.disconnect();
            throw new IOException(e.getMessage() == null ? "下载中断" : e.getMessage());
        }
        conn.disconnect();

        ContentValues done = new ContentValues();
        done.put(MediaStore.Video.Media.IS_PENDING, 0);
        getContentResolver().update(uri, done, null, null);
        return uri;
    }

    // ---------------- 工具 ----------------

    private void setBusy(boolean isBusy, String status) {
        busy = isBusy;
        progress.setVisibility(isBusy ? View.VISIBLE : View.GONE);
        tvStatus.setText(status);
        btnParse.setEnabled(!isBusy);
        btnParse.setAlpha(isBusy ? 0.5f : 1f);
        btnPaste.setEnabled(!isBusy);
        btnPaste.setAlpha(isBusy ? 0.5f : 1f);
    }

    private void post(Runnable r) {
        ui.post(r);
    }

    private String readClipboard() {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip()) {
            return null;
        }
        ClipData clip = cm.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) {
            return null;
        }
        CharSequence text = clip.getItemAt(0).coerceToText(this);
        return text == null ? null : text.toString();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
