package io.github.avers2604.mytv.connect;

import org.junit.Test;
import static org.junit.Assert.*;

public class HidRemoteReportsTest {
    @Test public void keyboardAndConsumerReportBytes(){
        assertArrayEquals(new byte[]{0,0,0x52,0,0,0,0,0},HidRemoteReports.Key.UP.press());
        assertArrayEquals(new byte[]{0,0,0x28,0,0,0,0,0},HidRemoteReports.Key.OK.press());
        assertArrayEquals(new byte[]{0x24,0x02},HidRemoteReports.Key.BACK.press());
        assertArrayEquals(new byte[]{(byte)0xe9,0},HidRemoteReports.Key.VOL_UP.press());
        assertArrayEquals(new byte[8],HidRemoteReports.neutral(1));
        assertArrayEquals(new byte[2],HidRemoteReports.neutral(2));
        assertNull(HidRemoteReports.neutral(3));
    }
    @Test public void reportsAreFreshAndBounded(){
        for(HidRemoteReports.Key key:HidRemoteReports.Key.values()){
            byte[] first=key.press();first[0]=99;
            assertEquals(key.id==1?8:2,key.press().length);
            assertNotEquals(99,key.press()[0]);
        }
        byte[] d=HidRemoteReports.descriptor();d[0]=0;
        assertEquals(5,HidRemoteReports.descriptor()[0]);
    }
}
