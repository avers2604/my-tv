package io.github.avers2604.mytv.connect;

import io.github.avers2604.mytv.protocol.ConnectDiscoveryId;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class SavedTvTest {
    private final String pin = "ab".repeat(32);
    @Test public void onlyNameAndCanonicalPinAreStored() {
        SavedTv tv = SavedTv.of("Living room", pin.toUpperCase(Locale.ROOT));
        assertNotNull(tv);
        assertEquals(pin, tv.pin);
        assertEquals(pin + "|Living room", tv.encode());
        assertEquals(tv.name, SavedTv.decode(tv.encode()).name);
        assertNull(SavedTv.of("x|token", pin));
        assertNull(SavedTv.of("x\ny", pin));
        assertNull(SavedTv.of("TV", "bad"));
    }
    @Test public void discoveryHintStableButNotIdentity() {
        SavedTv tv = SavedTv.of("TV", pin);
        String label = ConnectDiscoveryId.serviceName(pin);
        assertTrue(tv.matches(label));
        assertTrue(tv.matches(label+" (2)"));
        assertFalse(tv.matches(label+" fake"));
        assertFalse(tv.matches(ConnectDiscoveryId.serviceName("cd".repeat(32))));
        assertFalse(tv.matches(null));
    }
    @Test public void renameDoesNotDuplicateAndForgetOnlySelected() {
        SavedTv first = SavedTv.of("A", pin);
        SavedTv second = SavedTv.of("B", "cd".repeat(32));
        List<SavedTv> all = Arrays.asList(first, second);
        Set<String> updated = SavedTv.save(all, SavedTv.of("New A", pin));
        assertEquals(2,updated.size());
        assertEquals(2,SavedTv.read(updated).size());
        assertEquals(Collections.singleton(second.encode()),SavedTv.forget(all,pin));
    }
    @Test public void boundedAndMalformedRecords() {
        List<SavedTv> list = new ArrayList<>();
        for (int i=0;i<8;i++) list.add(SavedTv.of("TV "+i,String.format(Locale.ROOT,"%064x",i)));
        assertNull(SavedTv.save(list,SavedTv.of("New",pin)));
        assertNotNull(SavedTv.save(list,SavedTv.of("Rename",list.get(0).pin)));
        assertTrue(SavedTv.read(Collections.singleton("bad")).isEmpty());
    }
}
