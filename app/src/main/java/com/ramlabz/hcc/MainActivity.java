package com.ramlabz.hcc;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final String[] PAGES = {"Home", "Cameras", "Calendar", "Locations", "Routines", "Devices", "Maps", "Settings"};
    private SharedPreferences prefs;
    private LinearLayout root, content;
    private String page = "Home";
    private int bg, panel, fg, muted, accent, border;
    private boolean dark;
    private SpeechRecognizer recognizer;
    private String lastVoice = "";
    private String voiceStatus = "";
    private String connectionStatus = "";
    private final java.util.concurrent.ExecutorService network = java.util.concurrent.Executors.newSingleThreadExecutor();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("hcc", MODE_PRIVATE);
        if (state != null) page = state.getString("page", "Home");
        render();
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out); out.putString("page", page);
    }
    @Override public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration); render();
    }
    @Override protected void onDestroy() {
        if (recognizer != null) recognizer.destroy();
        network.shutdownNow(); super.onDestroy();
    }
    private int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private void colors() {
        dark = prefs.getBoolean("dark", false);
        bg = Color.parseColor(dark ? "#111722" : "#F2F5F9");
        panel = Color.parseColor(dark ? "#1C2533" : "#FFFFFF");
        fg = Color.parseColor(dark ? "#EDF2FA" : "#172336");
        muted = Color.parseColor(dark ? "#A9B7C9" : "#526378");
        accent = Color.parseColor(dark ? "#76ABFF" : "#1764CB");
        border = Color.parseColor(dark ? "#344254" : "#DCE4EE");
    }
    private GradientDrawable shape(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke); return d;
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private void add(LinearLayout l, View v) { l.addView(v, new LinearLayout.LayoutParams(-1, -2)); }
    private void space(LinearLayout l, int n) { View v = new View(this); l.addView(v, new LinearLayout.LayoutParams(-1, dp(n))); }
    private TextView action(String title, Runnable callback) {
        TextView t = text(title, 14, accent, true); t.setGravity(Gravity.CENTER_VERTICAL); t.setPadding(dp(12), dp(9), dp(12), dp(9));
        t.setMinHeight(dp(44)); t.setBackground(shape(bg, border, 10)); t.setOnClickListener(v -> callback.run()); t.setFocusable(true); return t;
    }
    private void button(LinearLayout l, String title, Runnable callback) { space(l, 8); add(l, action(title, callback)); }
    private void show(String name) { page = name; render(); }
    private LinearLayout card(String title) {
        LinearLayout l = column(); l.setPadding(dp(16), dp(14), dp(16), dp(14)); l.setBackground(shape(panel, border, 16));
        add(l, text(title, 19, fg, true)); space(l, 10); return l;
    }
    private void info(LinearLayout l, String message) { add(l, text(message, 14, muted, false)); }
    private void render() {
        colors();
        if (prefs.getBoolean("keep_awake", true)) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        root = column(); root.setBackgroundColor(bg);
        root.setPadding(dp(12), dp(8), dp(12), dp(8));
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(dp(12)+bars.left, dp(8)+bars.top, dp(12)+bars.right, dp(8)+bars.bottom);
            }
            return insets;
        });
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            getWindow().setStatusBarColor(Color.TRANSPARENT); getWindow().setNavigationBarColor(Color.TRANSPARENT);
            if (getWindow().getInsetsController() != null) {
                int flags = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                getWindow().getInsetsController().setSystemBarsAppearance(dark ? 0 : flags, flags);
            }
        }
        LinearLayout header = row(); header.setPadding(dp(6), dp(4), dp(6), dp(8));
        header.addView(text("HCC  /  " + page, 22, fg, true), new LinearLayout.LayoutParams(0,-2,1));
        TextClock clock = new TextClock(this); clock.setFormat12Hour("h:mm a  ·  EEE, MMM d"); clock.setFormat24Hour("HH:mm  ·  EEE, MMM d"); clock.setTextColor(fg); clock.setTextSize(16); header.addView(clock);
        add(root, header);
        boolean wide = getResources().getConfiguration().screenWidthDp >= 720;
        LinearLayout body = wide ? row() : column();
        root.addView(body, new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout nav = wide ? column() : row();
        nav.setPadding(dp(8), dp(8), dp(8), dp(8)); nav.setBackground(shape(panel, border, 14));
        if (wide) { body.addView(nav, new LinearLayout.LayoutParams(dp(154),-1)); }
        else {
            HorizontalScrollView horizontal = new HorizontalScrollView(this); horizontal.setHorizontalScrollBarEnabled(false);
            horizontal.addView(nav); add(body,horizontal);
        }
        for (String name : PAGES) {
            TextView item = text(name, 15, page.equals(name) ? accent : fg, page.equals(name));
            item.setMinHeight(dp(44)); item.setGravity(Gravity.CENTER_VERTICAL); item.setPadding(dp(10),dp(6),dp(10),dp(6));
            if (page.equals(name)) item.setBackground(shape(bg,0,9));
            item.setOnClickListener(v -> show(name)); item.setFocusable(true);
            nav.addView(item, new LinearLayout.LayoutParams(wide ? -1 : -2, -2));
        }
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true);
        LinearLayout.LayoutParams scrollParams = wide ? new LinearLayout.LayoutParams(0,-1,1) : new LinearLayout.LayoutParams(-1,0,1);
        if (wide) scrollParams.leftMargin=dp(12); else scrollParams.topMargin=dp(10);
        body.addView(scroll,scrollParams);
        content = column(); scroll.addView(content, new ScrollView.LayoutParams(-1,-2));
        switch (page) {
            case "Home": home(wide); break;
            case "Calendar": add(content, calendarCard(false)); break;
            case "Routines": add(content, routineCard()); break;
            case "Cameras": add(content, camerasCard(false)); break;
            case "Locations": add(content, locationsCard(false)); break;
            case "Devices": add(content, deviceCard()); break;
            case "Maps": LinearLayout maps=card("Maps"); info(maps,"No map provider configured. Family location integration is not enabled."); add(content,maps); break;
            case "Settings": settings(); break;
        }
        setContentView(root);
        root.requestApplyInsets();
    }
    private void home(boolean wide) {
        LinearLayout a = assistantCard(), b = camerasCard(true), c = calendarCard(true), d = locationsCard(true);
        if (wide) { pair(a,b); space(content,10); pair(c,d); }
        else { for (LinearLayout section : new LinearLayout[]{a,b,c,d}) { add(content,section); space(content,10); } }
    }
    private void pair(View a, View b) {
        LinearLayout line = row(); line.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams first = new LinearLayout.LayoutParams(0,-1,1); first.rightMargin=dp(5);
        LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(0,-1,1); second.leftMargin=dp(5);
        line.addView(a,first); line.addView(b,second); add(content,line);
    }
    private LinearLayout assistantCard() {
        LinearLayout l = card("Assistant"); add(l,text(prefs.getString("assistant","HCC"),26,accent,true));
        info(l, voiceStatus.isEmpty() ? "Tap to speak. AI and hands-free wake word are not connected." : voiceStatus);
        if (!lastVoice.isEmpty()) { space(l,8); add(l,text(lastVoice,16,fg,false)); }
        button(l,"Speak",this::startVoice); button(l,"Routines",() -> show("Routines")); button(l,"Devices",() -> show("Devices")); return l;
    }
    private LinearLayout camerasCard(boolean summary) {
        LinearLayout l=card("Cameras"); info(l,"No cameras connected. Live feeds require a camera provider.");
        if (summary) button(l,"View cameras",() -> show("Cameras")); return l;
    }
    private LinearLayout locationsCard(boolean summary) {
        LinearLayout l=card("Family locations"); info(l,"No location provider connected. Find My access is not available yet.");
        if (summary) button(l,"View locations",() -> show("Locations")); return l;
    }
    private JSONArray entries(String key) {
        try { return new JSONArray(prefs.getString(key,"[]")); } catch(Exception e) { return new JSONArray(); }
    }
    private void save(String key, JSONArray data) { prefs.edit().putString(key,data.toString()).apply(); }
    private ArrayList<JSONObject> sorted(String key) {
        JSONArray a=entries(key); ArrayList<JSONObject> list=new ArrayList<>();
        for(int i=0;i<a.length();i++) { JSONObject item=a.optJSONObject(i); if(item!=null) list.add(item); }
        list.sort(Comparator.comparing(o->o.optString("when"))); return list;
    }
    private LinearLayout calendarCard(boolean summary) {
        LinearLayout l=card("Family calendar"); ArrayList<JSONObject> events=sorted("events");
        int count=0;
        for (JSONObject e: events) {
            if(summary && e.optString("when").compareTo(LocalDate.now().toString())<0) continue;
            if(summary && count>=4) break; count++;
            eventRow(l,e,"events",!summary);
        }
        if(count==0) info(l,summary?"No upcoming local events.":"No local events yet.");
        if(summary) button(l,"Open calendar",()->show("Calendar"));
        else { info(l,"Stored on this tablet. External calendar sync is not enabled."); button(l,"Add event",()->editEntry("events")); }
        return l;
    }
    private LinearLayout routineCard() {
        LinearLayout l=card("Routines"); info(l,"Saved plans only. Automatic execution and device actions are not connected.");
        for(JSONObject r:sorted("routines")) eventRow(l,r,"routines",true);
        button(l,"Add routine plan",()->editEntry("routines")); return l;
    }
    private void eventRow(LinearLayout l,JSONObject e,String key,boolean removable) {
        space(l,8); add(l,text(e.optString("name"),16,fg,true));
        info(l,e.optString("when").replace("T","  "));
        if(removable) {
            TextView remove=action("Remove",()->new AlertDialog.Builder(this).setTitle("Remove this entry?")
                .setNegativeButton("Cancel",null).setPositiveButton("Remove",(d,w)->{
                    JSONArray a=entries(key), next=new JSONArray();
                    for(int i=0;i<a.length();i++){JSONObject item=a.optJSONObject(i); if(item!=null && !item.optString("id").equals(e.optString("id"))) next.put(item);}
                    save(key,next); render();
                }).show()); add(l,remove);
        }
    }
    private void editEntry(String key) {
        boolean event=key.equals("events"); LinearLayout fields=column(); fields.setPadding(dp(20),dp(8),dp(20),dp(8));
        EditText name=new EditText(this); name.setHint(event?"Event name":"Routine name"); name.setSingleLine(true); add(fields,name);
        final LocalDate[] date={LocalDate.now()}; final LocalTime[] time={LocalTime.of(22,0)};
        if(event){Button pickDate=new Button(this); pickDate.setText(date[0].toString()); add(fields,pickDate);
            pickDate.setOnClickListener(v->new DatePickerDialog(this,(p,y,m,d)->{date[0]=LocalDate.of(y,m+1,d);pickDate.setText(date[0].toString());},date[0].getYear(),date[0].getMonthValue()-1,date[0].getDayOfMonth()).show());}
        Button pickTime=new Button(this); pickTime.setText(time[0].toString()); add(fields,pickTime);
        pickTime.setOnClickListener(v->new TimePickerDialog(this,(p,h,m)->{time[0]=LocalTime.of(h,m);pickTime.setText(time[0].toString());},time[0].getHour(),time[0].getMinute(),true).show());
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(event?"Add event":"Add daily routine plan").setView(fields).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
        dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{
            String title=name.getText().toString().trim(); if(title.isEmpty()){name.setError("Required");return;}
            try{JSONObject item=new JSONObject();item.put("id",java.util.UUID.randomUUID().toString());item.put("name",title);
                String t=time[0].format(DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT)); item.put("when",event?date[0]+"T"+t:t);
                JSONArray a=entries(key);a.put(item);save(key,a);dialog.dismiss();render();
            }catch(Exception ex){Toast.makeText(this,"Could not save entry",Toast.LENGTH_SHORT).show();}
        })); dialog.show();
    }
    private LinearLayout deviceCard() {
        LinearLayout l=card("Smart home"); String endpoint=prefs.getString("endpoint","");
        info(l,endpoint.isEmpty()?"No smart home provider configured.":"Home Assistant endpoint: "+endpoint);
        if(!connectionStatus.isEmpty()){space(l,8);info(l,connectionStatus);}
        if(!endpoint.isEmpty())button(l,"Test connection",()->probe(endpoint));
        button(l,"Provider settings",()->show("Settings"));return l;
    }
    private void probe(String endpoint) {
        connectionStatus="Checking endpoint…";render();
        network.execute(()->{String result;
            try{result=new HomeAssistantProvider(endpoint).probe();}catch(Exception ex){result="Connection failed: "+ex.getClass().getSimpleName();}
            final String message=result;runOnUiThread(()->{if(isFinishing()||isDestroyed())return; if(!endpoint.equals(prefs.getString("endpoint","")))return;connectionStatus=message;if(page.equals("Devices"))render();});
        });
    }
    private void settings() {
        LinearLayout l=card("Appearance and providers");
        Switch theme=new Switch(this);theme.setText("Dark mode");theme.setTextColor(fg);theme.setChecked(dark);add(l,theme);
        theme.setOnCheckedChangeListener((v,on)->{prefs.edit().putBoolean("dark",on).apply();render();});
        Switch awake=new Switch(this);awake.setText("Keep screen awake");awake.setTextColor(fg);awake.setChecked(prefs.getBoolean("keep_awake",true));add(l,awake);
        awake.setOnCheckedChangeListener((v,on)->{prefs.edit().putBoolean("keep_awake",on).apply();render();});
        button(l,"Assistant name: "+prefs.getString("assistant","HCC"),()->editSetting("assistant","Assistant display name"));
        button(l,"Home Assistant endpoint",()->editSetting("endpoint","Optional Home Assistant base URL"));
        info(l,"HTTPS or local loopback HTTP only. The connection test does not authorize device control.");
        add(content,l);
    }
    private void editSetting(String key,String title) {
        EditText input=new EditText(this);input.setSingleLine(true);input.setText(prefs.getString(key,key.equals("assistant")?"HCC":""));
        if(key.equals("endpoint"))input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        AlertDialog d=new AlertDialog.Builder(this).setTitle(title).setView(input).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
        d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{
            String value=input.getText().toString().trim();
            if(key.equals("assistant")&&(value.isEmpty()||value.length()>40)){input.setError("Use 1–40 characters");return;}
            if(key.equals("endpoint")&&!value.isEmpty())try{new HomeAssistantProvider(value);}catch(Exception ex){input.setError("Use a valid HTTPS base URL or loopback HTTP URL");return;}
            prefs.edit().putString(key,value).apply();connectionStatus="";d.dismiss();render();
        }));d.show();
    }
    private void startVoice() {
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},10);return;}
        boolean local=Build.VERSION.SDK_INT>=31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(this);
        if(!local&&!SpeechRecognizer.isRecognitionAvailable(this)){voiceStatus="No speech recognition service available.";render();return;}
        if(!local){new AlertDialog.Builder(this).setTitle("Use system speech recognition?").setMessage("Your installed recognition service may send audio over the internet.").setNegativeButton("Cancel",null).setPositiveButton("Continue",(d,w)->listen(false)).show();}
        else listen(true);
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==10&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)startVoice();
    }
    private void listen(boolean local) {
        if(recognizer!=null)recognizer.destroy();
        try {
            recognizer=local&&Build.VERSION.SDK_INT>=31?SpeechRecognizer.createOnDeviceSpeechRecognizer(this):SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new RecognitionListener(){
                public void onReadyForSpeech(Bundle b){voiceStatus="Listening…";render();}
                public void onBeginningOfSpeech(){} public void onRmsChanged(float f){} public void onBufferReceived(byte[] b){}
                public void onEndOfSpeech(){voiceStatus="Processing speech…";render();}
                public void onError(int error){voiceStatus="Speech recognition unavailable or interrupted ("+error+").";render();}
                public void onResults(Bundle b){ArrayList<String> results=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);lastVoice=results!=null&&!results.isEmpty()?results.get(0):"";voiceStatus="Transcription only. AI is not connected.";render();}
                public void onPartialResults(Bundle b){} public void onEvent(int event,Bundle b){}
            });
            Intent intent=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            recognizer.startListening(intent);
        }catch(RuntimeException ex){voiceStatus="Could not start speech recognition.";render();}
    }
}
