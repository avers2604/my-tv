package com.gathin.tvhome;

import java.io.File;
import java.nio.file.Files;
import java.security.MessageDigest;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class PhotoDomesticAssetsTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    @Test public void acceptsOnlyMatchingLocalFilesWithinBudget() throws Exception {
        File root=temp.newFolder();
        byte[] data={1,2,3};
        File photo=new File(root,"fireplace.webp"),digest=new File(root,"fireplace.webp.sha256");
        Files.write(photo.toPath(),data);
        StringBuilder hash=new StringBuilder();
        for(byte b:MessageDigest.getInstance("SHA-256").digest(data)){
            hash.append(Character.forDigit((b>>>4)&15,16));hash.append(Character.forDigit(b&15,16));
        }
        Files.write(digest.toPath(),(hash+"\n").getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        assertArrayEquals(data,PhotoDomesticAssets.read(root,"fireplace.webp",32));
        assertNull(PhotoDomesticAssets.read(root,"../fireplace.webp",32));
        assertNull(PhotoDomesticAssets.read(root,"fireplace.webp",2));
        Files.write(photo.toPath(),new byte[]{3,2,1});
        assertNull(PhotoDomesticAssets.read(root,"fireplace.webp",32));
        assertTrue(digest.delete());
        assertNull(PhotoDomesticAssets.read(root,"fireplace.webp",32));
    }
}
