package io.github.avers2604.mytv.connect;

import android.app.*;
import android.os.*;
import android.widget.*;
import android.view.View;
import java.util.*;
import remote.Remotemessage.RemoteKeyCode;

/** Explicit foreground-only native pult. The custom Connect channel remains separate. */
final class NativeRemoteDialog implements AutoCloseable {
    private final Activity activity;
    private final Handler main=new Handler(Looper.getMainLooper());
    private AlertDialog dialog;
    private NativeRemoteSession session;
    private TextView status;
    private NativeTouchpad touchpad;
    private NativeAppFavorites favorites;
    private UnifiedCatalogDialog unifiedCatalog;
    private Button unifiedButton,keyboardButton,tricolorButton;
    private AlertDialog keyboardDialog;
    private EditText keyboardInput;
    private String nativePin, nativeAddress;
    private NativeTvProfiles profiles;
    private LinearLayout shortcutRows;
    private TextView profileName;
    private AlertDialog profileEditor;
    private final List<Button> shortcutButtons=new ArrayList<>();
    private LinearLayout appRows;
    private final List<Button> appButtons=new ArrayList<>();
    private boolean closed,busy,ready;
    private final Map<Button,RemoteKeyCode> keys=new LinkedHashMap<>();
    private final Runnable connectDeadline=()->fail(R.string.native_control_failed);
    private NativeRemoteDialog(Activity activity){this.activity=activity;}
    static NativeRemoteDialog show(Activity activity){
        NativeRemoteDialog d=new NativeRemoteDialog(activity);d.choose();return d;
    }
    static NativeRemoteDialog show(Activity activity,String address){
        NativeRemoteDialog d=new NativeRemoteDialog(activity);
        d.open(address,new NativePairedTv(activity).pin(address));return d;
    }
    private void replace(AlertDialog next){
        if(dialog!=null){dialog.setOnDismissListener(null);dialog.dismiss();}
        dialog=next;next.setOnDismissListener(x->close());next.show();
    }
    private void choose(){
        NativePairedTv store=new NativePairedTv(activity);
        String[] addresses=store.addresses();
        if(addresses.length==0){
            replace(new AlertDialog.Builder(activity).setTitle(R.string.native_control_title)
                .setMessage(R.string.native_control_pair_first).setPositiveButton(android.R.string.ok,null).create());
            return;
        }
        replace(new AlertDialog.Builder(activity).setTitle(R.string.native_control_title)
            .setItems(new NativeTvProfiles(activity).labels(addresses),(d,w)->{
                if(!closed)open(addresses[w],store.pin(addresses[w]));
            }).setNegativeButton(android.R.string.cancel,null).create());
        // Override list listener: AlertDialog's default auto-dismiss must not close the new dialog.
        dialog.getListView().setOnItemClickListener((parent,view,position,id)->{
            if(!closed)open(addresses[position],store.pin(addresses[position]));
        });
    }
    private void open(String address,String pin){
        if(ConnectIdentity.parse(pin)==null){fail(R.string.native_control_pair_first);return;}
        ScrollView scroll=new ScrollView(activity);
        LinearLayout layout=new LinearLayout(activity);layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(RemoteUi.dp(activity,12),RemoteUi.dp(activity,12),RemoteUi.dp(activity,12),RemoteUi.dp(activity,16));
        layout.setBackgroundColor(RemoteUi.BACKGROUND);scroll.setBackgroundColor(RemoteUi.BACKGROUND);scroll.setFillViewport(true);scroll.addView(layout);
        status=new TextView(activity);status.setText(R.string.native_control_connecting);layout.addView(status);
        nativePin=pin;nativeAddress=address;
        profiles=new NativeTvProfiles(activity);
        profileName=new TextView(activity);RemoteUi.text(profileName,true);layout.addView(profileName);RemoteUi.text(status,false);
        shortcutRows=new LinearLayout(activity);shortcutRows.setOrientation(LinearLayout.HORIZONTAL);layout.addView(shortcutRows);
        renderProfile();
        RemoteUi.section(layout,R.string.remote_navigation);
        LinearLayout navigation=new LinearLayout(activity);navigation.setOrientation(LinearLayout.VERTICAL);RemoteUi.card(navigation);layout.addView(navigation);
        row(navigation,new int[]{R.string.native_key_back,R.string.native_key_home,R.string.native_key_power},
            new RemoteKeyCode[]{RemoteKeyCode.KEYCODE_BACK,RemoteKeyCode.KEYCODE_HOME,RemoteKeyCode.KEYCODE_POWER});
        row(navigation,new int[]{0,R.string.native_key_up,0},
            new RemoteKeyCode[]{null,RemoteKeyCode.KEYCODE_DPAD_UP,null});
        row(navigation,new int[]{R.string.native_key_left,R.string.native_key_ok,R.string.native_key_right},
            new RemoteKeyCode[]{RemoteKeyCode.KEYCODE_DPAD_LEFT,RemoteKeyCode.KEYCODE_DPAD_CENTER,RemoteKeyCode.KEYCODE_DPAD_RIGHT});
        row(navigation,new int[]{0,R.string.native_key_down,0},
            new RemoteKeyCode[]{null,RemoteKeyCode.KEYCODE_DPAD_DOWN,null});
        touchpad=new NativeTouchpad(activity,this::send);touchpad.setEnabled(false);
        RemoteUi.button(touchpad,false,false);
        Button navMode=new Button(activity);navMode.setText(R.string.remote_show_touchpad);RemoteUi.button(navMode,false,false);
        layout.addView(navMode);
        touchpad.setVisibility(View.GONE);
        layout.addView(touchpad,new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,RemoteUi.dp(activity,128)));
        navMode.setOnClickListener(v->{
            boolean show=touchpad.getVisibility()!=View.VISIBLE;
            touchpad.setVisibility(show?View.VISIBLE:View.GONE);
            navMode.setText(show?R.string.remote_hide_touchpad:R.string.remote_show_touchpad);
        });
        RemoteUi.section(layout,R.string.remote_volume_media);
        row(layout,new int[]{R.string.pair_volume_down,R.string.pair_mute,R.string.pair_volume_up},
            new RemoteKeyCode[]{RemoteKeyCode.KEYCODE_VOLUME_DOWN,RemoteKeyCode.KEYCODE_VOLUME_MUTE,RemoteKeyCode.KEYCODE_VOLUME_UP});
        row(layout,new int[]{R.string.native_key_prev,R.string.native_key_play,R.string.native_key_next},
            new RemoteKeyCode[]{RemoteKeyCode.KEYCODE_MEDIA_PREVIOUS,RemoteKeyCode.KEYCODE_MEDIA_PLAY_PAUSE,RemoteKeyCode.KEYCODE_MEDIA_NEXT});
        RemoteUi.section(layout,R.string.remote_tv_controls);
        tricolorButton=new Button(activity);tricolorButton.setText(R.string.unified_tricolor);
        RemoteUi.button(tricolorButton,true,false);tricolorButton.setEnabled(false);
        tricolorButton.setOnClickListener(v->{
            if(closed||!ready||busy)return;
            if(unifiedCatalog!=null)unifiedCatalog.close();
            unifiedCatalog=UnifiedCatalogDialog.showTricolor(activity,nativePin);
        });
        // Keep the new shortcut optional, in keeping with the original optional Tricolor tile.
        layout.addView(tricolorButton);tricolorButton.setVisibility(tricolorEnabled()?View.VISIBLE:View.GONE);
        row(layout,new int[]{R.string.native_channel_down,R.string.native_input,R.string.native_channel_up},
            new RemoteKeyCode[]{RemoteKeyCode.KEYCODE_CHANNEL_DOWN,RemoteKeyCode.KEYCODE_TV_INPUT,RemoteKeyCode.KEYCODE_CHANNEL_UP});
        row(layout,new int[]{R.string.native_rewind,R.string.native_stop,R.string.native_forward},
            new RemoteKeyCode[]{RemoteKeyCode.KEYCODE_MEDIA_REWIND,RemoteKeyCode.KEYCODE_MEDIA_STOP,RemoteKeyCode.KEYCODE_MEDIA_FAST_FORWARD});
        // Extra keys are optional; HDMI/TV input behavior depends on firmware and CEC.
        LinearLayout extra=new LinearLayout(activity);extra.setOrientation(LinearLayout.VERTICAL);
        extra.setVisibility(View.GONE);
        Button more=new Button(activity);more.setText(R.string.native_more_keys);
        RemoteUi.button(more,false,false);more.setOnClickListener(v->RemoteUi.toggle(more,extra));
        layout.addView(more);layout.addView(extra);
        row(extra,new int[]{R.string.native_hdmi1,R.string.native_hdmi2},
            new RemoteKeyCode[]{RemoteKeyCode.KEYCODE_TV_INPUT_HDMI_1,RemoteKeyCode.KEYCODE_TV_INPUT_HDMI_2});
        row(extra,new int[]{R.string.native_hdmi3,R.string.native_hdmi4},
            new RemoteKeyCode[]{RemoteKeyCode.KEYCODE_TV_INPUT_HDMI_3,RemoteKeyCode.KEYCODE_TV_INPUT_HDMI_4});
        row(extra,new int[]{R.string.native_digit1,R.string.native_digit2,R.string.native_digit3},
            new RemoteKeyCode[]{RemoteKeyCode.KEYCODE_1,RemoteKeyCode.KEYCODE_2,RemoteKeyCode.KEYCODE_3});
        row(extra,new int[]{R.string.native_digit4,R.string.native_digit5,R.string.native_digit6},
            new RemoteKeyCode[]{RemoteKeyCode.KEYCODE_4,RemoteKeyCode.KEYCODE_5,RemoteKeyCode.KEYCODE_6});
        row(extra,new int[]{R.string.native_digit7,R.string.native_digit8,R.string.native_digit9},
            new RemoteKeyCode[]{RemoteKeyCode.KEYCODE_7,RemoteKeyCode.KEYCODE_8,RemoteKeyCode.KEYCODE_9});
        row(extra,new int[]{0,R.string.native_digit0,0},new RemoteKeyCode[]{null,RemoteKeyCode.KEYCODE_0,null});
        RemoteUi.section(layout,R.string.remote_tools);
        LinearLayout tools=new LinearLayout(activity);tools.setOrientation(LinearLayout.VERTICAL);RemoteUi.card(tools);
        layout.addView(tools);
        Button customize=new Button(activity);customize.setText(R.string.profile_edit);customize.setOnClickListener(v->editProfile());tools.addView(customize);RemoteUi.button(customize,false,false);
        favorites=new NativeAppFavorites(activity,pin);
        Button apps=new Button(activity);apps.setText(R.string.native_apps_title);
        tools.addView(apps);RemoteUi.button(apps,false,false);
        unifiedButton=new Button(activity);unifiedButton.setText(R.string.unified_title);
        unifiedButton.setEnabled(false);unifiedButton.setOnClickListener(v->{
            if(closed||!ready||busy)return;
            if(unifiedCatalog!=null)unifiedCatalog.close();
            unifiedCatalog=UnifiedCatalogDialog.show(activity,nativePin);
        });
        tools.addView(unifiedButton);RemoteUi.button(unifiedButton,false,false);
        keyboardButton=new Button(activity);keyboardButton.setText(R.string.native_keyboard);
        keyboardButton.setEnabled(false);keyboardButton.setOnClickListener(v->keyboard());
        tools.addView(keyboardButton);RemoteUi.button(keyboardButton,false,false);
        appRows=new LinearLayout(activity);appRows.setOrientation(LinearLayout.VERTICAL);appRows.setVisibility(View.GONE);
        tools.addView(appRows);renderApps();
        apps.setOnClickListener(v->RemoteUi.toggle(apps,appRows));
        replace(new AlertDialog.Builder(activity).setTitle(R.string.native_control_title)
            .setView(scroll).setNegativeButton(R.string.pair_disconnect,null).create());
        if(dialog.getWindow()!=null){
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(RemoteUi.BACKGROUND));
            dialog.getWindow().setLayout(android.view.WindowManager.LayoutParams.MATCH_PARENT,android.view.WindowManager.LayoutParams.MATCH_PARENT);
        }
        session=new NativeRemoteSession(main,new NativeRemoteSession.Listener(){
            public void state(boolean state){
                if(closed)return;
                ready=state;
                if(state)main.removeCallbacks(connectDeadline);
                status.setText(state?R.string.native_control_ready:R.string.native_control_connecting);
                update();
            }
            public void ended(){if(!closed)fail(R.string.native_control_failed);}
        });
        main.postDelayed(connectDeadline,20000);
        session.start(address,pin);
    }
    private void row(LinearLayout layout,int[] labels,RemoteKeyCode[] codes){
        LinearLayout row=new LinearLayout(activity);row.setOrientation(LinearLayout.HORIZONTAL);layout.addView(row);
        for(int i=0;i<codes.length;i++){
            RemoteKeyCode key=codes[i];
            LinearLayout.LayoutParams params=RemoteUi.weighted(activity);
            if(key==null){row.addView(new View(activity),params);continue;}
            Button button=new Button(activity);button.setText(labels[i]);RemoteUi.button(button,key==RemoteKeyCode.KEYCODE_DPAD_CENTER,key==RemoteKeyCode.KEYCODE_POWER);button.setEnabled(false);
            button.setOnClickListener(v->send(key));
            button.setOnLongClickListener(v->{
                if(session!=null&&session.supportsHold(key)){send(key,true);return true;}
                return false;
            });
            keys.put(button,key);row.addView(button,params);
        }
    }
    private void renderApps(){
        appRows.removeAllViews();appButtons.clear();
        TextView help=new TextView(activity);help.setText(R.string.native_apps_help);RemoteUi.text(help,false);appRows.addView(help);
        for(NativeAppShortcut shortcut:favorites.list()){
            LinearLayout row=new LinearLayout(activity);row.setOrientation(LinearLayout.HORIZONTAL);appRows.addView(row);
            Button launch=new Button(activity);launch.setAllCaps(false);launch.setText(shortcut.name);
            RemoteUi.button(launch,false,false);launch.setEnabled(false);launch.setOnClickListener(v->launchApp(shortcut.pkg));
            row.addView(launch,new LinearLayout.LayoutParams(0,LinearLayout.LayoutParams.WRAP_CONTENT,1));appButtons.add(launch);
            Button edit=new Button(activity);edit.setText(R.string.native_app_edit);RemoteUi.button(edit,false,false);edit.setOnClickListener(v->editApp(shortcut));
            row.addView(edit);
        }
        Button add=new Button(activity);add.setText(R.string.native_app_add);RemoteUi.button(add,false,false);add.setOnClickListener(v->editApp(null));appRows.addView(add);
        update();
    }
    private void editApp(NativeAppShortcut previous){
        LinearLayout form=new LinearLayout(activity);form.setOrientation(LinearLayout.VERTICAL);
        EditText name=new EditText(activity),pkg=new EditText(activity);
        name.setSingleLine(true);pkg.setSingleLine(true);name.setHint(R.string.native_app_name);pkg.setHint(R.string.native_app_package);
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(40)});
        pkg.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(255)});
        if(previous!=null){name.setText(previous.name);pkg.setText(previous.pkg);pkg.setEnabled(false);}
        form.addView(name);form.addView(pkg);
        AlertDialog.Builder builder=new AlertDialog.Builder(activity).setTitle(R.string.native_app_edit).setView(form)
            .setPositiveButton(android.R.string.ok,null).setNegativeButton(android.R.string.cancel,null);
        if(previous!=null)builder.setNeutralButton(R.string.native_app_remove,(d,w)->{
            if(!closed){favorites.save(NativeAppShortcut.remove(favorites.list(),previous.pkg));renderApps();}
        });
        AlertDialog editor=builder.create();editor.show();
        editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(closed){editor.dismiss();return;}
            NativeAppShortcut item=NativeAppShortcut.of(name.getText().toString(),pkg.getText().toString().trim());
            Set<String> records=NativeAppShortcut.update(favorites.list(),item);
            if(records==null){pkg.setError(activity.getString(R.string.native_app_invalid));return;}
            favorites.save(records);editor.dismiss();renderApps();
        });
    }
    private void launchApp(String pkg){
        if(closed||!ready||busy||session==null||!session.supportsApps())return;
        NativeRemoteSession current=session;busy=true;update();
        Runnable deadline=current::close;main.postDelayed(deadline,5000);
        new Thread(()->{
            boolean ok=false;
            try{current.launch(pkg);ok=true;}catch(Exception ignored){}
            final boolean sent=ok;
            main.post(()->{
                main.removeCallbacks(deadline);
                if(closed||session!=current)return;
                busy=false;
                if(!sent)fail(R.string.native_control_uncertain);
                else{status.setText(R.string.native_app_sent);update();}
            });
        },"MyTV-native-app").start();
    }
    private void keyboard(){
        if(closed||busy||session==null||!session.supportsIme())return;
        long ticket=session.imeSnapshot();
        if(ticket<0){
            status.setText(R.string.native_keyboard_focus);return;
        }
        EditText input=new EditText(activity);
        input.setSingleLine(true);input.setSaveEnabled(false);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|
            android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(NativeImeState.LIMIT)});
        input.setHint(R.string.native_keyboard_hint);
        keyboardInput=input;
        AlertDialog editor=new AlertDialog.Builder(activity).setTitle(R.string.native_keyboard)
            .setMessage(R.string.native_keyboard_help).setView(input)
            .setPositiveButton(R.string.native_keyboard_send,null).setNegativeButton(android.R.string.cancel,null).create();
        keyboardDialog=editor;
        editor.setOnDismissListener(d->{input.setText("");if(keyboardDialog==editor){keyboardDialog=null;keyboardInput=null;}});
        editor.show();
        if(editor.getWindow()!=null)editor.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(closed||busy||session==null){editor.dismiss();return;}
            String text=input.getText().toString();
            if(!NativeImeState.valid(text)){input.setError(activity.getString(R.string.native_keyboard_invalid));return;}
            if(session.imeSnapshot()!=ticket){editor.dismiss();status.setText(R.string.native_keyboard_changed);return;}
            editor.dismiss();sendText(ticket,text);
        });
    }
    private void closeKeyboard(){
        if(keyboardInput!=null)keyboardInput.setText("");
        if(keyboardDialog!=null)keyboardDialog.dismiss();
        keyboardDialog=null;keyboardInput=null;
    }
    private void sendText(long ticket,String text){
        if(closed||busy||session==null)return;
        NativeRemoteSession current=session;busy=true;update();
        Runnable deadline=current::close;main.postDelayed(deadline,5000);
        new Thread(()->{
            int outcome=0;
            try{outcome=current.sendText(ticket,text)?1:2;}catch(Exception ignored){}
            final int result=outcome;
            main.post(()->{
                main.removeCallbacks(deadline);
                if(closed||session!=current)return;
                busy=false;
                if(result==0)fail(R.string.native_control_uncertain);
                else{status.setText(result==1?R.string.native_keyboard_sent:R.string.native_keyboard_changed);update();}
            });
        },"MyTV-native-ime").start();
    }
    private int shortcutLabel(NativeTvProfile.Shortcut s){
        switch(s){
            case HDMI1:return R.string.native_hdmi1;
            case HDMI2:return R.string.native_hdmi2;
            case HDMI3:return R.string.native_hdmi3;
            case HDMI4:return R.string.native_hdmi4;
            case SOURCE:return R.string.native_input;
            case HOME:return R.string.native_key_home;
            case BACK:return R.string.native_key_back;
            case PLAY:return R.string.native_key_play;
            case MUTE:return R.string.pair_mute;
            case CHANNEL_UP:return R.string.native_channel_up;
            case CHANNEL_DOWN:return R.string.native_channel_down;
            default:return R.string.profile_none;
        }
    }
    private void renderProfile(){
        NativeTvProfile profile=profiles.get(nativePin);
        profileName.setText(profiles.label(nativeAddress,nativePin));
        for(Button button:shortcutButtons)keys.remove(button);
        shortcutButtons.clear();shortcutRows.removeAllViews();
        for(NativeTvProfile.Shortcut s:new NativeTvProfile.Shortcut[]{profile.first,profile.second,profile.third}){
            if(s.key==null)continue;
            Button button=new Button(activity);button.setText(shortcutLabel(s));RemoteUi.button(button,false,false);button.setEnabled(false);
            button.setOnClickListener(v->send(s.key));shortcutRows.addView(button,RemoteUi.weighted(activity));
            keys.put(button,s.key);shortcutButtons.add(button);
        }
        update();
    }
    private boolean tricolorEnabled(){
        return activity.getSharedPreferences("native_tricolor_shortcut_v1",android.content.Context.MODE_PRIVATE)
            .getBoolean(UnifiedTvLink.canonical(nativePin),false);
    }
    private void editProfile(){
        if(closed)return;
        NativeTvProfile profile=profiles.get(nativePin);
        LinearLayout form=new LinearLayout(activity);form.setOrientation(LinearLayout.VERTICAL);
        EditText name=new EditText(activity);name.setSingleLine(true);name.setHint(R.string.profile_name);
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(40)});name.setText(profile.name);form.addView(name);
        NativeTvProfile.Shortcut[] options=NativeTvProfile.Shortcut.values();
        String[] labels=new String[options.length];
        for(int i=0;i<options.length;i++)labels[i]=activity.getString(shortcutLabel(options[i]));
        Spinner[] slots=new Spinner[3];
        NativeTvProfile.Shortcut[] current={profile.first,profile.second,profile.third};
        for(int i=0;i<3;i++){
            TextView label=new TextView(activity);label.setText(activity.getString(R.string.profile_slot,i+1));form.addView(label);
            Spinner spinner=new Spinner(activity);slots[i]=spinner;
            ArrayAdapter<String> adapter=new ArrayAdapter<>(activity,android.R.layout.simple_spinner_item,labels);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinner.setAdapter(adapter);spinner.setSelection(current[i].ordinal());form.addView(spinner);
        }
        CheckBox tricolor=new CheckBox(activity);tricolor.setText(R.string.profile_tricolor_show);
        tricolor.setChecked(tricolorEnabled());form.addView(tricolor);
        AlertDialog editor=new AlertDialog.Builder(activity).setTitle(R.string.profile_edit).setView(form)
            .setPositiveButton(android.R.string.ok,null).setNegativeButton(android.R.string.cancel,null).create();
        profileEditor=editor;editor.setOnDismissListener(d->{if(profileEditor==editor)profileEditor=null;});editor.show();
        editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(closed){editor.dismiss();return;}
            NativeTvProfile next=NativeTvProfile.of(name.getText().toString(),options[slots[0].getSelectedItemPosition()],
                options[slots[1].getSelectedItemPosition()],options[slots[2].getSelectedItemPosition()]);
            if(next==null||!profiles.save(nativePin,next)){name.setError(activity.getString(R.string.profile_invalid));return;}
            activity.getSharedPreferences("native_tricolor_shortcut_v1",android.content.Context.MODE_PRIVATE)
                .edit().putBoolean(UnifiedTvLink.canonical(nativePin),tricolor.isChecked()).apply();
            if(tricolorButton!=null)tricolorButton.setVisibility(tricolor.isChecked()?View.VISIBLE:View.GONE);
            editor.dismiss();renderProfile();
            android.appwidget.AppWidgetManager manager=android.appwidget.AppWidgetManager.getInstance(activity);
            int[] ids=manager.getAppWidgetIds(new android.content.ComponentName(activity,RemoteWidgetProvider.class));
            for(int id:ids)RemoteWidgetProvider.update(activity,id);
            android.service.quicksettings.TileService.requestListeningState(activity,new android.content.ComponentName(activity,RemoteTileService.class));
        });
    }
    private void update(){
        for(Map.Entry<Button,RemoteKeyCode> entry:keys.entrySet())
            entry.getKey().setEnabled(ready&&!busy&&session!=null&&session.supports(entry.getValue()));
        if(touchpad!=null)touchpad.setEnabled(ready&&!busy&&session!=null&&session.supports(RemoteKeyCode.KEYCODE_DPAD_CENTER));
        for(Button app:appButtons)app.setEnabled(ready&&!busy&&session!=null&&session.supportsApps());
        if(unifiedButton!=null)unifiedButton.setEnabled(ready&&!busy&&session!=null);
        if(tricolorButton!=null)tricolorButton.setEnabled(ready&&!busy&&session!=null);
        if(keyboardButton!=null)keyboardButton.setEnabled(ready&&!busy&&session!=null&&session.supportsIme());
    }
    private void send(RemoteKeyCode key){send(key,false);}
    private void send(RemoteKeyCode key,boolean hold){
        if(closed||!ready||busy||session==null||!session.supports(key)||(hold&&!session.supportsHold(key)))return;
        NativeRemoteSession current=session;
        busy=true;update();
        Runnable deadline=current::close;main.postDelayed(deadline,5000);
        new Thread(()->{
            boolean ok=false;
            try{if(hold)current.hold(key);else current.send(key);ok=true;}catch(Exception ignored){}
            final boolean sent=ok;
            main.post(()->{
                main.removeCallbacks(deadline);
                if(closed||session!=current)return;
                busy=false;
                if(!sent)fail(R.string.native_control_uncertain);
                else{status.setText(R.string.native_control_sent);update();}
            });
        },"MyTV-native-key").start();
    }
    private void fail(int message){
        main.removeCallbacks(connectDeadline);ready=false;busy=false;closeKeyboard();
        if(unifiedCatalog!=null){unifiedCatalog.close();unifiedCatalog=null;}
        if(session!=null){session.close();session=null;}
        if(status!=null){status.setText(message);update();}
        else replace(new AlertDialog.Builder(activity).setTitle(R.string.native_control_title)
            .setMessage(message).setPositiveButton(android.R.string.ok,null).create());
    }
    @Override public void close(){
        if(closed)return;closed=true;main.removeCallbacks(connectDeadline);closeKeyboard();
        if(profileEditor!=null){profileEditor.dismiss();profileEditor=null;}
        if(unifiedCatalog!=null){unifiedCatalog.close();unifiedCatalog=null;}
        if(session!=null){session.close();session=null;}
        if(dialog!=null&&dialog.isShowing()){dialog.setOnDismissListener(null);dialog.dismiss();}
    }
}
