
package com.example.arduinovoice;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.RecognitionListener;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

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

    private TextView status;
    private TextView heard;
    private Button mic;
    private Button lang;

    private boolean persian = true;
    private SpeechRecognizer recognizer;
    private boolean connecting = false;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        adapter = BluetoothAdapter.getDefaultAdapter();

        ui();
        askPermissions();
    }

    private Button btn(String text) {
        Button b = new Button(this);

        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(15);
        b.setPadding(10, 12, 10, 12);
        b.setMinHeight(58);

        b.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(25, 48, 72)
            )
        );

        return b;
    }

    private LinearLayout.LayoutParams params() {
        return new LinearLayout.LayoutParams(
            -1,
            -2
        );
    }

    private void ui() {

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(8, 17, 31));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(20, 25, 20, 30);

        scroll.addView(root);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("ARDUINO VOICE");
        title.setTextColor(Color.WHITE);
        title.setTextSize(27);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 15, 0, 15);
        root.addView(title, params());

        TextView sub = new TextView(this);
        sub.setText("کنترل آردوینو با فرمان صوتی");
        sub.setTextColor(0xff96b4cd);
        sub.setTextSize(17);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 8, 0, 20);
        root.addView(sub, params());

        status = new TextView(this);
        status.setText("● بلوتوث متصل نیست");
        status.setTextColor(0xffffbe5a);
        status.setTextSize(15);
        status.setGravity(Gravity.CENTER);
        status.setPadding(8, 15, 8, 15);
        root.addView(status, params());

        Button pair = btn(
            "انتخاب HC-05 از دستگاه‌های جفت‌شده"
        );

        root.addView(pair, params());
        pair.setOnClickListener(v -> choose());

        lang = btn("زبان فرمان: فارسی");

        LinearLayout.LayoutParams langParams = params();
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
        mic.setMinHeight(125);

        mic.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                0xff14699b
            )
        );

        LinearLayout.LayoutParams micParams =
            new LinearLayout.LayoutParams(240, -2);

        micParams.gravity = Gravity.CENTER;
        micParams.topMargin = 24;
        micParams.bottomMargin = 20;

        root.addView(mic, micParams);
        mic.setOnClickListener(v -> listen());

        heard = new TextView(this);
        heard.setText(
            "فرمان شنیده‌شده اینجا نمایش داده می‌شود"
        );
        heard.setTextColor(Color.WHITE);
        heard.setTextSize(17);
        heard.setGravity(Gravity.CENTER);
        heard.setPadding(8, 18, 8, 18);
        root.addView(heard, params());

        TextView label = new TextView(this);
        label.setText("کنترل دستی LED");
        label.setTextColor(Color.WHITE);
        label.setTextSize(20);
        label.setGravity(Gravity.CENTER);
        label.setPadding(0, 25, 0, 15);
        root.addView(label, params());

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        Button on = btn("روشن کردن LED 1");
        Button off = btn("خاموش کردن LED 1");

        on.setTextSize(13);
        off.setTextSize(13);

        LinearLayout.LayoutParams half =
            new LinearLayout.LayoutParams(0, -2, 1);

        half.setMargins(3, 3, 3, 3);

        row.addView(on, half);
        row.addView(off, new LinearLayout.LayoutParams(0, -2, 1));

        root.addView(row, params());

        on.setOnClickListener(v -> send("LED_1_ON"));
        off.setOnClickListener(v -> send("LED_1_OFF"));

        TextView hint = new TextView(this);
        hint.setText(
            "فرمان‌های ارسالی:\nLED_1_ON و LED_1_OFF"
        );
        hint.setTextColor(0xff829bb4);
        hint.setTextSize(14);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(5, 20, 5, 15);
        root.addView(hint, params());
    }

    private void askPermissions() {

        ArrayList<String> permissions = new ArrayList<>();

        if (checkSelfPermission(
            Manifest.permission.RECORD_AUDIO
        ) != PackageManager.PERMISSION_GRANTED) {

            permissions.add(
                Manifest.permission.RECORD_AUDIO
            );
        }

        if (Build.VERSION.SDK_INT >= 31) {

            if (checkSelfPermission(
                "android.permission.BLUETOOTH_CONNECT"
            ) != PackageManager.PERMISSION_GRANTED) {

                permissions.add(
                    "android.permission.BLUETOOTH_CONNECT"
                );
            }
        }

        if (!permissions.isEmpty()) {
            requestPermissions(
                permissions.toArray(new String[0]),
                100
            );
        }
    }

    private boolean bluetoothPermission() {

        if (Build.VERSION.SDK_INT >= 31) {
            return checkSelfPermission(
                "android.permission.BLUETOOTH_CONNECT"
            ) == PackageManager.PERMISSION_GRANTED;
        }

        return true;
    }

    private void choose() {

        if (adapter == null) {
            status.setText("بلوتوث در گوشی وجود ندارد");
            return;
        }

        if (!bluetoothPermission()) {
            askPermissions();
            status.setText("مجوز بلوتوث را تأیید کن");
            return;
        }

        try {

            if (!adapter.isEnabled()) {
                startActivityForResult(
                    new Intent(
                        BluetoothAdapter.ACTION_REQUEST_ENABLE
                    ),
                    2
                );
                return;
            }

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
                    name = "Bluetooth device";
                }

                names.add(
                    name + " (" + d.getAddress() + ")"
                );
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
                .setNegativeButton("لغو", null)
                .show();

        } catch (Exception e) {
            status.setText(
                "خطا در بلوتوث: " + e.getMessage()
            );
        }
    }

    private void connect(BluetoothDevice device) {

        if (connecting) {
            status.setText("اتصال قبلی هنوز در حال انجام است");
            return;
        }

        connecting = true;
        status.setText("در حال اتصال به HC-05...");

        new Thread(() -> {

            BluetoothSocket s = null;
            Exception lastError = null;

            // روش اول: اتصال امن
            try {

                s = device.createRfcommSocketToServiceRecord(SPP);

                adapter.cancelDiscovery();
                s.connect();

            } catch (Exception e) {

                lastError = e;

                if (s != null) {
                    try {
                        s.close();
                    } catch (Exception ignored) {}
                }

                s = null;
            }

            // روش دوم: اتصال غیرامن
            if (s == null || !s.isConnected()) {

                try {

                    s = device.createInsecureRfcommSocketToServiceRecord(
                        SPP
                    );

                    adapter.cancelDiscovery();
                    s.connect();

                } catch (Exception e) {

                    lastError = e;

                    if (s != null) {
                        try {
                            s.close();
                        } catch (Exception ignored) {}
                    }

                    s = null;
                }
            }

            // روش سوم: کانال RFCOMM شماره 1
            if (s == null || !s.isConnected()) {

                try {

                    java.lang.reflect.Method method =
                        device.getClass().getMethod(
                            "createRfcommSocket",
                            int.class
                        );

                    s = (BluetoothSocket) method.invoke(
                        device,
                        1
                    );

                    adapter.cancelDiscovery();
                    s.connect();

                } catch (Exception e) {

                    lastError = e;

                    if (s != null) {
                        try {
                            s.close();
                        } catch (Exception ignored) {}
                    }

                    s = null;
                }
            }

            if (s != null && s.isConnected()) {

                try {

                    OutputStream stream = s.getOutputStream();
                    BluetoothSocket finalSocket = s;

                    runOnUiThread(() -> {

                        try {
                            if (socket != null) {
                                socket.close();
                            }
                        } catch (Exception ignored) {}

                        socket = finalSocket;
                        out = stream;
                        connecting = false;

                        status.setText(
                            "● متصل شد: " + device.getName()
                        );

                        status.setTextColor(0xff50dc96);
                    });

                } catch (Exception e) {

                    try {
                        s.close();
                    } catch (Exception ignored) {}

                    lastError = e;
                    showBluetoothError(lastError);
                }

            } else {

                showBluetoothError(lastError);
            }

        }).start();
    }

    private void showBluetoothError(Exception e) {

        String message;

        if (e == null) {
            message = "خطای نامشخص";
        } else {
            message =
                e.getClass().getSimpleName()
                + ": " + e.getMessage();
        }

        runOnUiThread(() -> {

            connecting = false;

            status.setText(
                "اتصال ناموفق:\n" + message
            );

            status.setTextColor(0xffff5555);
        });
    }

    private void send(String command) {

        try {

            if (out == null || socket == null || !socket.isConnected()) {

                status.setText("ابتدا به HC-05 متصل شو");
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

            status.setTextColor(0xffff5555);

            out = null;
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

            askPermissions();
            return;
        }

        if (recognizer != null) {
            recognizer.destroy();
        }

        recognizer =
            SpeechRecognizer.createSpeechRecognizer(this);

        recognizer.setRecognitionListener(
            new RecognitionListener() {

                @Override
                public void onReadyForSpeech(Bundle p) {
                    mic.setText("در حال گوش دادن...");
                }

                @Override
                public void onBeginningOfSpeech() {}

                @Override
                public void onRmsChanged(float r) {}

                @Override
                public void onBufferReceived(byte[] b) {}

                @Override
                public void onEndOfSpeech() {
                    mic.setText("🎙\nبرای صحبت لمس کن");
                }

                @Override
                public void onError(int error) {

                    mic.setText("🎙\nبرای صحبت لمس کن");

                    heard.setText(
                        "گفتار تشخیص داده نشد؛ دوباره تلاش کن"
                    );
                }

                @Override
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

                @Override
                public void onPartialResults(Bundle b) {}

                @Override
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
