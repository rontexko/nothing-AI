package com.nothingai.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {
    private LinearLayout messages;
    private EditText prompt;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(24, 48, 24, 20);
        page.setBackgroundColor(Color.BLACK);

        TextView title = new TextView(this);
        title.setText("NOTHING AI");
        title.setTextColor(Color.WHITE);
        title.setTextSize(25);
        title.setLetterSpacing(0.16f);
        title.setGravity(Gravity.CENTER);
        page.addView(title, new LinearLayout.LayoutParams(-1, 64));

        TextView status = new TextView(this);
        status.setText("OFFLINE AI  •  MODEL NOT CONNECTED");
        status.setTextColor(Color.RED);
        status.setTextSize(11);
        status.setGravity(Gravity.CENTER);
        page.addView(status, new LinearLayout.LayoutParams(-1, 32));

        ScrollView scroll = new ScrollView(this);
        messages = new LinearLayout(this);
        messages.setOrientation(LinearLayout.VERTICAL);
        messages.setPadding(0, 24, 0, 24);
        TextView welcome = new TextView(this);
        welcome.setText("Ahoj. Som NOTHING AI.\n\nZatiaľ ide o základné rozhranie. Lokálny AI model pripojíme v ďalšej fáze.");
        welcome.setTextColor(Color.WHITE);
        welcome.setTextSize(16);
        welcome.setPadding(16, 16, 16, 16);
        messages.addView(welcome);
        scroll.addView(messages);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout composer = new LinearLayout(this);
        composer.setOrientation(LinearLayout.HORIZONTAL);
        prompt = new EditText(this);
        prompt.setSingleLine(true);
        prompt.setHint("Napíš správu…");
        prompt.setHintTextColor(0xFF888888);
        prompt.setTextColor(Color.WHITE);
        prompt.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF777777));
        composer.addView(prompt, new LinearLayout.LayoutParams(0, 56, 1));

        Button send = new Button(this);
        send.setText("ODOSLAŤ");
        send.setTextColor(Color.WHITE);
        send.setOnClickListener(v -> {
            String text = prompt.getText().toString().trim();
            if (!text.isEmpty()) {
                TextView bubble = new TextView(this);
                bubble.setText("TY\n" + text);
                bubble.setTextColor(Color.WHITE);
                bubble.setTextSize(15);
                bubble.setPadding(14, 14, 14, 14);
                messages.addView(bubble);
                prompt.setText("");
                TextView note = new TextView(this);
                note.setText("AI model ešte nie je pripojený. Táto verzia slúži ako základ rozhrania.");
                note.setTextColor(0xFFFF5555);
                note.setTextSize(13);
                note.setPadding(14, 8, 14, 16);
                messages.addView(note);
            }
        });
        composer.addView(send);
        page.addView(composer);
        setContentView(page);
    }
}
