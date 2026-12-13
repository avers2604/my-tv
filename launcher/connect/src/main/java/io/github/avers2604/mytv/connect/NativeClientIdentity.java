package io.github.avers2604.mytv.connect;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.security.*;
import java.security.cert.X509Certificate;
import java.security.interfaces.RSAPublicKey;
import java.net.Socket;
import javax.net.ssl.*;
import javax.security.auth.x500.X500Principal;
import java.util.Date;

/** Native Remote v2 has its own RSA client identity; never reuse the custom Connect grant. */
final class NativeClientIdentity {
    private static final String ALIAS="mytv_native_remote_rsa_v1";
    final X509Certificate certificate;
    final X509KeyManager manager;
    private NativeClientIdentity(X509Certificate certificate,X509KeyManager manager){
        this.certificate=certificate;this.manager=manager;
    }
    static synchronized NativeClientIdentity load()throws Exception{
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);
        if(!store.containsAlias(ALIAS)){
            KeyPairGenerator generator=KeyPairGenerator.getInstance("RSA","AndroidKeyStore");
            long now=System.currentTimeMillis();
            generator.initialize(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_SIGN)
                .setKeySize(2048)
                .setDigests(KeyProperties.DIGEST_NONE,KeyProperties.DIGEST_SHA256,
                    KeyProperties.DIGEST_SHA384,KeyProperties.DIGEST_SHA512)
                .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1,KeyProperties.SIGNATURE_PADDING_RSA_PSS)
                .setCertificateSubject(new X500Principal("CN=My TV Connect"))
                .setCertificateNotBefore(new Date(now-86400000L))
                .setCertificateNotAfter(new Date(now+10L*365*86400000L))
                .build());
            generator.generateKeyPair();
        }
        PrivateKey key=(PrivateKey)store.getKey(ALIAS,null);
        X509Certificate cert=(X509Certificate)store.getCertificate(ALIAS);
        if(key==null||cert==null||!(cert.getPublicKey() instanceof RSAPublicKey))throw new GeneralSecurityException("Missing RSA identity");
        cert.checkValidity();cert.verify(cert.getPublicKey());
        X509KeyManager manager=new X509KeyManager(){
            public String[] getClientAliases(String type,Principal[] issuers){return "RSA".equals(type)?new String[]{ALIAS}:null;}
            public String chooseClientAlias(String[] types,Principal[] issuers,Socket socket){
                if(types!=null)for(String type:types)if("RSA".equals(type))return ALIAS;
                return null;
            }
            public String[] getServerAliases(String type,Principal[] issuers){return null;}
            public String chooseServerAlias(String type,Principal[] issuers,Socket socket){return null;}
            public X509Certificate[] getCertificateChain(String alias){return ALIAS.equals(alias)?new X509Certificate[]{cert}:null;}
            public PrivateKey getPrivateKey(String alias){return ALIAS.equals(alias)?key:null;}
        };
        return new NativeClientIdentity(cert,manager);
    }
}
