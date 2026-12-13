package com.hhhky.floatswipe;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Context;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

/**
 * 无障碍服务：唯一职责是把一次「上滑」手势注入到系统里。
 * Android 不允许普通应用直接模拟触摸，这是免 root 的唯一正规途径。
 */
public class SwipeAccessibilityService extends AccessibilityService {

    private static volatile SwipeAccessibilityService instance;

    public static boolean isConnected() {
        return instance != null;
    }

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onDestroy() {
        if (instance == this) {
            instance = null;
        }
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // 只做手势注入，不需要监听任何内容事件
    }

    @Override
    public void onInterrupt() {
    }

    /** 从屏幕下方向上滑，模拟「下一个视频」。返回 false 表示服务未就绪或手势被系统拒绝。 */
    public static boolean performSwipeUp(Context context) {
        SwipeAccessibilityService service = instance;
        if (service == null) {
            return false;
        }
        int width;
        int height;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
            if (wm == null) {
                return false;
            }
            Rect bounds = wm.getCurrentWindowMetrics().getBounds();
            width = bounds.width();
            height = bounds.height();
        } else {
            DisplayMetrics dm = context.getResources().getDisplayMetrics();
            width = dm.widthPixels;
            height = dm.heightPixels;
        }

        float x = width / 2f;
        Path path = new Path();
        path.moveTo(x, height * 0.78f);
        path.lineTo(x, height * 0.24f);

        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(path, 0, 280);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(stroke)
                .build();
        return service.dispatchGesture(gesture, null, null);
    }
}
