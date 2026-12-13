package io.github.avers2604.mytv.connect;
import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;
public class UnifiedTvLinkTest {
    @Test public void exactCertificateOnly(){
        String a="ab".repeat(32),b="cd".repeat(32);
        SavedTv first=SavedTv.of("TV",a),second=SavedTv.of("TV",b);
        assertSame(first,UnifiedTvLink.target(a.toUpperCase(java.util.Locale.ROOT),Arrays.asList(first,second)));
        assertSame(second,UnifiedTvLink.target(b,Arrays.asList(first,second)));
        assertNull(UnifiedTvLink.target("TV",Arrays.asList(first,second)));
        assertNull(UnifiedTvLink.target(a,Arrays.asList(second)));
        assertNull(UnifiedTvLink.canonical("invalid"));
    }
}
