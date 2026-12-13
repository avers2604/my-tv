package com.gathin.tvhome;

import android.app.*;
import android.text.InputType;
import android.view.WindowManager;
import android.widget.*;
import java.util.*;

/** Explicit approval of a discovered camera, then one selected profile saved locally. */
final class OnvifProfileDialog implements AutoCloseable {
    private final CameraSettingsActivity activity;private final OnvifDiscovery.Result selected;
    private AlertDialog dialog;private volatile OnvifMediaClient client;private volatile boolean closed;
    private String user,password;
    OnvifProfileDialog(CameraSettingsActivity activity,OnvifDiscovery.Result selected){this.activity=activity;this.selected=selected;}
    private void replace(AlertDialog next){
        if(closed)return;
        if(dialog!=null){dialog.setOnDismissListener(null);dialog.dismiss();}
        dialog=next;next.setOnDismissListener(d->close());next.show();
        if(next.getWindow()!=null)next.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }
    void show(){
        LinearLayout form=new LinearLayout(activity);form.setOrientation(LinearLayout.VERTICAL);
        EditText login=new EditText(activity),secret=new EditText(activity);
        for(EditText field:new EditText[]{login,secret}){
            field.setSingleLine(true);field.setSaveEnabled(false);
            field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(128)});
            field.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);form.addView(field);
        }
        login.setHint(R.string.camera_user);secret.setHint(R.string.camera_password);
        secret.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        replace(new AlertDialog.Builder(activity).setTitle(selected.host).setMessage(R.string.camera_onvif_credentials)
            .setView(form).setPositiveButton(R.string.camera_onvif_profiles,null).setNegativeButton(android.R.string.cancel,null).create());
        if(dialog==null)return;
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(closed)return;
            user=login.getText().toString();password=secret.getText().toString();
            if(!OnvifMediaCodec.credential(user)||!OnvifMediaCodec.credential(password)||(user.isEmpty()&&!password.isEmpty())){
                secret.setError(activity.getString(R.string.camera_invalid));return;
            }
            secret.setText("");login.setText("");load();
        });
    }
    private void progress(){replace(new AlertDialog.Builder(activity).setTitle(R.string.camera_onvif_profiles)
        .setMessage(R.string.camera_onvif_loading).setNegativeButton(android.R.string.cancel,null).create());}
    private void load(){
        progress();final String u=user,p=password;
        new Thread(()->{
            try{
                OnvifMediaClient current=new OnvifMediaClient(activity,selected,u,p);
                client=current;if(closed){current.close();return;}
                List<OnvifMediaCodec.Profile> profiles=current.profiles();
                activity.runOnUiThread(()->{if(!closed)choose(profiles);});
            }catch(Exception invalid){activity.runOnUiThread(()->{if(!closed)fail();});}
        },"MyTV-onvif-profiles").start();
    }
    private void choose(List<OnvifMediaCodec.Profile> profiles){
        if(profiles.isEmpty()){fail();return;}
        String[] labels=new String[profiles.size()];
        for(int i=0;i<labels.length;i++){
            OnvifMediaCodec.Profile p=profiles.get(i);
            labels[i]=p.name+" · "+p.encoding+(p.width>0&&p.height>0?" · "+p.width+" × "+p.height:"");
        }
        replace(new AlertDialog.Builder(activity).setTitle(R.string.camera_onvif_profiles).setItems(labels,null)
            .setNegativeButton(android.R.string.cancel,null).create());
        dialog.getListView().setOnItemClickListener((parent,view,position,id)->fetch(profiles.get(position)));
    }
    private void fetch(OnvifMediaCodec.Profile profile){
        if(closed||client==null)return;
        progress();final OnvifMediaClient current=client;
        new Thread(()->{
            try{
                String stream=current.stream(profile);
                activity.runOnUiThread(()->{if(!closed)confirm(profile,stream);});
            }catch(Exception invalid){activity.runOnUiThread(()->{if(!closed)fail();});}
        },"MyTV-onvif-stream").start();
    }
    private void confirm(OnvifMediaCodec.Profile profile,String uri){
        replace(new AlertDialog.Builder(activity).setTitle(R.string.camera_onvif_save)
            .setMessage(activity.getString(R.string.camera_onvif_save_message,profile.name,selected.host))
            .setPositiveButton(R.string.camera_add,null).setNegativeButton(android.R.string.cancel,null).create());
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(closed)return;
            String name=profile.name.length()<=40?profile.name:profile.name.substring(0,40);
            CameraProfile p=CameraProfile.of(CameraProfile.newId(),name,uri,user,password);
            if(p!=null)p=p.withOnvif(selected.deviceService,profile.token);
            if(p==null||!activity.saveOnvif(p)){fail();return;}
            close();
        });
    }
    private void fail(){
        if(client!=null)client.close();client=null;user=null;password=null;
        replace(new AlertDialog.Builder(activity).setTitle(R.string.camera_onvif_profiles).setMessage(R.string.camera_onvif_failed)
            .setPositiveButton(android.R.string.ok,null).create());
    }
    @Override public void close(){
        closed=true;if(client!=null)client.close();client=null;user=null;password=null;
        if(dialog!=null){dialog.setOnDismissListener(null);dialog.dismiss();dialog=null;}
    }
}
