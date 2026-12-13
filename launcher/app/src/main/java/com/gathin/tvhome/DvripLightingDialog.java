package com.gathin.tvhome;

import android.app.*;
import android.text.InputType;
import android.view.WindowManager;
import android.widget.*;

/** No persistent additional DVRIP credentials; one explicit check per dialog. */
final class DvripLightingDialog implements AutoCloseable {
    private final Activity activity;private final CameraProfile camera;
    private AlertDialog dialog;private EditText user,password;
    private volatile DvripLightingClient client;private volatile boolean closed;
    DvripLightingDialog(Activity activity,CameraProfile camera){this.activity=activity;this.camera=camera;}
    private void replace(AlertDialog next){
        if(closed)return;
        if(dialog!=null){dialog.setOnDismissListener(null);dialog.dismiss();}
        dialog=next;next.setOnDismissListener(d->close());next.show();
        if(next.getWindow()!=null)next.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }
    private EditText field(LinearLayout form,int hint,boolean secret,String initial){
        EditText field=new EditText(activity);field.setSingleLine(true);field.setSaveEnabled(false);
        field.setInputType(InputType.TYPE_CLASS_TEXT|(secret?InputType.TYPE_TEXT_VARIATION_PASSWORD:InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(128)});
        field.setHint(hint);field.setText(initial);form.addView(field);return field;
    }
    void show(){
        LinearLayout form=new LinearLayout(activity);form.setOrientation(LinearLayout.VERTICAL);
        user=field(form,R.string.camera_user,false,camera.user);
        password=field(form,R.string.camera_password,true,camera.password);
        replace(new AlertDialog.Builder(activity).setTitle(R.string.camera_dvrip).setMessage(
            activity.getString(R.string.camera_dvrip_consent,camera.host())).setView(form)
            .setPositiveButton(R.string.camera_dvrip_read,null).setNegativeButton(android.R.string.cancel,null).create());
        if(dialog==null)return;
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(closed)return;
            String u=user.getText().toString(),p=password.getText().toString();
            if(u.isEmpty()||!OnvifMediaCodec.credential(u)||!OnvifMediaCodec.credential(p)){user.setError(activity.getString(R.string.camera_invalid));return;}
            clearFields();
            replace(new AlertDialog.Builder(activity).setTitle(R.string.camera_dvrip).setMessage(R.string.camera_dvrip_loading)
                .setNegativeButton(android.R.string.cancel,null).create());
            DvripLightingClient current=new DvripLightingClient(activity,camera);client=current;
            new Thread(()->{
                DvripLightingStatus result=null;
                try{if(!closed)result=current.inspect(u,p);}catch(Exception ignored){}
                final DvripLightingStatus found=result;
                activity.runOnUiThread(()->{
                    if(closed||activity.isFinishing())return;
                    if(found==null)message(activity.getString(R.string.camera_dvrip_failed));
                    else{
                        String unknown=activity.getString(R.string.camera_dvrip_unknown);
                        String text=activity.getString(R.string.camera_dvrip_result,
                            found.white==null?unknown:found.white,found.dayNight==null?unknown:found.dayNight,
                            found.legacy==null?unknown:found.legacy);
                        if(!found.paramRead||!found.paramExRead)text+="\n"+activity.getString(R.string.camera_dvrip_partial);
                        message(text);
                    }
                });
            },"MyTV-dvrip-lighting").start();
        });
    }
    private void message(String text){
        replace(new AlertDialog.Builder(activity).setTitle(R.string.camera_dvrip).setMessage(text)
            .setPositiveButton(android.R.string.ok,null).create());
    }
    private void clearFields(){
        if(user!=null){user.setText("");user=null;}
        if(password!=null){password.setText("");password=null;}
    }
    @Override public void close(){
        closed=true;clearFields();if(client!=null){client.close();client=null;}
        if(dialog!=null){dialog.setOnDismissListener(null);dialog.dismiss();dialog=null;}
    }
}
