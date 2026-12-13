package io.github.avers2604.mytv.connect;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import io.github.avers2604.mytv.protocol.ConnectWire;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Base64;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

/** One authenticated encrypted grant per verified TV certificate pin. No plaintext fallback. */
final class ConnectGrantVault {
    private static final String ALIAS="mytv_connect_grant_aes_v1";
    private final SharedPreferences prefs;
    ConnectGrantVault(Context c){prefs=c.getSharedPreferences("connect_grant_vault",Context.MODE_PRIVATE);}
    private static String keyName(String pin){
        byte[] bytes=ConnectIdentity.parse(pin);
        if(bytes==null)throw new IllegalArgumentException("Invalid pin");
        return ConnectIdentity.hex(bytes);
    }
    private static synchronized SecretKey key(boolean create)throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(!ks.containsAlias(ALIAS)){
            if(!create)return null;
            KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
            gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build());
            gen.generateKey();
        }
        return (SecretKey)ks.getKey(ALIAS,null);
    }
    boolean has(String pin){try{return prefs.contains(keyName(pin));}catch(Exception e){return false;}}
    boolean save(String pin,String secret){
        if(!ConnectWire.token(secret))return false;
        try{
            String id=keyName(pin);Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE,key(true));cipher.updateAAD(id.getBytes(StandardCharsets.US_ASCII));
            byte[] encrypted=cipher.doFinal(secret.getBytes(StandardCharsets.US_ASCII));
            String record=Base64.getEncoder().encodeToString(cipher.getIV())+"."+Base64.getEncoder().encodeToString(encrypted);
            return prefs.edit().putString(id,record).commit();
        }catch(Exception failure){return false;}
    }
    String read(String pin){
        try{
            String id=keyName(pin),raw=prefs.getString(id,null);
            if(raw==null||raw.length()>180)return null;
            String[] parts=raw.split("\\.",-1);
            if(parts.length!=2)return null;
            byte[] iv=Base64.getDecoder().decode(parts[0]),ct=Base64.getDecoder().decode(parts[1]);
            if(iv.length!=12||ct.length!=59)return null;
            SecretKey secret=key(false);if(secret==null)return null;
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE,secret,new GCMParameterSpec(128,iv));
            cipher.updateAAD(id.getBytes(StandardCharsets.US_ASCII));
            String value=new String(cipher.doFinal(ct),StandardCharsets.US_ASCII);
            return ConnectWire.token(value)?value:null;
        }catch(Exception failure){return null;}
    }
    void forget(String pin){try{prefs.edit().remove(keyName(pin)).commit();}catch(Exception ignored){}}
}
