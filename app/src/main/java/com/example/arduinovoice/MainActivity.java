
package com.example.arduinovoice;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.*;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.speech.*;
import android.view.Gravity;
import android.widget.*;

import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public class MainActivity extends Activity {

    private final UUID SPP = UUID.fromString(
        "00001101-0000-1000-8000-00805F9B34FB"
    );

    private BluetoothAdapter adapter;
    private BluetoothSocket socket;
    private OutputStream out;

    private TextView status, heard;
    private Button mic, lang;

    private boolean persian = true;
    private SpeechRecognizer recognizer;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        adapter = BluetoothAdapter.getDefaultAdapter();

        ui();
        askAudio();
    }

    private Button btn(String text) {
        Button b = new Button(this);

        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(15);

        b.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(25, 48, 72)
            )
        );

        return b;
    }

    private void ui() {

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(8, 17, 31));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(20, 28, 20, 28);

        scroll.addView(root);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("ARDUINO VOICE");
        title.setTextColor(Color.WHITE);
        title.setTextSize(27);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 12, 0, 12);

        root.addView(title,
            new LinearLayout.LayoutParams(-1, -2));

        TextView sub = new TextView(this);
        sub.setText("کنترل آردوینو با فرمان صوتی");
        sub.setTextColor(0xff96b4cd);
        sub.setTextSize(17);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 8, 0, 18);

        root.addView(sub,
            new LinearLayout.LayoutParams(-1, -2));

        status = new TextView(this);
        status.setText("● بلوتوث متصل نیست");
        status.setTextColor(0xffffbe5a);
        status.setTextSize(16);
        status.setGravity(Gravity.CENTER);
        status.setPadding(8, 14, 8, 14);

        root.addView(status,
            new LinearLayout.LayoutParams(-1, -2));

        Button pair = btn("انتخاب HC-05 از دستگاه‌های جفت‌شده");

        root.addView(pair,
            new LinearLayout.LayoutParams(-1, 58));

        pair.setOnClickListener(v -> choose());

        lang = btn("زبان فرمان: فارسی");

        LinearLayout.LayoutParams langParams =
            new LinearLayout.LayoutParams(-1, 56);

        langParams.topMargin = 12;

        root.addView(lang, langParams);

        lang.setOnClickListener(v -> {
            persian = !persian;

            lang.setText(
                persian
                ? "زبان فرمان: فارسی"
                : "Command language: English"
            );
        });

        mic = btn("🎙\nبرای صحبت لمس کن");
        mic.setTextSize(20);
        mic.setMinHeight(120);

        mic.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                0xff14699b
            )
        );

        LinearLayout.LayoutParams micParams =
            new LinearLayout.LayoutParams(240, 135);

        micParams.gravity = Gravity.CENTER;
        micParams.topMargin = 24;
        micParams.bottomMargin = 18;

        root.addView(mic, micParams);

        mic.setOnClickListener(v -> listen());

        heard = new TextView(this);
        heard.setText(
            "فرمان شنیده‌شده اینجا نمایش داده می‌شود"
        );

        heard.setTextColor(Color.WHITE);
        heard.setTextSize(17);
        heard.setGravity(Gravity.CENTER);
        heard.setPadding(8, 14, 8, 14);

        root.addView(heard,
            new LinearLayout.LayoutParams(-1, -2));

        TextView label = new TextView(this);
        label.setText("کنترل دستی LED");
        label.setTextColor(Color.WHITE);
        label.setTextSize(19);
        label.setGravity(Gravity.CENTER);
        label.setPadding(0, 22, 0, 14);

        root.addView(label,
            new LinearLayout.LayoutParams(-1, -2));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        Button on = btn("روشن کردن LED 1");
        Button off = btn("خاموش کردن LED 1");

        on.setTextSize(14);
        off.setTextSize(14);

        row.addView(on,
            new LinearLayout.LayoutParams(0, 64, 1));

        row.addView(off,
            new LinearLayout.LayoutParams(0, 64, 1));

        root.addView(row,
            new LinearLayout.LayoutParams(-1, -2));

        on.setOnClickListener(v -> send("LED_1_ON"));
        off.setOnClickListener(v -> send("LED_1_OFF"));

        TextView hint = new TextView(this);

        hint.setText(
            "فرمان‌های ارسالی: LED_1_ON و LED_1_OFF"
        );

        hint.setTextColor(0xff829bb4);
        hint.setTextSize(13);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(5, 18, 5, 12);

        root.addView(hint,
            new LinearLayout.LayoutParams(-1, -2));
    }

    private void askAudio() {
        if (checkSelfPermission(
            Manifest.permission.RECORD_AUDIO
        ) != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                new String[]{
                    Manifest.permission.RECORD_AUDIO
                },
                1
            );
        }
    }

    private void choose() {

        if (adapter == null) {
            status.setText("بلوتوث در گوشی در دسترس نیست");
            return;
        }

        if (!adapter.isEnabled()) {
            startActivityForResult(
                new Intent(
                    BluetoothAdapter.ACTION_REQUEST_ENABLE
                ),
                2
            );
            return;
        }

        try {

            Set<BluetoothDevice> devices =
                adapter.getBondedDevices();

            ArrayList<BluetoothDevice> list =
                new ArrayList<>();

            ArrayList<String> names =
                new ArrayList<>();

            for (BluetoothDevice d : devices) {

                list.add(d);

                String name = d.getName();

                if (name == null) {
                    name = "دستگاه بلوتوث";
                }

                names.add(name + " (" + d.getAddress() + ")");
            }

            if (list.isEmpty()) {
                status.setText(
                    "ابتدا HC-05 را در تنظیمات گوشی Pair کن"
                );
                return;
            }

            new AlertDialog.Builder(this)
                .setTitle("انتخاب دستگاه بلوتوث")
                .setItems(
                    names.toArray(new String[0]),
                    (dialog, position) ->
                        connect(list.get(position))
                )
                .show();

        } catch (Exception e) {

            status.setText(
                "خطا در خواندن دستگاه‌های جفت‌شده: "
                + e.getMessage()
            );
        }
    }

    private void connect(BluetoothDevice device) {

        status.setText("در حال اتصال به HC-05...");

        new Thread(() -> {

            BluetoothSocket s = null;

            try {

                if (adapter != null) {
                    adapter.cancelDiscovery();
                }

                // روش اول: اتصال امن SPP
                try {

                    s = device.createRfcommSocketToServiceRecord(
                        SPP
                    );

                    s.connect();

                } catch (Exception secureError) {

                    if (s != null) {
                        try {
                            s.close();
                        } catch (Exception ignored) {}
                    }

                    // روش دوم: اتصال غیرامن SPP
                    s = device.createInsecureRfcommSocketToServiceRecord(
                        SPP
                    );

                    s.connect();
                }

                OutputStream stream = s.getOutputStream();

                BluetoothSocket connectedSocket = s;

                runOnUiThread(() -> {

                    try {
                        if (socket != null) {
                            socket.close();
                        }
                    } catch (Exception ignored) {}

                    socket = connectedSocket;
                    out = stream;

                    status.setText(
                        "● متصل شد: " + device.getName()
                    );

                    status.setTextColor(0xff50dc96);
                });

            } catch (Exception e) {

                if (s != null) {
                    try {
                        s.close();
                    } catch (Exception ignored) {}
                }

                String error =
                    e.getClass().getSimpleName()
                    + ": " + e.getMessage();

                runOnUiThread(() -> {

                    status.setText(
                        "اتصال ناموفق: " + error
                    );

                    status.setTextColor(0xffff5555);
                });
            }

        }).start();
    }

    private void send(String command) {

        try {

            if (out == null) {
                status.setText(
                    "ابتدا به HC-05 متصل شو"
                );
                return;
            }

            out.write(
                (command + "\n").getBytes("US-ASCII")
            );

            out.flush();

            heard.setText("ارسال شد: " + command);

        } catch (Exception e) {

            status.setText(
                "ارسال ناموفق: " + e.getMessage()
            );
        }
    }

    private void listen() {

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            heard.setText(
                "سرویس تشخیص گفتار در گوشی فعال نیست"
            );
            return;
        }

        if (checkSelfPermission(
            Manifest.permission.RECORD_AUDIO
        ) != PackageManager.PERMISSION_GRANTED) {

            askAudio();
            return;
        }

        if (recognizer != null) {
            recognizer.destroy();
        }

        recognizer =
            SpeechRecognizer.createSpeechRecognizer(this);

        recognizer.setRecognitionListener(
            new RecognitionListener() {

                public void onReadyForSpeech(Bundle p) {
                    mic.setText("در حال گوش دادن...");
                }

                public void onBeginningOfSpeech() {}

                public void onRmsChanged(float r) {}

                public void onBufferReceived(byte[] b) {}

                public void onEndOfSpeech() {
                    mic.setText("🎙\nبرای صحبت لمس کن");
                }

                public void onError(int error) {

                    mic.setText("🎙\nبرای صحبت لمس کن");

                    heard.setText(
                        "گفتار تشخیص داده نشد؛ دوباره تلاش کن"
                    );
                }

                public void onResults(Bundle b) {

                    mic.setText("🎙\nبرای صحبت لمس کن");

                    ArrayList<String> results =
                        b.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION
                        );

                    if (results == null || results.isEmpty()) {
                        return;
                    }

                    String spoken = results.get(0);

                    String command =
                        spoken.toLowerCase(Locale.ROOT);

                    heard.setText("شنیدم: " + spoken);

                    if (
                        command.contains("روشن")
                        || command.contains("turn on")
                        || command.contains("switch on")
                    ) {

                        send("LED_1_ON");

                    } else if (
                        command.contains("خاموش")
                        || command.contains("turn off")
                        || command.contains("switch off")
                    ) {

                        send("LED_1_OFF");

                    } else {

                        heard.setText(
                            "فرمان روشن یا خاموش را متوجه نشدم: "
                            + spoken
                        );
                    }
                }

                public void onPartialResults(Bundle b) {}

                public void onEvent(int type, Bundle params) {}
            }
        );

        Intent intent = new Intent(
            RecognizerIntent.ACTION_RECOGNIZE_SPEECH
        );

        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        );

        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE,
            persian ? "fa-IR" : "en-US"
        );

        intent.putExtra(
            RecognizerIntent.EXTRA_MAX_RESULTS,
            3
        );

        recognizer.startListening(intent);
    }

    @Override
    protected void onDestroy() {

        super.onDestroy();

        try {

            if (recognizer != null) {
                recognizer.destroy();
            }

            if (socket != null) {
                socket.close();
            }

        } catch (Exception ignored) {}
    }
}
