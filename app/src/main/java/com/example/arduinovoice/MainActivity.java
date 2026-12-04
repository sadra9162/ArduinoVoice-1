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
import java.util.*;
public class MainActivity extends Activity {
 private final UUID SPP=UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
 private BluetoothAdapter adapter; private BluetoothSocket socket; private OutputStream out;
 private TextView status,heard; private Button mic,lang; private boolean persian=true; private SpeechRecognizer recognizer;
 public void onCreate(Bundle b){super.onCreate(b);adapter=BluetoothAdapter.getDefaultAdapter();ui(); askAudio();}
 private LinearLayout.LayoutParams lp(int h){return new LinearLayout.LayoutParams(-1,h);}
 private Button btn(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(-1);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(25,48,72)));return b;}
 private void ui(){
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setGravity(Gravity.CENTER_HORIZONTAL);root.setPadding(22,24,22,18);root.setBackgroundColor(Color.rgb(8,17,31));setContentView(root);
  TextView title=new TextView(this);title.setText("ARDUINO VOICE");title.setTextColor(-1);title.setTextSize(25);title.setTypeface(null,Typeface.BOLD);title.setGravity(17);root.addView(title,lp(58));
  TextView sub=new TextView(this);sub.setText("کنترل آردوینو با فرمان صوتی");sub.setTextColor(0xff96b4cd);sub.setTextSize(16);sub.setGravity(17);root.addView(sub,lp(40));
  status=new TextView(this);status.setText("● بلوتوث متصل نیست");status.setTextColor(0xffffbe5a);status.setGravity(17);root.addView(status,lp(45));
  Button pair=btn("انتخاب HC-05 از دستگاه‌های جفت‌شده");root.addView(pair,lp(54));pair.setOnClickListener(v->choose());
  lang=btn("زبان فرمان: فارسی");root.addView(lang,lp(52));lang.setOnClickListener(v->{persian=!persian;lang.setText(persian?"زبان فرمان: فارسی":"Command language: English");});
  mic=btn("🎙\nبرای صحبت لمس کن");mic.setTextSize(21);mic.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff14699b));LinearLayout.LayoutParams m=new LinearLayout.LayoutParams(245,190);m.gravity=1;m.setMargins(0,20,0,15);root.addView(mic,m);mic.setOnClickListener(v->listen());
  heard=new TextView(this);heard.setText("فرمان شنیده‌شده اینجا نمایش داده می‌شود");heard.setTextColor(-1);heard.setTextSize(15);heard.setGravity(17);root.addView(heard,lp(62));
  TextView label=new TextView(this);label.setText("کنترل دستی LED");label.setTextColor(-1);label.setTextSize(18);label.setGravity(17);root.addView(label,lp(40));
  LinearLayout row=new LinearLayout(this);Button on=btn("روشن کردن LED 1"),off=btn("خاموش کردن LED 1");row.addView(on,new LinearLayout.LayoutParams(0,58,1));row.addView(off,new LinearLayout.LayoutParams(0,58,1));root.addView(row,lp(62));on.setOnClickListener(v->send("LED_1_ON"));off.setOnClickListener(v->send("LED_1_OFF"));
  TextView hint=new TextView(this);hint.setText("فرمان‌های ارسالی: LED_1_ON و LED_1_OFF");hint.setTextColor(0xff829bb4);hint.setGravity(17);hint.setTextSize(12);root.addView(hint,lp(42));
 }
 private void askAudio(){if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},1);}
 private void choose(){
  if(adapter==null){status.setText("بلوتوث در دسترس نیست");return;}
  if(!adapter.isEnabled()){startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),2);return;}
  try{Set<BluetoothDevice> ds=adapter.getBondedDevices();ArrayList<BluetoothDevice> list=new ArrayList<>();ArrayList<String> names=new ArrayList<>();
   for(BluetoothDevice d:ds){list.add(d);names.add(d.getName()+" ("+d.getAddress()+")");}
   if(list.isEmpty()){status.setText("ابتدا HC-05 را در تنظیمات گوشی Pair کن");return;}
   new AlertDialog.Builder(this).setTitle("انتخاب دستگاه").setItems(names.toArray(new String[0]),(d,n)->connect(list.get(n))).show();
  }catch(Exception e){status.setText("مجوز یا وضعیت بلوتوث را بررسی کن");}
 }
 private void connect(BluetoothDevice d){status.setText("در حال اتصال...");new Thread(()->{try{
  BluetoothSocket s=d.createRfcommSocketToServiceRecord(SPP);adapter.cancelDiscovery();s.connect();OutputStream o=s.getOutputStream();
  runOnUiThread(()->{socket=s;out=o;status.setText("● متصل شد: "+d.getName());status.setTextColor(0xff50dc96);});
 }catch(Exception e){runOnUiThread(()->status.setText("اتصال ناموفق؛ HC-05 را بررسی کن"));}}).start();}
 private void send(String c){try{if(out==null){status.setText("اول به HC-05 متصل شو");return;}out.write((c+"\n").getBytes("US-ASCII"));out.flush();heard.setText("ارسال شد: "+c);}catch(Exception e){status.setText("ارسال ناموفق");}}
 private void listen(){
  if(!SpeechRecognizer.isRecognitionAvailable(this)){heard.setText("سرویس تشخیص گفتار در گوشی فعال نیست");return;}
  if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){askAudio();return;}
  if(recognizer!=null)recognizer.destroy();recognizer=SpeechRecognizer.createSpeechRecognizer(this);
  recognizer.setRecognitionListener(new RecognitionListener(){
   public void onReadyForSpeech(Bundle p){mic.setText("در حال گوش دادن...");} public void onBeginningOfSpeech(){} public void onRmsChanged(float r){} public void onBufferReceived(byte[] b){} public void onEndOfSpeech(){mic.setText("🎙\nبرای صحبت لمس کن");}
   public void onError(int e){mic.setText("🎙\nبرای صحبت لمس کن");heard.setText("گفتار تشخیص داده نشد؛ دوباره تلاش کن");}
   public void onResults(Bundle b){mic.setText("🎙\nبرای صحبت لمس کن");ArrayList<String> a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(a==null||a.isEmpty())return;String p=a.get(0).toLowerCase(Locale.ROOT);heard.setText("شنیدم: "+a.get(0));
    if(p.contains("روشن")||p.contains("turn on")||p.contains("switch on"))send("LED_1_ON");else if(p.contains("خاموش")||p.contains("turn off")||p.contains("switch off"))send("LED_1_OFF");else heard.setText("فرمان روشن یا خاموش را متوجه نشدم: "+a.get(0));}
   public void onPartialResults(Bundle b){} public void onEvent(int t,Bundle p){}
  });
  Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,persian?"fa-IR":"en-US");i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,3);recognizer.startListening(i);
 }
 protected void onDestroy(){super.onDestroy();try{if(recognizer!=null)recognizer.destroy();if(socket!=null)socket.close();}catch(Exception ignored){}}
}