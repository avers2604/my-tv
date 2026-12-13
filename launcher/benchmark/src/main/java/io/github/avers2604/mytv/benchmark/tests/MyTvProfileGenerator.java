package io.github.avers2604.mytv.benchmark.tests;

import android.os.Build;
import androidx.benchmark.macro.junit4.BaselineProfileRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import kotlin.Unit;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assume.assumeTrue;

/** Unobfuscated profile collection, separated from measured/minified runs. */
@RunWith(AndroidJUnit4.class)
public class MyTvProfileGenerator {
    @Rule public final BaselineProfileRule rule=new BaselineProfileRule();

    private void eligible(){
        assumeTrue("Explicit generation build required",TvJourney.generation());
        // Conservative initial toolchain: collect without root on API 33/34.
        assumeTrue("Use Android 13/14 for first generation",Build.VERSION.SDK_INT>=33&&Build.VERSION.SDK_INT<=34);
    }
    @Test public void startup(){
        eligible();
        rule.collect(TvJourney.PACKAGE,8,3,"mytv-startup",true,true,
            line->true,scope->{TvJourney.launch(scope);return Unit.INSTANCE;});
    }
    @Test public void navigation(){
        eligible();
        rule.collect(TvJourney.PACKAGE,8,3,"mytv-dpad",false,true,
            line->true,scope->{TvJourney.launch(scope);TvJourney.navigate();return Unit.INSTANCE;});
    }
}
