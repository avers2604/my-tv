package io.github.avers2604.mytv.connect;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.net.Uri;
import android.widget.RemoteViews;

/** Stateless widget renderer: no network access, polling, timers or service. */
public final class RemoteWidgetProvider extends AppWidgetProvider {
    static boolean owns(Context context,int id){
        if(id==AppWidgetManager.INVALID_APPWIDGET_ID)return false;
        AppWidgetProviderInfo info=AppWidgetManager.getInstance(context).getAppWidgetInfo(id);
        return info!=null&&new ComponentName(context,RemoteWidgetProvider.class).equals(info.provider);
    }
    private static SharedPreferences prefs(Context context){
        return context.getSharedPreferences("remote_widget_targets_v1",Context.MODE_PRIVATE);
    }
    static RemoteWidgetTarget target(Context context,int id){
        return RemoteWidgetTarget.decode(prefs(context).getString(Integer.toString(id),null));
    }
    static boolean bind(Context context,int id,RemoteWidgetTarget target){
        return owns(context,id)&&target!=null&&prefs(context).edit().putString(Integer.toString(id),target.encode()).commit();
    }
    static void update(Context context,int id){
        if(!owns(context,id))return;
        RemoteWidgetTarget target=target(context,id);
        RemoteViews views=new RemoteViews(context.getPackageName(),R.layout.remote_widget);
        boolean valid=target!=null&&target.matches(target.nonce,new NativePairedTv(context).pin(target.address));
        views.setTextViewText(R.id.widget_target,valid?new NativeTvProfiles(context).label(target.address,target.pin):context.getString(R.string.widget_setup_required));
        int[] ids={R.id.widget_remote,R.id.widget_down,R.id.widget_mute,R.id.widget_up};
        RemoteWidgetTarget.Action[] actions={RemoteWidgetTarget.Action.REMOTE,RemoteWidgetTarget.Action.DOWN,RemoteWidgetTarget.Action.MUTE,RemoteWidgetTarget.Action.UP};
        for(int i=0;i<ids.length;i++){
            Intent intent;
            if(valid){
                intent=new Intent(context,RemoteWidgetActivity.class)
                    .setAction("io.github.avers2604.mytv.connect.WIDGET_ACTION")
                    .setData(Uri.parse("mytv-widget://control/"+id+"/"+target.nonce+"/"+actions[i].name()))
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id)
                    .putExtra("nonce",target.nonce).putExtra("widget_action",actions[i].name());
            }else{
                intent=new Intent(context,RemoteWidgetConfigActivity.class)
                    .setData(Uri.parse("mytv-widget://configure/"+id))
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            views.setOnClickPendingIntent(ids[i],PendingIntent.getActivity(context,0,intent,
                PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        }
        AppWidgetManager.getInstance(context).updateAppWidget(id,views);
    }
    @Override public void onUpdate(Context context,AppWidgetManager manager,int[] ids){
        for(int id:ids)update(context,id);
    }
    @Override public void onDeleted(Context context,int[] ids){
        SharedPreferences.Editor editor=prefs(context).edit();
        for(int id:ids)editor.remove(Integer.toString(id));
        editor.apply();
    }
}
