package io.github.avers2604.mytv.connect;
import org.junit.Test;
import static org.junit.Assert.*;
import java.io.IOException;
import remote.Remotemessage.*;

public class NativeImeStateTest {
    private static RemoteMessage field(int ime,int field){
        return RemoteMessage.newBuilder().setRemoteImeKeyInject(RemoteImeKeyInject.newBuilder()
            .setAppInfo(RemoteAppInfo.newBuilder().setCounter(ime))
            .setTextFieldStatus(RemoteTextFieldStatus.newBuilder().setCounterField(field).setValue("ignored"))).build();
    }
    @Test public void russianTextUsesObservedCounters()throws Exception{
        NativeImeState s=new NativeImeState();
        assertEquals(-1,s.snapshot());s.receive(field(12,34));
        long ticket=s.snapshot();
        RemoteImeBatchEdit b=s.insert(ticket,"Привет, мир!").getRemoteImeBatchEdit();
        assertEquals(12,b.getImeCounter());assertEquals(34,b.getFieldCounter());
        assertEquals(1,b.getEditInfo(0).getInsert());
        assertEquals("Привет, мир!",b.getEditInfo(0).getTextFieldStatus().getValue());
        assertEquals(12,b.getEditInfo(0).getTextFieldStatus().getEnd());
        try{s.insert(ticket,"Повтор");fail();}catch(IOException expected){}
    }
    @Test public void rejectsStaleFieldAndInvalidText()throws Exception{
        NativeImeState s=new NativeImeState();s.receive(field(1,2));long old=s.snapshot();
        s.receive(field(1,3));
        try{s.insert(old,"test");fail();}catch(IOException expected){}
        s.reset();assertEquals(-1,s.snapshot());
        assertFalse(NativeImeState.valid(""));assertFalse(NativeImeState.valid("a\nb"));
        assertFalse(NativeImeState.valid("x".repeat(513)));assertFalse(NativeImeState.valid("\uD800"));
        assertTrue(NativeImeState.valid("Трамвай 🚋"));
    }
    @Test public void batchCannotCreateUnsolicitedField(){
        NativeImeState s=new NativeImeState();
        s.receive(RemoteMessage.newBuilder().setRemoteImeBatchEdit(RemoteImeBatchEdit.newBuilder()
            .setImeCounter(9).setFieldCounter(8)).build());
        assertEquals(-1,s.snapshot());
        s.receive(field(0,0));
        s.receive(RemoteMessage.newBuilder().setRemoteImeBatchEdit(RemoteImeBatchEdit.newBuilder()
            .setImeCounter(9).setFieldCounter(8)).build());
        assertTrue(s.snapshot()>=0);
    }
    @Test public void protocolRequiresNegotiatedIme()throws Exception{
        NativeRemoteProtocol p=new NativeRemoteProtocol();
        p.handle(RemoteMessage.newBuilder().setRemoteConfigure(RemoteConfigure.newBuilder().setCode1(3)).build());
        p.handle(RemoteMessage.newBuilder().setRemoteStart(RemoteStart.newBuilder().setStarted(true)).build());
        p.handle(field(1,2));assertEquals(-1,p.imeSnapshot());
        p.handle(RemoteMessage.newBuilder().setRemoteConfigure(RemoteConfigure.newBuilder().setCode1(7)).build());
        p.handle(RemoteMessage.newBuilder().setRemoteStart(RemoteStart.newBuilder().setStarted(true)).build());
        p.handle(field(1,2));assertTrue(p.imeSnapshot()>=0);
        p.key(RemoteKeyCode.KEYCODE_BACK);assertEquals(-1,p.imeSnapshot());
    }
}
