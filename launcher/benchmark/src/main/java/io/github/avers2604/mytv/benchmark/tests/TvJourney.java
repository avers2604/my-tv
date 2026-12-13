package io.github.avers2604.mytv.benchmark.tests;

import android.content.Intent;
import androidx.benchmark.macro.MacrobenchmarkScope;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.Until;
import static org.junit.Assert.assertTrue;

/** Explicitly address the isolated package. Never launch the user's installed default Home. */
final class TvJourney {
    static final String PACKAGE="io.github.avers2604.mytv.benchmark";
    private TvJourney(){}
    static UiDevice device(){
        return UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
    }
    static boolean generation(){
        return "true".equals(InstrumentationRegistry.getArguments().getString("mytv.profileGeneration"));
    }
    static void launch(MacrobenchmarkScope scope){
        Intent intent=new Intent(Intent.ACTION_MAIN)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .setClassName(PACKAGE,"com.gathin.tvhome.MainActivity");
        scope.startActivityAndWait(intent);
        assertTrue("Isolated Home did not appear",device().wait(Until.hasObject(By.pkg(PACKAGE).depth(0)),5000));
    }
    static void navigate(){
        UiDevice d=device();
        for(int i=0;i<4;i++){d.pressDPadRight();d.pressDPadLeft();}
        for(int i=0;i<2;i++){d.pressDPadDown();d.pressDPadUp();}
        assertTrue("Navigation left isolated Home",d.hasObject(By.pkg(PACKAGE).depth(0)));
    }
}
