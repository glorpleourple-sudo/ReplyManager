package com.example.replymanager;

import android.app.Activity;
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
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static View card;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        page.setPadding(dp(24), dp(24), dp(24), dp(24));
        page.setBackgroundColor(Color.parseColor("#030A1C"));
        page.addView(text("Reply Manager", 30, "#FFFFFF"));
        page.addView(text("Tap the button, then go to your home screen.", 15, "#93A9D6"));
        page.addView(pill("Test pop-up", v -> test()));
        setContentView(page);
    }

    private void test() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        Toast.makeText(this, "Pop-up in 4 seconds", Toast.LENGTH_SHORT).show();
        new Handler(Looper.getMainLooper()).postDelayed(this::showCard, 4000);
    }

    private void showCard() {
        if (card != null) return;
        Context app = getApplicationContext();
        WindowManager wm = (WindowManager) app.getSystemService(WINDOW_SERVICE);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(18), dp(18), dp(18));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#162C5E"), Color.parseColor("#0B1735")});
        bg.setCornerRadius(dp(32));
        bg.setStroke(dp(1), Color.parseColor("#2D4F99"));
        box.setBackground(bg);
        box.setElevation(dp(16));

        box.addView(text("New message from Sam", 14, "#2E9BFF"));
        box.addView(text("you on tonight?", 18, "#FFFFFF"));
        String[] replies = {"yeah gimme 10", "nah not tonight", "what are we playing?", "Skip"};
        for (String reply : replies) {
            box.addView(pill(reply, v -> {
                if (!reply.equals("Skip")) {
                    Toast.makeText(app, "Test only: " + reply, Toast.LENGTH_SHORT).show();
                }
                wm.removeView(card);
                card = null;
            }));
        }

        // A see-through frame gives the card room for its shadow
        LinearLayout frame = new LinearLayout(this);
        frame.setPadding(dp(12), dp(20), dp(12), dp(20));
        frame.setClipToPadding(false);
        frame.addView(box, new LinearLayout.LayoutParams(-1, -2));

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-1, -2,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.BOTTOM;
        card = frame;
        wm.addView(frame, p);
        box.setTranslationY(dp(400));
        box.animate().translationY(0).setDuration(350);
    }

    private TextView text(String s, int size, String color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.parseColor(color));
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    private Button pill(String s, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextColor(Color.parseColor("#2E9BFF"));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#172A55"));
        bg.setCornerRadius(dp(30));
        b.setBackground(bg);
        b.setElevation(dp(4));
        b.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(48));
        lp.topMargin = dp(10);
        b.setLayoutParams(lp);
        return b;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
