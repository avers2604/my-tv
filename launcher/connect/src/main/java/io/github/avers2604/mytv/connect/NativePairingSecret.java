package io.github.avers2604.mytv.connect;

import java.math.BigInteger;
import java.security.*;
import java.security.interfaces.RSAPublicKey;

/** Pairing code binds the two RSA keys; it is not the custom Connect numeric PIN. */
final class NativePairingSecret {
    private NativePairingSecret(){}
    static byte[] compute(RSAPublicKey client,RSAPublicKey server,String code)throws GeneralSecurityException{
        if(client==null||server==null)throw new GeneralSecurityException("RSA key required");
        return compute(client.getModulus(),client.getPublicExponent(),server.getModulus(),server.getPublicExponent(),code);
    }
    static byte[] compute(BigInteger cn,BigInteger ce,BigInteger sn,BigInteger se,String code)throws GeneralSecurityException{
        if(code==null||!code.matches("[0-9a-fA-F]{6}"))throw new GeneralSecurityException("Invalid pairing code");
        MessageDigest sha=MessageDigest.getInstance("SHA-256");
        for(BigInteger number:new BigInteger[]{cn,ce,sn,se}){
            if(number==null||number.signum()<=0||number.bitLength()>8192)throw new GeneralSecurityException("Invalid RSA parameter");
            byte[] bytes=number.toByteArray();
            int offset=bytes[0]==0?1:0;
            sha.update(bytes,offset,bytes.length-offset);
        }
        sha.update((byte)Integer.parseInt(code.substring(2,4),16));
        sha.update((byte)Integer.parseInt(code.substring(4,6),16));
        byte[] digest=sha.digest();
        if((digest[0]&255)!=Integer.parseInt(code.substring(0,2),16))throw new GeneralSecurityException("Pairing code mismatch");
        return digest;
    }
}
