package io.github.avers2604.mytv.connect;

import java.security.*;
import java.security.cert.*;
import java.security.interfaces.RSAPublicKey;
import javax.net.ssl.X509TrustManager;

/** Only for an explicit new pairing, or a connection pinned to a previously paired leaf. */
final class NativePairingTrust implements X509TrustManager {
    private final String expected;
    private X509Certificate candidate;
    NativePairingTrust(String expected){
        if(expected!=null&&ConnectIdentity.parse(expected)==null)throw new IllegalArgumentException("Invalid pin");
        this.expected=expected;
    }
    public void checkClientTrusted(X509Certificate[] chain,String auth)throws CertificateException{
        throw new CertificateException("Client trust unsupported");
    }
    public synchronized void checkServerTrusted(X509Certificate[] chain,String auth)throws CertificateException{
        if(chain==null||chain.length<1||chain.length>4||chain[0]==null)throw new CertificateException("Invalid chain");
        X509Certificate leaf=chain[0];
        leaf.checkValidity();
        if(!(leaf.getPublicKey() instanceof RSAPublicKey))throw new CertificateException("RSA required");
        int bits=((RSAPublicKey)leaf.getPublicKey()).getModulus().bitLength();
        if(bits<2048||bits>8192)throw new CertificateException("Unsupported RSA size");
        if(expected!=null&&!ConnectIdentity.matches(expected,leaf.getEncoded()))throw new CertificateException("Pin mismatch");
        if(candidate!=null&&!MessageDigest.isEqual(candidate.getEncoded(),leaf.getEncoded()))throw new CertificateException("Peer changed");
        candidate=leaf;
    }
    public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
    synchronized X509Certificate candidate()throws CertificateException{
        if(candidate==null)throw new CertificateException("No peer certificate");
        return candidate;
    }
    static String fingerprint(X509Certificate cert)throws GeneralSecurityException{
        return ConnectIdentity.hex(MessageDigest.getInstance("SHA-256").digest(cert.getEncoded()));
    }
}
