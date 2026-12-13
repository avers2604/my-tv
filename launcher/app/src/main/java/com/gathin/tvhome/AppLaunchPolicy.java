package com.gathin.tvhome;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.regex.Pattern;

/** Only the existing market://launch?id=package protocol; never arbitrary intents or extras. */
final class AppLaunchPolicy {
    private static final Pattern PACKAGE=Pattern.compile("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+");
    private AppLaunchPolicy(){}
    static String target(String action,String data){
        if(!"android.intent.action.VIEW".equals(action)||data==null||data.length()>512)return null;
        try{
            URI uri=new URI(data);
            if(!"market".equals(uri.getScheme())||!"launch".equals(uri.getRawAuthority())||
                    uri.getRawFragment()!=null||!(uri.getRawPath()==null||uri.getRawPath().isEmpty()))return null;
            String query=uri.getRawQuery();
            if(query==null||!query.startsWith("id="))return null;
            String pkg=query.substring(3);
            return pkg.length()<=255&&PACKAGE.matcher(pkg).matches()?pkg:null;
        }catch(URISyntaxException e){return null;}
    }
}
