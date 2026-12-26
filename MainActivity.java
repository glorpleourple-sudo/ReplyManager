package com.example.replymanager;

import android.app.Activity;
import android.app.Notification;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static View card;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        page.setPadding(dp(this, 24), dp(this, 24), dp(this, 24), dp(this, 24));
        page.setBackgroundColor(Color.parseColor("#030A1C"));
        page.addView(text(this, "Reply Manager", 30, "#FFFFFF"));
        page.addView(text(this, "Do steps 1 and 2 once.", 15, "#93A9D6"));
        page.addView(pill(this, "1. Allow pop-up", v -> startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())))));
        page.addView(pill(this, "2. Allow notification access", v -> startActivity(
                new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))));
        page.addView(pill(this, "Test pop-up", v -> {
            Context app = getApplicationContext();
            new Handler(Looper.getMainLooper()).postDelayed(
                    () -> show(app, "Sam", "you on tonight?"), 3000);
        }));
        setContentView(page);
    }

    public static class Listener extends NotificationListenerService {
        @Override
        public void onNotificationPosted(StatusBarNotification n) {
            String app = n.getPackageName();
            String apps = " com.discord com.facebook.orca com.facebook.talk com.facebook.katana "
                    + "com.juphoon.justalk com.justalk.kids.android com.whatsapp "
                    + "com.instagram.android com.snapchat.android org.telegram.messenger "
                    + "com.google.android.apps.messaging com.samsung.android.messaging ";
            if (!apps.contains(" " + app + " ")) return;
            Notification note = n.getNotification();
            int skip = Notification.FLAG_GROUP_SUMMARY | Notification.FLAG_ONGOING_EVENT;
            if ((note.flags & skip) != 0) return;
            CharSequence who = note.extras.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence msg = note.extras.getCharSequence(Notification.EXTRA_TEXT);
            if (who == null || msg == null) return;
            show(this, who.toString(), msg.toString());
        }
    }

    static void show(Context c, String who, String msg) {
        if (!Settings.canDrawOverlays(c)) return;
        WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        if (card != null) close(wm);

        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(c, 18), dp(c, 18), dp(c, 18), dp(c, 18));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#162C5E"), Color.parseColor("#0B1735")});
        bg.setCornerRadius(dp(c, 32));
        bg.setStroke(dp(c, 1), Color.parseColor("#2D4F99"));
        box.setBackground(bg);
        box.setElevation(dp(c, 16));
        box.addView(text(c, "New message from " + who, 14, "#2E9BFF"));
        TextView body = text(c, msg, 18, "#FFFFFF");
        body.setMaxLines(5);
        box.addView(body);
        box.addView(pill(c, "Close", v -> close(wm)));

        LinearLayout frame = new LinearLayout(c);
        frame.setPadding(dp(c, 12), dp(c, 20), dp(c, 12), dp(c, 20));
        frame.setClipToPadding(false);
        frame.addView(box, new LinearLayout.LayoutParams(-1, -2));

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-1, -2,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.BOTTOM;
        card = frame;
        wm.addView(frame, p);
        box.setTranslationY(dp(c, 400));
        box.animate().translationY(0).setDuration(350);
    }

    static void close(WindowManager wm) {
        if (card == null) return;
        wm.removeView(card);
        card = null;
    }

    static TextView text(Context c, String s, int size, String color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.parseColor(color));
        t.setPadding(0, dp(c, 4), 0, dp(c, 4));
        return t;
    }

    static Button pill(Context c, String s, View.OnClickListener click) {
        Button b = new Button(c);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextColor(Color.parseColor("#2E9BFF"));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#172A55"));
        bg.setCornerRadius(dp(c, 30));
        b.setBackground(bg);
        b.setElevation(dp(c, 4));
        b.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(c, 48));
        lp.topMargin = dp(c, 10);
        b.setLayoutParams(lp);
        return b;
    }

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }
}
