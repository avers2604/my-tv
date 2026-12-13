package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.net.URI;

public class DiskUpdatesTest {
    @Test
    public void normalizesPublicFolderLinksAndRejectsOtherDestinations() {
        assertEquals("https://disk.yandex.ru/d/folder_123",
                DiskUpdates.folderLink(" https://disk.yandex.ru/d/folder_123/?utm_source=share#page "));
        assertEquals("https://yadi.sk/d/folder-123", DiskUpdates.folderLink("https://yadi.sk/d/folder-123"));
        assertNull(DiskUpdates.folderLink("https://disk.yandex.ru/i/file"));
        assertNull(DiskUpdates.folderLink("https://disk.yandex.ru.example.org/d/folder"));
        assertNull(DiskUpdates.folderLink("https://disk.yandex.ru@local.test/d/folder"));
        assertNull(DiskUpdates.folderLink("http://disk.yandex.ru/d/folder"));
    }

    @Test
    public void restrictsDownloadRedirectsToHttpsDiskHosts() {
        assertTrue(DiskUpdates.downloadAddress(URI.create("https://downloader.disk.yandex.ru/disk/key")));
        assertTrue(DiskUpdates.downloadAddress(URI.create("https://s1.storage.yandex.net/disk/key")));
        assertFalse(DiskUpdates.downloadAddress(URI.create("https://downloader.disk.yandex.ru.invalid/disk/key")));
        assertFalse(DiskUpdates.downloadAddress(URI.create("https://downloader.disk.yandex.ru:444/disk/key")));
        assertFalse(DiskUpdates.downloadAddress(URI.create("http://downloader.disk.yandex.ru/disk/key")));
    }

    @Test
    public void selectsVersionsNumericallyAndIgnoresUnrelatedFiles() {
        assertTrue(DiskUpdates.compareVersions("4.10", "4.9") > 0);
        assertEquals(0, DiskUpdates.compareVersions("4.3.0", "4.3"));
        assertTrue(DiskUpdates.compareVersions("5.0", "4.99.9") > 0);
        assertNotNull(DiskUpdates.Release.from("file", "my-tv-4.3.apk", 700_000, ""));
        assertNull(DiskUpdates.Release.from("dir", "my-tv-4.3.apk", 700_000, ""));
        assertNull(DiskUpdates.Release.from("file", "../my-tv-4.3.apk", 700_000, ""));
        assertNull(DiskUpdates.Release.from("file", "my-tv-launcher.apk", 700_000, ""));
        assertNull(DiskUpdates.Release.from("file", "my-tv-4.3.apk", 50_000_000, ""));
        assertNull(DiskUpdates.Release.from("file", "my-tv-4.3.apk", 700_000, "invalid"));
    }

    @Test
    public void listsStandaloneApksWithoutTheLauncherVersionAndSizeRestrictions() {
        assertNotNull(DiskUpdates.ApkFile.from("file", "Приложение для ТВ.APK", 50_000_000, ""));
        assertNull(DiskUpdates.ApkFile.from("dir", "folder.apk", 700_000, ""));
        assertNull(DiskUpdates.ApkFile.from("file", "../app.apk", 700_000, ""));
        assertNull(DiskUpdates.ApkFile.from("file", "app.apks", 700_000, ""));
        assertNull(DiskUpdates.ApkFile.from("file", "app.apk", 0, ""));
    }
}
