package com.gathin.tvhome;

import android.app.*;
import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.view.WindowManager;
import android.widget.*;

/** Local camera manager with explicit foreground preview. */
public final class CameraSettingsActivity extends Activity {
    private CameraVault vault;
    private LinearLayout rows;
    private boolean testing,active;
    private OnvifDiscovery discovery;
    private AlertDialog searchDialog;
    private OnvifProfileDialog profileDialog;
    private DvripLightingDialog lightingDialog;
    private TextView status;
    @Override protected void attachBaseContext(Context base){super.attachBaseContext(LauncherLocale.wrap(base));}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        vault=new CameraVault(this);
        ScrollView scroll=new ScrollView(this);
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24,16,24,16);scroll.addView(layout);
        TextView title=new TextView(this);title.setText(R.string.camera_title);title.setTextSize(24);layout.addView(title);
        TextView hint=new TextView(this);hint.setText(R.string.camera_help);layout.addView(hint);
        status=new TextView(this);layout.addView(status);
        Button add=new Button(this);add.setText(R.string.camera_add);add.setOnClickListener(v->edit(null));layout.addView(add);
        Button discover=new Button(this);discover.setText(R.string.camera_discover);discover.setOnClickListener(v->discover());layout.addView(discover);
        Button grid=new Button(this);grid.setText(R.string.camera_grid_open);grid.setOnClickListener(v->openGrid());layout.addView(grid);
        rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);layout.addView(rows);
        setContentView(scroll);render();add.requestFocus();
    }
    @Override protected void onStart(){super.onStart();active=true;}
    @Override protected void onStop(){active=false;cancelDiscovery();if(profileDialog!=null){profileDialog.close();profileDialog=null;}if(lightingDialog!=null){lightingDialog.close();lightingDialog=null;}super.onStop();}
    private void cancelDiscovery(){
        if(discovery!=null){discovery.close();discovery=null;}
        if(searchDialog!=null){searchDialog.setOnDismissListener(null);searchDialog.dismiss();searchDialog=null;}
    }
    private void discover(){
        if(!active||discovery!=null)return;
        OnvifDiscovery current=new OnvifDiscovery();discovery=current;
        AlertDialog progress=new AlertDialog.Builder(this).setTitle(R.string.camera_discover)
            .setMessage(R.string.camera_discovering).setNegativeButton(android.R.string.cancel,null).create();
        searchDialog=progress;progress.setOnDismissListener(d->{if(discovery==current){current.close();discovery=null;}if(searchDialog==progress)searchDialog=null;});
        progress.show();
        new Thread(()->{
            java.util.List<OnvifDiscovery.Result> found=null;
            try{found=current.search(getApplicationContext());}catch(Exception ignored){}
            final java.util.List<OnvifDiscovery.Result> result=found;
            runOnUiThread(()->{
                if(!active||isFinishing()||discovery!=current)return;
                cancelDiscovery();
                if(result==null){status.setText(R.string.camera_discovery_failed);return;}
                if(result.isEmpty()){status.setText(R.string.camera_discovery_empty);return;}
                String[] labels=new String[result.size()];
                for(int i=0;i<labels.length;i++)labels[i]=result.get(i).host+" · ONVIF";
                searchDialog=new AlertDialog.Builder(this).setTitle(R.string.camera_discovered)
                    .setItems(labels,(d,w)->{
                        searchDialog=null;
                        OnvifDiscovery.Result selected=result.get(w);
                        new AlertDialog.Builder(this).setTitle(selected.host).setMessage(
                            getString(R.string.camera_discovery_details,selected.deviceService))
                            .setPositiveButton(R.string.camera_onvif_profiles,(x,y)->{
                                if(!active)return;
                                if(profileDialog!=null)profileDialog.close();
                                profileDialog=new OnvifProfileDialog(this,selected);profileDialog.show();
                            })
                            .setNeutralButton(R.string.camera_add,(x,y)->edit(null,selected.host))
                            .setNegativeButton(android.R.string.cancel,null).show();
                    }).setNegativeButton(android.R.string.cancel,null).create();
                AlertDialog list=searchDialog;list.setOnDismissListener(d->{if(searchDialog==list)searchDialog=null;});list.show();
            });
        },"MyTV-onvif-discovery").start();
    }
    boolean saveOnvif(CameraProfile profile){
        if(!active||isFinishing()||!vault.save(profile))return false;
        status.setText(R.string.camera_saved);render();return true;
    }
    private void openGrid(){
        if(!active)return;
        for(String id:vault.ids())if(vault.read(id)!=null){
            startActivity(new android.content.Intent(this,CameraPreviewActivity.class)
                .putExtra(CameraPreviewActivity.EXTRA_ID,id).putExtra("camera_grid_mode",4));return;
        }
        status.setText(R.string.camera_grid_no_profiles);
    }
    private void render(){
        rows.removeAllViews();
        for(String id:vault.ids()){
            CameraProfile p=vault.read(id);
            Button button=new Button(this);button.setAllCaps(false);
            button.setText(p==null?getString(R.string.camera_unreadable):p.name);
            button.setOnClickListener(v->menu(id));rows.addView(button);
        }
    }
    private void menu(String id){
        CameraProfile p=vault.read(id);
        if(p==null){remove(id);return;}
        new AlertDialog.Builder(this).setTitle(p.name)
            .setItems(new String[]{getString(R.string.camera_preview),getString(R.string.camera_edit),getString(R.string.camera_test),getString(R.string.camera_dvrip),getString(R.string.camera_remove)},(d,w)->{
                if(w==0)startActivity(new android.content.Intent(this,CameraPreviewActivity.class).putExtra(CameraPreviewActivity.EXTRA_ID,id));
                else if(w==1)edit(p);else if(w==2)test(p);else if(w==3){
                    if(!active)return;if(lightingDialog!=null)lightingDialog.close();
                    lightingDialog=new DvripLightingDialog(this,p);lightingDialog.show();
                }else remove(id);
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
    private void remove(String id){
        new AlertDialog.Builder(this).setMessage(R.string.camera_remove_confirm)
            .setPositiveButton(android.R.string.ok,(d,w)->{if(vault.delete(id))render();else status.setText(R.string.camera_save_failed);})
            .setNegativeButton(android.R.string.cancel,null).show();
    }
    private EditText field(LinearLayout layout,int hint,int limit,boolean secret){
        EditText text=new EditText(this);text.setSingleLine(true);text.setSaveEnabled(false);
        text.setInputType(InputType.TYPE_CLASS_TEXT|(secret?InputType.TYPE_TEXT_VARIATION_PASSWORD:InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        text.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        text.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(limit)});
        text.setHint(hint);layout.addView(text);return text;
    }
    private void edit(CameraProfile prior){edit(prior,null);}
    private void edit(CameraProfile prior,String discoveredHost){
        if(prior==null&&vault.ids().size()>=CameraProfile.LIMIT){status.setText(R.string.camera_limit);return;}
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);
        EditText name=field(form,R.string.camera_name,40,false),endpoint=field(form,R.string.camera_url,512,false),
            user=field(form,R.string.camera_user,128,false),pass=field(form,R.string.camera_password,128,true);
        if(prior!=null){name.setText(prior.name);endpoint.setText(prior.endpoint);user.setText(prior.user);pass.setText(prior.password);}
        else if(discoveredHost!=null){name.setText(discoveredHost);endpoint.setText("rtsp://"+discoveredHost+"/");endpoint.setSelection(endpoint.length());}
        ScrollView scroll=new ScrollView(this);scroll.addView(form);
        AlertDialog editor=new AlertDialog.Builder(this).setTitle(R.string.camera_edit).setView(scroll)
            .setPositiveButton(android.R.string.ok,null).setNegativeButton(android.R.string.cancel,null).create();
        editor.setOnDismissListener(d->{pass.setText("");endpoint.setText("");user.setText("");});
        editor.show();if(editor.getWindow()!=null)editor.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            CameraProfile p=CameraProfile.of(prior==null?CameraProfile.newId():prior.id,name.getText().toString(),
                endpoint.getText().toString().trim(),user.getText().toString(),pass.getText().toString());
            if(p==null){endpoint.setError(getString(R.string.camera_invalid));return;}
            if(prior!=null&&prior.hasOnvif()&&prior.endpoint.equals(p.endpoint)&&prior.user.equals(p.user)&&prior.password.equals(p.password))
                p=p.withOnvif(prior.deviceService,prior.profileToken);
            if(!vault.save(p)){status.setText(R.string.camera_save_failed);return;}
            editor.dismiss();status.setText(R.string.camera_saved);render();
        });
    }
    private void test(CameraProfile p){
        if(testing||!active)return;
        testing=true;status.setText(R.string.camera_testing);
        new Thread(()->{
            boolean ok=CameraReachability.test(getApplicationContext(),p);
            runOnUiThread(()->{
                testing=false;
                if(active&&!isFinishing())status.setText(ok?R.string.camera_reachable:R.string.camera_unreachable);
            });
        },"MyTV-camera-test").start();
    }
}
