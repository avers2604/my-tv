package com.gathin.tvhome;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import static org.junit.Assert.*;

public class RemoteLayoutTest {
    @Test public void physicalRowsFollowTheOwnerRemote() {
        assertArrayEquals(new String[]{"IVI", "TCL Channel", "Okko", "Кинопоиск", "Guard", "Media"},
                RemoteBinding.PHYSICAL);
    }
    @Test public void existingNamedBindingIsFoundWithoutGuessingCodes() {
        RemoteBinding b = new RemoteBinding(183, 398, TvAction.SOUND.id, null, "Guard");
        assertEquals(1, RemoteLayout.count(Collections.singletonList(b), "Guard"));
        assertSame(b, RemoteLayout.unique(Collections.singletonList(b), "Guard"));
        assertNull(RemoteLayout.unique(Collections.singletonList(b), "Media"));
    }
    @Test public void ambiguousPhysicalNamesDoNotSelectAnArbitraryBinding() {
        RemoteBinding first = new RemoteBinding(183, 398, TvAction.SOUND.id, null, "Media");
        RemoteBinding second = new RemoteBinding(184, 399, TvAction.PICTURE.id, null, "Media");
        assertEquals(2, RemoteLayout.count(Arrays.asList(first, second), "Media"));
        assertNull(RemoteLayout.unique(Arrays.asList(first, second), "Media"));
        assertEquals(0, RemoteLayout.count(Arrays.asList(first, second), "IVI"));
    }
}
