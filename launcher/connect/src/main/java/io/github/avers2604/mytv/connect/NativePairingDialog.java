package io.github.avers2604.mytv.connect;

import android.app.*;
import android.os.*;
import android.text.InputFilter;
import android.widget.EditText;
import android.widget.LinearLayout;

/** TV-native pairing UI; no background connections or automatic trust replacement. */
final class NativePairingDialog implements AutoCloseable {
    private final Activity activity;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final NativePairedTv saved;
    private final NativePairingConnection connection=new NativePairingConnection();
    private AlertDialog dialog;
    private boolean closed,terminal;
    private final java.util.function.Consumer<String> paired;
    private final Runnable deadline=()->end(R.string.native_pair_timeout);

    private NativePairingDialog(Activity activity,java.util.function.Consumer<String> paired){
        this.activity=activity;this.paired=paired;saved=new NativePairedTv(activity);
    }
    static NativePairingDialog show(Activity activity,String initial,java.util.function.Consumer<String> paired){
        NativePairingDialog d=new NativePairingDialog(activity,paired);d.address(initial);return d;
    }
    private void replace(AlertDialog next){
        if(dialog!=null){dialog.setOnDismissListener(null);dialog.dismiss();}
        dialog=next;
        next.setOnDismissListener(x->close());
        next.show();
    }
    private void address(String initial){
        EditText address=new EditText(activity);address.setSingleLine(true);address.setHint(R.string.probe_address);
        address.setFilters(new InputFilter[]{new InputFilter.LengthFilter(15)});
        address.setText(initial);
        replace(new AlertDialog.Builder(activity).setTitle(R.string.native_pair_title)
            .setMessage(R.string.native_pair_help).setView(address)
            .setPositiveButton(android.R.string.ok,null)
            .setNeutralButton(R.string.native_pair_forget,null)
            .setNegativeButton(android.R.string.cancel,null).create());
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            try{begin(ConnectProbe.privateAddress(address.getText().toString().trim()).getHostAddress());}
            catch(Exception invalid){address.setError(activity.getString(R.string.native_pair_invalid));}
        });
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            try{
                String ip=ConnectProbe.privateAddress(address.getText().toString().trim()).getHostAddress();
                new AlertDialog.Builder(activity).setMessage(R.string.native_pair_forget_confirm)
                    .setPositiveButton(android.R.string.ok,(d,w)->{
                        if(!closed&&saved.forget(ip))android.widget.Toast.makeText(activity,R.string.native_pair_forgot,android.widget.Toast.LENGTH_SHORT).show();
                    }).setNegativeButton(android.R.string.cancel,null).show();
            }catch(Exception invalid){address.setError(activity.getString(R.string.native_pair_invalid));}
        });
    }
    private void begin(String ip){
        String expected=saved.pin(ip);
        replace(new AlertDialog.Builder(activity).setTitle(R.string.native_pair_title)
                .setMessage(R.string.native_pair_start).setNegativeButton(android.R.string.cancel,null).create());
        main.postDelayed(deadline,20000);
        new Thread(()->{
            boolean ok=false;
            try{connection.begin(ip,expected);ok=true;}catch(Exception ignored){}
            final boolean ready=ok;
            main.post(()->{
                if(closed||terminal)return;
                main.removeCallbacks(deadline);
                if(ready)code(ip);else end(R.string.native_pair_failed);
            });
        },"MyTV-native-pair-start").start();
    }
    private void code(String ip){
        EditText pin=new EditText(activity);pin.setSingleLine(true);pin.setHint(R.string.native_pair_code);
        pin.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6),new InputFilter.AllCaps()});
        pin.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        replace(new AlertDialog.Builder(activity).setTitle(R.string.native_pair_title)
            .setMessage(R.string.native_pair_code_help).setView(pin)
            .setPositiveButton(android.R.string.ok,null)
            .setNegativeButton(android.R.string.cancel,null).create());
        main.postDelayed(deadline,60000);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String value=pin.getText().toString().trim();
            if(!value.matches("[0-9A-Fa-f]{6}")){pin.setError(activity.getString(R.string.native_pair_code_help));return;}
            main.removeCallbacks(deadline);
            replace(new AlertDialog.Builder(activity).setTitle(R.string.native_pair_title)
                .setMessage(R.string.native_pair_check).setNegativeButton(android.R.string.cancel,null).create());
            main.postDelayed(deadline,10000);
            new Thread(()->{
                String fingerprint=null;
                try{fingerprint=connection.finish(value);}catch(Exception ignored){}
                final String result=fingerprint;
                main.post(()->{
                    if(closed||terminal)return;
                    main.removeCallbacks(deadline);
                    if(result!=null&&saved.save(ip,result))success(ip);
                    else end(R.string.native_pair_failed);
                });
            },"MyTV-native-pair-finish").start();
        });
    }
    private void success(String ip){
        if(closed||terminal)return;terminal=true;
        connection.close();main.removeCallbacks(deadline);
        replace(new AlertDialog.Builder(activity).setTitle(R.string.native_pair_title)
            .setMessage(R.string.native_pair_success)
            .setPositiveButton(R.string.native_control_title,null)
            .setNegativeButton(android.R.string.cancel,null).create());
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(closed)return;close();paired.accept(ip);
        });
    }
    private void end(int message){
        if(closed||terminal)return;terminal=true;
        connection.close();main.removeCallbacks(deadline);
        replace(new AlertDialog.Builder(activity).setTitle(R.string.native_pair_title)
            .setMessage(message).setPositiveButton(android.R.string.ok,null).create());
    }
    @Override public void close(){
        if(closed)return;closed=true;main.removeCallbacks(deadline);connection.close();
        if(dialog!=null&&dialog.isShowing()){dialog.setOnDismissListener(null);dialog.dismiss();}
    }
}
