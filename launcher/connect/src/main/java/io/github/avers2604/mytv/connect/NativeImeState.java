package io.github.avers2604.mytv.connect;

import java.io.IOException;
import remote.Remotemessage.*;

/** Tracks only protocol counters, never stores TV field contents or app names. */
final class NativeImeState {
    static final int LIMIT=512;
    private Integer ime,field;
    private long revision;
    void reset(){ime=null;field=null;revision++;}
    void receive(RemoteMessage message){
        if(message.hasRemoteImeKeyInject()){
            RemoteImeKeyInject inject=message.getRemoteImeKeyInject();
            ime=inject.hasAppInfo()?inject.getAppInfo().getCounter():null;
            field=inject.hasTextFieldStatus()?inject.getTextFieldStatus().getCounterField():null;
            revision++;
        }else if(message.hasRemoteImeShowRequest()){
            RemoteImeShowRequest show=message.getRemoteImeShowRequest();
            field=show.hasRemoteTextFieldStatus()?show.getRemoteTextFieldStatus().getCounterField():null;
            revision++;
        }else if(message.hasRemoteImeBatchEdit()&&(ime!=null||field!=null)){
            RemoteImeBatchEdit batch=message.getRemoteImeBatchEdit();
            if(ime==null||ime==0)ime=batch.getImeCounter();
            if(field==null||field==0)field=batch.getFieldCounter();
            revision++;
        }
    }
    long snapshot(){return ime!=null&&field!=null?revision:-1;}
    static boolean valid(String text){
        if(text==null||text.isEmpty()||text.length()>LIMIT)return false;
        for(int i=0;i<text.length();i++){
            char ch=text.charAt(i);
            if(Character.isISOControl(ch))return false;
            if(Character.isHighSurrogate(ch)){
                if(i+1>=text.length()||!Character.isLowSurrogate(text.charAt(++i)))return false;
            }else if(Character.isLowSurrogate(ch))return false;
        }
        return true;
    }
    RemoteMessage insert(long expected,String text)throws IOException{
        if(expected<0||expected!=snapshot()||!valid(text))throw new IOException("IME field or text unavailable");
        int length=text.codePointCount(0,text.length());
        RemoteMessage msg=RemoteMessage.newBuilder().setRemoteImeBatchEdit(RemoteImeBatchEdit.newBuilder()
            .setImeCounter(ime).setFieldCounter(field)
            .addEditInfo(RemoteEditInfo.newBuilder().setInsert(1).setTextFieldStatus(
                RemoteImeObject.newBuilder().setStart(length).setEnd(length).setValue(text)))).build();
        // One explicit submission per draft. A new draft must use a current snapshot.
        revision++;
        return msg;
    }
}
