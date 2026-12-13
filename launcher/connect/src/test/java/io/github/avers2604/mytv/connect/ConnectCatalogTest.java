package io.github.avers2604.mytv.connect;

import io.github.avers2604.mytv.protocol.*;
import java.io.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class ConnectCatalogTest {
    private final String token="A".repeat(43);
    @Test public void acceptsOnlyBoundedSnapshotIndex(){
        assertEquals(-1,ConnectCatalog.request("CAT 1 "+token).index);
        assertEquals(63,ConnectCatalog.request("OPEN 2 "+token+" 63").index);
        for(String bad:new String[]{"OPEN 2 "+token+" 64","OPEN 2 "+token+" -1",
            "OPEN 2 "+token+" com.vk.tv","CAT 0 "+token,"CAT 1 bad","CAT 1 "+token+" extra"})
            assertNull(ConnectCatalog.request(bad));
        assertNull(ConnectWire.command("CAT 1 "+token));
    }
    @Test public void boundedUtf8RoundTrip()throws Exception{
        List<ConnectCatalog.Entry> source=Arrays.asList(ConnectCatalog.Entry.of("com.vk.tv","VK Видео"));
        ByteArrayOutputStream out=new ByteArrayOutputStream();ConnectCatalog.write(out,source);
        ByteArrayInputStream in=new ByteArrayInputStream(out.toByteArray());
        assertEquals("CATALOG",ConnectWire.read(in));
        List<ConnectCatalog.Entry> result=ConnectCatalog.read(in);
        assertEquals("VK Видео",result.get(0).label);assertEquals("com.vk.tv",result.get(0).pkg);
        assertEquals(-1,in.read());
        assertNull(ConnectCatalog.Entry.of("intent://x","App"));
        assertNull(ConnectCatalog.Entry.of("com.test.app","Bad\nname"));
    }
    @Test public void rejectsOversizeAndTruncatedFields()throws Exception{
        for(byte[] malformed:new byte[][]{{65},{1,1,0},{1,0,2,65},{1,0,1,(byte)255}}){
            try{ConnectCatalog.read(new ByteArrayInputStream(malformed));fail();}
            catch(IOException expected){}
        }
    }
}
