package io.github.avers2604.mytv.connect;

import org.junit.Test;
import static org.junit.Assert.*;

public class DashboardLayoutTest {
    @Test public void wideTvUsesTwoColumns() {
        assertTrue(DashboardLayout.wide(960,540));
        assertEquals(2,DashboardLayout.columns(true));
    }
    @Test public void compactOrPortraitUsesSingleColumn() {
        assertFalse(DashboardLayout.wide(719,400));
        assertFalse(DashboardLayout.wide(800,1000));
        assertFalse(DashboardLayout.wide(0,0));
        assertEquals(1,DashboardLayout.columns(false));
    }
}
