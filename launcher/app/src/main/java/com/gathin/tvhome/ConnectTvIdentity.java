package com.gathin.tvhome;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.security.*;
import java.security.cert.X509Certificate;
import java.security.spec.ECGenParameterSpec;
import java.net.Socket;
import javax.net.ssl.*;
import javax.security.auth.x500.X500Principal;
import java.util.Date;
import java.util.Locale;

final class ConnectTvIdentity {
    private static final String ALIAS = "mytv_connect_tls_v1";
    final SSLContext tls;
    final String fingerprint;
    private ConnectTvIdentity(SSLContext tls,String fingerprint) {
        this.tls=tls; this.fingerprint=fingerprint;
    }
    static synchronized ConnectTvIdentity load() throws Exception {
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (!store.containsAlias(ALIAS)) {
            KeyPairGenerator generator=KeyPairGenerator.getInstance("EC","AndroidKeyStore");
            generator.initialize(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_SIGN)
                .setAlgorithmParameterSpec(new ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_NONE,KeyProperties.DIGEST_SHA256,
                    KeyProperties.DIGEST_SHA384,KeyProperties.DIGEST_SHA512)
                .setCertificateSubject(new X500Principal("CN=My TV Connect"))
                .setCertificateNotBefore(new Date(System.currentTimeMillis()-86400000L))
                .setCertificateNotAfter(new Date(System.currentTimeMillis()+10L*365*86400000L))
                .build());
            generator.generateKeyPair();
        }
        PrivateKey key=(PrivateKey)store.getKey(ALIAS,null);
        X509Certificate cert=(X509Certificate)store.getCertificate(ALIAS);
        if(key==null||cert==null) throw new GeneralSecurityException("Missing identity");
        cert.checkValidity(); cert.verify(cert.getPublicKey());
        X509KeyManager manager=new X509KeyManager() {
            public String[] getClientAliases(String t,Principal[] i){return null;}
            public String chooseClientAlias(String[] t,Principal[] i,Socket s){return null;}
            public String[] getServerAliases(String t,Principal[] i){return t!=null&&t.startsWith("EC")?new String[]{ALIAS}:null;}
            public String chooseServerAlias(String t,Principal[] i,Socket s){return getServerAliases(t,i)==null?null:ALIAS;}
            public X509Certificate[] getCertificateChain(String a){return ALIAS.equals(a)?new X509Certificate[]{cert}:null;}
            public PrivateKey getPrivateKey(String a){return ALIAS.equals(a)?key:null;}
        };
        SSLContext tls=SSLContext.getInstance("TLS");
        tls.init(new KeyManager[]{manager},null,null);
        StringBuilder pin=new StringBuilder(64);
        for(byte b:MessageDigest.getInstance("SHA-256").digest(cert.getEncoded()))
            pin.append(String.format(Locale.ROOT,"%02x",b&255));
        return new ConnectTvIdentity(tls,pin.toString());
    }
}
