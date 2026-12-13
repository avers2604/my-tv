package com.gathin.tvhome;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import static org.junit.Assert.*;

public class RemoteProfileStoreTest {
    @Test public void existingSettingsRemainThePrimaryProfile() {
        assertEquals("remote_editor_bindings_v1", RemoteProfileStore.key(0));
        assertEquals(RemoteProfileStore.key(0), RemoteProfileStore.key(-1));
        assertEquals(RemoteProfileStore.key(0), RemoteProfileStore.key(3));
        assertNotEquals(RemoteProfileStore.key(0), RemoteProfileStore.key(1));
        assertNotEquals(RemoteProfileStore.key(1), RemoteProfileStore.key(2));
        assertNotEquals(RemoteProfileStore.key(2), RemoteProfileStore.backupKey(2));
    }

    @Test public void snapshotRetainsAllGestureAndContextAssignments() {
        RemoteBinding b = new RemoteBinding(183, 398, TvAction.PICTURE.id, TvAction.MUTE.id, "IVI",
                TvAction.SOUND.id, "app:com.example.video", TvAction.SOUND.id, TvAction.PICTURE.id);
        Set<String> copy = RemoteProfileStore.validated(Collections.singleton(b.encode()));
        assertNotNull(copy);
        RemoteBinding restored = RemoteBinding.decode(copy.iterator().next());
        assertEquals(b.encode(), restored.encode());
    }

    @Test public void invalidAndDuplicatePhysicalCodesRejectWholeSnapshot() {
        RemoteBinding first = new RemoteBinding(183, 398, TvAction.SOUND.id, null);
        RemoteBinding second = new RemoteBinding(183, 398, TvAction.PICTURE.id, null);
        assertNull(RemoteProfileStore.validated(new LinkedHashSet<>(Arrays.asList(first.encode(), second.encode()))));
        assertNull(RemoteProfileStore.validated(Collections.singleton("bad")));
        assertNotNull(RemoteProfileStore.validated(Collections.emptySet()));
    }

    @Test public void oversizedSnapshotsAreRejected() {
        Set<String> values = new LinkedHashSet<>();
        for (int i = 0; i < 17; i++)
            values.add(new RemoteBinding(183, i, TvAction.PICTURE.id, null).encode());
        assertNull(RemoteProfileStore.validated(values));
    }
}
