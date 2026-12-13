package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class AppLaunchPolicyTest {
    private static final String VIEW="android.intent.action.VIEW";
    @Test public void acceptsExistingRemoteProtocol(){
        assertEquals("ru.rutube.app.tv",AppLaunchPolicy.target(VIEW,"market://launch?id=ru.rutube.app.tv"));
        assertEquals("com.example_A.App2",AppLaunchPolicy.target(VIEW,"market://launch?id=com.example_A.App2"));
    }
    @Test public void rejectsWrongActionAndUri(){
        assertNull(AppLaunchPolicy.target(null,"market://launch?id=com.example.app"));
        assertNull(AppLaunchPolicy.target("android.intent.action.MAIN","market://launch?id=com.example.app"));
        for(String url:new String[]{"https://launch?id=com.example.app","market://other?id=com.example.app",
            "market://user@launch?id=com.example.app","market://launch:80?id=com.example.app",
            "market://launch/path?id=com.example.app","market://launch?id=com.example.app#fragment",
            "market:launch?id=com.example.app","market://launch?id=com.example.app&id=com.other.app",
            "market://launch?id=com%2eexample.app","market://launch?id=../app","market://launch?id=single",
            "market://launch?id=com..app","market://launch?id=","market://launch"})
            assertNull(url,AppLaunchPolicy.target(VIEW,url));
    }
}
