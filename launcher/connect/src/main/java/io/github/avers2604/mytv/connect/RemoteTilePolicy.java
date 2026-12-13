package io.github.avers2604.mytv.connect;

/** A configured tile never silently switches to another TV after pairing changes. */
final class RemoteTilePolicy {
    private RemoteTilePolicy(){}
    static RemoteWidgetTarget verified(String record,java.util.function.Function<String,String> currentPin){
        RemoteWidgetTarget target=RemoteWidgetTarget.decode(record);
        if(target==null||currentPin==null)return null;
        return target.matches(target.nonce,currentPin.apply(target.address))?target:null;
    }
}
