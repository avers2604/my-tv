package com.gathin.tvhome;

import static org.junit.Assert.*;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

public class UpdateStagingTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();
    @Test public void independentInstallerFiles() throws Exception {
        File dir=temp.newFolder();
        long now=System.currentTimeMillis();
        File first=UpdateStaging.reserve(dir,now);
        Files.write(first.toPath(),new byte[]{1,2});
        File second=UpdateStaging.reserve(dir,now);
        Files.write(second.toPath(),new byte[]{3});
        assertNotEquals(first,second);
        assertArrayEquals(new byte[]{1,2},Files.readAllBytes(first.toPath()));
        assertEquals(dir.getCanonicalFile(),second.getCanonicalFile().getParentFile());
    }
    @Test public void capacityDoesNotReplaceRecentFiles() throws Exception {
        File dir=temp.newFolder();
        long now=System.currentTimeMillis();
        for(int i=0;i<UpdateStaging.MAX_PENDING;i++) UpdateStaging.reserve(dir,now);
        try { UpdateStaging.reserve(dir,now); fail("capacity"); }
        catch(IOException expected) { assertEquals(UpdateStaging.MAX_PENDING,dir.list().length); }
    }
    @Test public void onlyExpiredOwnedFilesArePruned() throws Exception {
        File dir=temp.newFolder();
        long now=System.currentTimeMillis();
        File old=UpdateStaging.reserve(dir,now);
        assertTrue(old.setLastModified(now-UpdateStaging.RETAIN_MS-10000));
        File recent=UpdateStaging.reserve(dir,now);
        File unrelated=new File(dir,"unrelated.apk");
        assertTrue(unrelated.createNewFile());
        assertTrue(unrelated.setLastModified(now-UpdateStaging.RETAIN_MS-10000));
        File next=UpdateStaging.reserve(dir,now);
        assertFalse(old.exists()); assertTrue(recent.exists());
        assertTrue(unrelated.exists()); assertTrue(next.exists());
    }
    @Test public void futureTimestampIsNotPruned() throws Exception {
        File dir=temp.newFolder();
        long now=System.currentTimeMillis();
        File future=UpdateStaging.reserve(dir,now);
        assertTrue(future.setLastModified(now+60000));
        UpdateStaging.reserve(dir,now);
        assertTrue(future.exists());
    }
}
