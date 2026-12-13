package io.github.avers2604.mytv.benchmark.tests;

import androidx.benchmark.macro.BaselineProfileMode;
import androidx.benchmark.macro.CompilationMode;
import androidx.benchmark.macro.FrameTimingMetric;
import androidx.benchmark.macro.StartupMode;
import androidx.benchmark.macro.StartupTimingMetric;
import androidx.benchmark.macro.junit4.MacrobenchmarkRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.Collections;
import kotlin.Unit;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assume.assumeFalse;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public class HomeBenchmark {
    @Rule public final MacrobenchmarkRule rule=new MacrobenchmarkRule();

    @Test public void coldWithoutProfile(){
        assumeFalse(TvJourney.generation());
        cold(new CompilationMode.None());
    }
    @Test public void coldWithRequiredProfile(){
        assumeFalse(TvJourney.generation());
        assumeTrue("Requires real generated profile in target APK",
            "true".equals(InstrumentationRegistry.getArguments().getString("mytv.compareProfile")));
        cold(new CompilationMode.Partial(BaselineProfileMode.Require,0));
    }
    private void cold(CompilationMode mode){
        rule.measureRepeated(TvJourney.PACKAGE,Collections.singletonList(new StartupTimingMetric()),
            mode,StartupMode.COLD,5,
            scope->Unit.INSTANCE,
            scope->{TvJourney.launch(scope);return Unit.INSTANCE;});
    }
    @Test public void dpadNavigation(){
        assumeFalse(TvJourney.generation());
        rule.measureRepeated(TvJourney.PACKAGE,Collections.singletonList(new FrameTimingMetric()),
            new CompilationMode.None(),null,5,
            scope->{TvJourney.launch(scope);return Unit.INSTANCE;},
            scope->{TvJourney.navigate();return Unit.INSTANCE;});
    }
}
