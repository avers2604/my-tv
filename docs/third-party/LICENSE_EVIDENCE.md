# SEC-07 — upstream license evidence for missing direct POM declarations

Source reports: CI #109 TV artifact 16697352939, CI #107 Connect artifact 16697139039.
Five distinct Maven coordinates have no direct license declaration (ZXing shared across modules). Source licenses below are evidence, not proof of exact published binary contents or full distribution compliance.

| Coordinate | License evidence | Status |
|---|---|---|
| com.google.guava:guava:33.7.2-android | Apache-2.0; upstream v33.7.2 LICENSE (blob d645695673349e3947e8e5ae42332d0ac3164cd7) and parent pom.xml (baa92dfef921a0f3ba0a7fb79391c15a6bca147e) | upstream source confirmed; Android binary notices pending |
| com.google.guava:failureaccess:1.0.3 | Apache-2.0 indicated by Guava upstream LICENSE and Apache Maven dependency report; module POM references guava-parent 33.4.0-android | parent version and binary notices pending |
| com.google.guava:listenablefuture:9999.0-empty-to-avoid-conflict-with-guava | Apache-2.0 indicated by Apache Maven dependency report; empty conflict-avoidance artifact | exact upstream publication and binary inspection pending |
| com.google.zxing:core:3.5.4 | Apache-2.0; exact tag zxing-3.5.4 LICENSE (510991edab065c65cbbad6a78355f230542348dc), parent POM d4b25acb0e15a47a496e501c9c9e9a72a1951d82 | upstream source confirmed; binary notices pending |
| com.google.protobuf:protobuf-javalite:4.34.1 | BSD-3-Clause; upstream v34.1 LICENSE (19b305b00060a774a9180fb916c14b49edb2008f), java/pom.xml f02de655f9a30f1803bbed3cf0c9885a061f48da | upstream source confirmed; Maven publication and binary notices pending |

References:
- https://github.com/google/guava/blob/v33.7.2/LICENSE
- https://github.com/google/guava/blob/v33.7.2/pom.xml
- https://github.com/google/guava/blob/v33.7.2/futures/failureaccess/pom.xml
- https://maven.apache.org/shared/maven-shared-jar/dependencies.html
- https://github.com/zxing/zxing/blob/zxing-3.5.4/LICENSE
- https://github.com/zxing/zxing/blob/zxing-3.5.4/pom.xml
- https://github.com/protocolbuffers/protobuf/blob/v34.1/LICENSE
- https://github.com/protocolbuffers/protobuf/blob/v34.1/java/pom.xml

Apache-2.0: retain applicable license, copyright and NOTICE material; BSD-3-Clause: retain applicable copyright, conditions and disclaimer in distribution. Verify actual binary license/notice files, upstream exact parent metadata, existing bundled notices, and obligations for remaining POM-declared dependencies. No final legal approval; do not infer missing notices or declare all licenses cleared. No APK assembled.
