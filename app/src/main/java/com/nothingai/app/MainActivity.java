package com.nothingai.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private LinearLayout messages;
    private TextView status;
    private EditText prompt;
    private Button selectButton;
    private Button sendButton;
    private ExecutorService executor;
    private SharedPreferences prefs;
    private String modelPath;
    private boolean ready = false;

    private native String nativeLoadModel(String path);
    private native String nativeGenerate(String input);
    private native void nativeUnloadModel();

    static {
        System.loadLibrary("nothing_ai");
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        executor = Executors.newSingleThreadExecutor();
        prefs = getSharedPreferences("nothing_ai", MODE_PRIVATE);

        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(20, 32, 20, 16);
        page.setBackgroundColor(Color.BLACK);

        TextView title = new TextView(this);
        title.setText("NOTHING AI");
        title.setTextColor(Color.WHITE);
        title.setTextSize(25);
        title.setLetterSpacing(0.16f);
        title.setGravity(Gravity.CENTER);
        page.addView(title, new LinearLayout.LayoutParams(-1, 58));

        status = new TextView(this);
        status.setText("OFFLINE AI  •  MODEL NOT LOADED");
        status.setTextColor(Color.RED);
        status.setTextSize(11);
        status.setGravity(Gravity.CENTER);
        page.addView(status, new LinearLayout.LayoutParams(-1, 34));

        selectButton = new Button(this);
        selectButton.setText("VYBRAŤ MODEL (.GGUF)");
        selectButton.setOnClickListener(v -> chooseModel());
        page.addView(selectButton);

        ScrollView scroll = new ScrollView(this);
        messages = new LinearLayout(this);
        messages.setOrientation(LinearLayout.VERTICAL);
        messages.setPadding(0, 20, 0, 20);

        TextView welcome = new TextView(this);
        welcome.setText("Ahoj. Som NOTHING AI.\\n\\nVyber GGUF model a môžeš začať konverzáciu offline.");
        welcome.setTextColor(Color.WHITE);
        welcome.setTextSize(16);
        welcome.setPadding(14, 14, 14, 14);
        messages.addView(welcome);
        scroll.addView(messages);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout composer = new LinearLayout(this);
        composer.setOrientation(LinearLayout.HORIZONTAL);

        prompt = new EditText(this);
        prompt.setSingleLine(true);
        prompt.setHint("Napíš správu...");
        prompt.setHintTextColor(0xFF888888);
        prompt.setTextColor(Color.WHITE);
        prompt.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(0xFF777777));
        composer.addView(prompt, new LinearLayout.LayoutParams(0, 56, 1));

        sendButton = new Button(this);
        sendButton.setText("ODOSLAŤ");
        sendButton.setOnClickListener(v -> sendMessage());
        composer.addView(sendButton);

        page.addView(composer);
        setContentView(page);

        modelPath = prefs.getString("model_path", null);
        if (modelPath != null && new File(modelPath).exists()) {
            loadModel(modelPath);
        }
    }

    private void chooseModel() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, 100);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != 100 || resultCode != RESULT_OK || data == null) {
            return;
        }

        Uri uri = data.getData();
        if (uri == null) return;

        status.setText("KOPÍRUJEM MODEL...");
        selectButton.setEnabled(false);

        executor.execute(() -> {
            try {
                File directory = new File(getFilesDir(), "models");
                if (!directory.exists()) directory.mkdirs();

                File destination = new File(directory, "selected-model.gguf");

                try (InputStream in = getContentResolver().openInputStream(uri);
                     OutputStream out = new FileOutputStream(destination)) {

                    if (in == null) throw new IOException("Súbor sa nedá otvoriť.");

                    byte[] buffer = new byte[1024 * 1024];
                    int count;
                    while ((count = in.read(buffer)) != -1) {
                        out.write(buffer, 0, count);
                    }
                }

                prefs.edit().putString("model_path",
                    destination.getAbsolutePath()).apply();

                runOnUiThread(() -> loadModel(destination.getAbsolutePath()));

            } catch (Exception e) {
                runOnUiThread(() -> {
                    status.setText("CHYBA PRI KOPÍROVANÍ MODELU");
                    selectButton.setEnabled(true);
                    addMessage("Systém", e.getMessage());
                });
            }
        });
    }

    private void loadModel(String path) {
        status.setText("NAČÍTAVAM MODEL...");
        selectButton.setEnabled(false);
        sendButton.setEnabled(false);

        executor.execute(() -> {
            String result = nativeLoadModel(path);

            runOnUiThread(() -> {
                ready = result != null && result.equals("LLAMA ENGINE READY");
                status.setText(ready
                    ? "OFFLINE AI  •  MODEL READY"
                    : "MODEL SA NEPODARILO NAČÍTAŤ");
                status.setTextColor(ready ? 0xFF55DD77 : Color.RED);
                selectButton.setEnabled(true);
                sendButton.setEnabled(ready);
                addMessage("NOTHING AI", result);
            });
        });
    }

    private void sendMessage() {
        String text = prompt.getText().toString().trim();
        if (text.isEmpty() || !ready) return;

        prompt.setText("");
        addMessage("TY", text);
        status.setText("AI PREMÝŠĽA...");
        sendButton.setEnabled(false);

        executor.execute(() -> {
            String answer = nativeGenerate(text);

            runOnUiThread(() -> {
                addMessage("NOTHING AI", answer);
                status.setText("OFFLINE AI  •  MODEL READY");
                sendButton.setEnabled(true);
            });
        });
    }

    private void addMessage(String sender, String text) {
        TextView bubble = new TextView(this);
        bubble.setText(sender + "\\n" + text);
        bubble.setTextColor(Color.WHITE);
        bubble.setTextSize(15);
        bubble.setPadding(14, 14, 14, 14);
        messages.addView(bubble);
    }

    @Override
    protected void onDestroy() {
        if (executor != null) executor.shutdown();
        super.onDestroy();
    }
}
