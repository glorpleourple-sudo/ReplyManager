package com.example.replymanager;

import android.animation.ValueAnimator;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.service.notification.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.Scanner;
import org.json.*;

public class MainActivity extends Activity {
    private static View card;
    private static final Handler main = new Handler(Looper.getMainLooper());
    private EditText samples, url, code;
    private Switch pause;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        SharedPreferences s = prefs(this);
        LinearLayout page = column(this);
        page.addView(text(this, "Reply Manager", 30, "#FFFFFF"));
        page.addView(pill(this, "1. Allow pop-up", v -> startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())))));
        page.addView(pill(this, "2. Allow notification access", v -> startActivity(
                new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))));
        samples = field(page, "10 messages how you text, one per line", s.getString("samples", ""), 6);
        url = field(page, "Supabase function link", s.getString("url", ""), 1);
        code = field(page, "Your app code", s.getString("code", ""), 1);
        pause = new Switch(this);
        pause.setText("Quiet mode");
        pause.setTextColor(Color.WHITE);
        pause.setChecked(s.getBoolean("pause", false));
        pause.setOnCheckedChangeListener((b, on) -> save());
        page.addView(pause);
        page.addView(pill(this, "Save", v -> {
            save();
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
        }));
        page.addView(pill(this, "Test pop-up", v -> {
            save();
            Context app = getApplicationContext();
            main.postDelayed(() -> show(app, "Sam", "you on tonight?", null, true), 3000);
        }));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#030A1C"));
        scroll.addView(page);
        setContentView(scroll);
    }

    private void save() {
        prefs(this).edit().putString("samples", samples.getText().toString())
                .putString("url", url.getText().toString().trim())
                .putString("code", code.getText().toString().trim())
                .putBoolean("pause", pause.isChecked()).apply();
    }

    private EditText field(LinearLayout page, String hint, String value, int lines) {
        page.addView(text(this, hint, 14, "#93A9D6"));
        EditText e = new EditText(this);
        e.setText(value);
        e.setTextColor(Color.WHITE);
        e.setMinLines(lines);
        e.setSingleLine(lines == 1);
        page.addView(e);
        return e;
    }

    public static class Listener extends NotificationListenerService {
        @Override
        public void onNotificationPosted(StatusBarNotification n) {
            String app = n.getPackageName();
            String apps = " com.discord com.facebook.orca com.facebook.talk com.facebook.katana "
                    + "com.juphoon.justalk com.justalk.kids.android com.whatsapp "
                    + "com.instagram.android com.snapchat.android org.telegram.messenger "
                    + "com.google.android.apps.messaging com.samsung.android.messaging ";
            if (!apps.contains(" " + app + " ") || prefs(this).getBoolean("pause", false)) return;
            Notification note = n.getNotification();
            int skip = Notification.FLAG_GROUP_SUMMARY | Notification.FLAG_ONGOING_EVENT;
            if ((note.flags & skip) != 0) return;
            CharSequence who = note.extras.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence msg = note.extras.getCharSequence(Notification.EXTRA_TEXT);
            if (who == null || msg == null) return;
            Notification.Action reply = null;
            if (note.actions != null) {
                for (Notification.Action a : note.actions) {
                    if (a.getRemoteInputs() != null) reply = a;
                }
            }
            // Messages from kids' apps are never sent to the AI
            boolean ai = !app.equals("com.facebook.talk") && !app.equals("com.justalk.kids.android");
            show(this, who.toString(), msg.toString(), reply, ai);
        }
    }

    static void show(Context c, String who, String msg, Notification.Action action, boolean ai) {
        if (!Settings.canDrawOverlays(c)) return;
        WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        close(wm);

        LinearLayout box = column(c);
        box.setBackground(round(c, 32, "#162C5E", "#0B1735"));
        box.setElevation(dp(c, 16));
        box.addView(text(c, "New message from " + who, 14, "#2E9BFF"));
        TextView body = text(c, msg, 18, "#FFFFFF");
        body.setMaxLines(5);
        box.addView(body);
        LinearLayout options = new LinearLayout(c);
        options.setOrientation(LinearLayout.VERTICAL);
        box.addView(options);

        LinearLayout frame = new LinearLayout(c);
        frame.setPadding(dp(c, 12), dp(c, 20), dp(c, 12), dp(c, 20));
        frame.setClipToPadding(false);
        frame.addView(box, new LinearLayout.LayoutParams(-1, -2));

        if (ai) {
            options.addView(pill(c, "Suggest replies", v -> suggest(c, msg, action, options, frame, wm)));
        }
        box.addView(pill(c, "Close", v -> close(wm)));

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

    static void suggest(Context c, String msg, Notification.Action action,
                        LinearLayout options, View mine, WindowManager wm) {
        options.removeAllViews();
        for (int i = 0; i < 3; i++) options.addView(shine(c));
        SharedPreferences s = prefs(c);
        new Thread(() -> {
            try {
                HttpURLConnection h = (HttpURLConnection) new URL(s.getString("url", "")).openConnection();
                h.setConnectTimeout(15000);
                h.setReadTimeout(30000);
                h.setRequestMethod("POST");
                h.setDoOutput(true);
                h.setRequestProperty("Content-Type", "application/json");
                h.setRequestProperty("x-app-code", s.getString("code", ""));
                JSONObject send = new JSONObject().put("message", msg)
                        .put("samples", s.getString("samples", ""));
                try (OutputStream out = h.getOutputStream()) {
                    out.write(send.toString().getBytes("UTF-8"));
                }
                String got = new Scanner(h.getInputStream(), "UTF-8").useDelimiter("\\A").next();
                JSONArray list = new JSONObject(got).getJSONArray("replies");
                main.post(() -> {
                    if (card != mine) return;
                    options.removeAllViews();
                    for (int i = 0; i < Math.min(3, list.length()); i++) {
                        String reply = list.optString(i);
                        Button b = pill(c, reply, v -> {
                            send(c, action, reply);
                            close(wm);
                        });
                        b.setAlpha(0);
                        b.animate().alpha(1).setStartDelay(i * 90).setDuration(450);
                        options.addView(b);
                    }
                });
            } catch (Exception e) {
                main.post(() -> {
                    if (card != mine) return;
                    options.removeAllViews();
                    options.addView(pill(c, "Didn't work. Try again",
                            v -> suggest(c, msg, action, options, mine, wm)));
                });
            }
        }).start();
    }

    static void send(Context c, Notification.Action action, String reply) {
        try {
            if (action != null) {
                Intent in = new Intent();
                Bundle b = new Bundle();
                for (RemoteInput r : action.getRemoteInputs()) b.putCharSequence(r.getResultKey(), reply);
                RemoteInput.addResultsToIntent(action.getRemoteInputs(), in, b);
                action.actionIntent.send(c, 0, in);
                Toast.makeText(c, "Sent", Toast.LENGTH_SHORT).show();
                return;
            }
        } catch (PendingIntent.CanceledException e) {
            // fall through to copying
        }
        ClipboardManager clip = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        clip.setPrimaryClip(ClipData.newPlainText("reply", reply));
        Toast.makeText(c, "Copied", Toast.LENGTH_SHORT).show();
    }

    static View shine(Context c) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(round(c, 30, "#172A55", "#172A55"));
        f.setClipToOutline(true);
        View light = new View(c);
        light.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0x0078AAFF, 0x4078AAFF, 0x0078AAFF}));
        f.addView(light, -1, -1);
        ValueAnimator a = ValueAnimator.ofFloat(-1, 1);
        a.setDuration(1500);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.addUpdateListener(v -> light.setTranslationX((float) v.getAnimatedValue() * f.getWidth()));
        f.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            public void onViewAttachedToWindow(View v) { a.start(); }
            public void onViewDetachedFromWindow(View v) { a.cancel(); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(c, 48));
        lp.topMargin = dp(c, 10);
        f.setLayoutParams(lp);
        return f;
    }

    static void close(WindowManager wm) {
        if (card == null) return;
        wm.removeView(card);
        card = null;
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("reply", Context.MODE_PRIVATE);
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(c, 18), dp(c, 18), dp(c, 18), dp(c, 18));
        return l;
    }

    static GradientDrawable round(Context c, int radius, String top, String bottom) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor(top), Color.parseColor(bottom)});
        g.setCornerRadius(dp(c, radius));
        return g;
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
        b.setBackground(round(c, 30, "#172A55", "#172A55"));
        b.setElevation(dp(c, 4));
        b.setMinHeight(dp(c, 48));
        b.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(c, 10);
        b.setLayoutParams(lp);
        return b;
    }

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }
}
