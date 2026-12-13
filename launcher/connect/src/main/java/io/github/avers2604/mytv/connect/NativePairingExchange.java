package io.github.avers2604.mytv.connect;

import com.google.polo.wire.protobuf.PoloProto;
import com.google.protobuf.ByteString;
import com.google.protobuf.CodedInputStream;
import java.io.*;
import java.security.GeneralSecurityException;
import java.security.interfaces.RSAPublicKey;

/** Ordered native pairing messages on a caller-owned TLS connection. No trust persisted here. */
final class NativePairingExchange {
    private enum Stage { NEW, WAIT_CODE, COMPLETE, FAILED }
    private final InputStream input;
    private final OutputStream output;
    private Stage stage=Stage.NEW;
    NativePairingExchange(InputStream input,OutputStream output){this.input=input;this.output=output;}

    private static PoloProto.OuterMessage.Builder message(){
        return PoloProto.OuterMessage.newBuilder().setProtocolVersion(2).setStatus(PoloProto.OuterMessage.Status.STATUS_OK);
    }
    private void send(PoloProto.OuterMessage.Builder message)throws IOException{
        NativeRemoteFrame.write(output,message.build().toByteArray());
    }
    private PoloProto.OuterMessage read()throws IOException{
        byte[] raw=NativeRemoteFrame.read(input);
        if(raw==null)throw new EOFException("Pairing ended");
        CodedInputStream coded=CodedInputStream.newInstance(raw);
        coded.setRecursionLimit(16);
        PoloProto.OuterMessage result=PoloProto.OuterMessage.parseFrom(coded);
        if(result.getProtocolVersion()!=2||result.getStatus()!=PoloProto.OuterMessage.Status.STATUS_OK)
            throw new IOException("Pairing rejected");
        return result;
    }
    void begin()throws IOException{
        if(stage!=Stage.NEW)throw new IOException("Invalid pairing state");
        stage=Stage.FAILED;
        send(message().setPairingRequest(PoloProto.PairingRequest.newBuilder()
                .setServiceName("atvremote").setClientName("My TV Connect")));
        if(!read().hasPairingRequestAck())throw new IOException("Expected pairing acknowledgement");
        PoloProto.Options.Encoding encoding=PoloProto.Options.Encoding.newBuilder()
                .setType(PoloProto.Options.Encoding.EncodingType.ENCODING_TYPE_HEXADECIMAL).setSymbolLength(6).build();
        send(message().setOptions(PoloProto.Options.newBuilder()
                .setPreferredRole(PoloProto.Options.RoleType.ROLE_TYPE_INPUT).addInputEncodings(encoding)));
        if(!read().hasOptions())throw new IOException("Expected pairing options");
        send(message().setConfiguration(PoloProto.Configuration.newBuilder()
                .setEncoding(encoding).setClientRole(PoloProto.Options.RoleType.ROLE_TYPE_INPUT)));
        if(!read().hasConfigurationAck())throw new IOException("Expected configuration acknowledgement");
        stage=Stage.WAIT_CODE;
    }
    void finish(RSAPublicKey client,RSAPublicKey server,String code)throws IOException,GeneralSecurityException{
        if(stage!=Stage.WAIT_CODE)throw new IOException("Invalid pairing state");
        stage=Stage.FAILED;
        byte[] secret=NativePairingSecret.compute(client,server,code);
        try{
            send(message().setSecret(PoloProto.Secret.newBuilder().setSecret(ByteString.copyFrom(secret))));
            if(!read().hasSecretAck())throw new IOException("Expected secret acknowledgement");
            stage=Stage.COMPLETE;
        }finally{java.util.Arrays.fill(secret,(byte)0);}
    }
    boolean complete(){return stage==Stage.COMPLETE;}
}
