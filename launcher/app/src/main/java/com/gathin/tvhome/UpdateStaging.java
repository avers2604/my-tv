package com.gathin.tvhome;

import java.io.File;
import java.io.IOException;

/** Private cache files for a single verified installer handoff. Never reuse a handed-off URI. */
final class UpdateStaging {
    static final int MAX_PENDING=4;
    static final long RETAIN_MS=24L*60*60*1000;
    private static final String PREFIX="verified-update-";
    private UpdateStaging() {}

    static synchronized File reserve(File directory,long now) throws IOException {
        if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("Cannot create update cache");
        File[] entries=directory.listFiles();
        if (entries==null) throw new IOException("Cannot inspect update cache");
        int retained=0;
        for (File entry:entries) {
            if (!entry.isFile() || !entry.getName().startsWith(PREFIX) || !entry.getName().endsWith(".apk")) continue;
            long modified=entry.lastModified();
            if (modified>0 && now>=modified && now-modified>=RETAIN_MS && entry.delete()) continue;
            retained++;
        }
        // Fail closed rather than replacing an APK that the installer may still read.
        if (retained>=MAX_PENDING) throw new IOException("Too many pending update files");
        return File.createTempFile(PREFIX,".apk",directory);
    }
}
