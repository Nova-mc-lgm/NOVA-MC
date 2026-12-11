package com.nova.mcbe;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

public class OverlayService extends Service {
    private WindowManager windowManager;
    private View panel;
    private WindowManager.LayoutParams params;
    private boolean expanded = false;
    private static final String CHANNEL_ID = "nova_overlay";
    private static final int NOTIFICATION_ID = 7321;

    @Override
    public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }
        promoteToForeground();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        createPanel();
    }


    private void promoteToForeground() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "NOVA floating panel", NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(channel);
            Notification notification = new Notification.Builder(this, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_menu_view)
                    .setContentTitle("NOVA floating panel is active")
                    .setContentText("Tap the NOVA bubble to open quick access.")
                    .setOngoing(true)
                    .build();
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
        }
    }

    private void createPanel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(12, 10, 12, 10);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.rgb(9, 17, 31));
        bg.setCornerRadius(22);
        bg.setStroke(2, Color.rgb(16, 207, 255));
        box.setBackground(bg);

        TextView bubble = text("NOVA  ◈", 13, Color.rgb(16, 207, 255), true);
        bubble.setGravity(Gravity.CENTER);
        bubble.setPadding(8, 8, 8, 8);
        box.addView(bubble);
        bubble.setOnClickListener(v -> toggleExpanded(box));
        bubble.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float downX, downY;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    startX = params.x; startY = params.y;
                    downX = e.getRawX(); downY = e.getRawY();
                    return true;
                }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    params.x = startX - (int) (e.getRawX() - downX);
                    params.y = startY + (int) (e.getRawY() - downY);
                    try { windowManager.updateViewLayout(panel, params); } catch (Exception ignored) { }
                    return true;
                }
                if (e.getAction() == MotionEvent.ACTION_UP) {
                    if (Math.abs(e.getRawX() - downX) < 8 && Math.abs(e.getRawY() - downY) < 8) toggleExpanded(box);
                    return true;
                }
                return false;
            }
        });

        addPageButton(box, "OPEN NOVA", "Home");
        addPageButton(box, "OPEN MODS", "Mods");
        addPageButton(box, "OPEN TEXTURES", "Textures");
        addPageButton(box, "OPEN SKINS", "Skins & Capes");
        TextView close = text("CLOSE PANEL", 10, Color.LTGRAY, false);
        close.setPadding(10, 8, 10, 8);
        close.setGravity(Gravity.CENTER);
        close.setOnClickListener(v -> stopSelf());
        box.addView(close);
        panel = box;

        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.END;
        params.x = 20;
        params.y = 180;
        try { windowManager.addView(panel, params); }
        catch (Exception e) { stopSelf(); }
        setExpandedChildren(box, false);
    }

    private void addPageButton(LinearLayout box, String title, String page) {
        TextView item = text(title, 10, Color.WHITE, true);
        item.setPadding(10, 9, 10, 9);
        item.setGravity(Gravity.CENTER);
        item.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.putExtra("nova_page", page);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
        });
        box.addView(item);
    }

    private void toggleExpanded(LinearLayout box) {
        expanded = !expanded;
        setExpandedChildren(box, expanded);
    }

    private void setExpandedChildren(LinearLayout box, boolean show) {
        for (int i = 1; i < box.getChildCount(); i++) box.getChildAt(i).setVisibility(show ? View.VISIBLE : View.GONE);
        box.requestLayout();
    }

    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        t.setIncludeFontPadding(false);
        return t;
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) { return START_NOT_STICKY; }

    @Override public void onDestroy() {
        if (windowManager != null && panel != null) {
            try { windowManager.removeView(panel); } catch (Exception ignored) { }
        }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
