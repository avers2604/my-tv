# My TV — карта применения Rust
Решение владельца от 13.12.2026: зафиксировать области применения Rust. Это план реализации и проверки, а не утверждение, что нативный код уже нужен во всех перечисленных местах.

## Архитектурная граница
Android 11+ (API 30), Java/XML до фактической приёмки на ТВ, Kotlin/XML только на заключительном этапе FINAL-KOTLIN. Rust — отдельное опциональное вычислительное ядро с узким JNI API; не замена Android UI, Canvas, AGSL, OpenGL ES или системных интерфейсов. Нативное ядро сохраняется при заключительном переносе Java на Kotlin. Никакого отдельного сервера, root, нового фонового процесса или обязательной смены движка.

## Матрица применимости

| ID | Область | Что поручить Rust | Базовая альтернатива | Приоритет |
|---|---|---|---|---|
| RUST-01 | Ambient / природные эффекты | Пакетное вычисление полей процедурного шума, карт высот, параметров облаков, тумана, огня, волн и каустик; ограниченное количество отсчётов, переиспользуемые буферы | FastNoise Lite Java, GLSL/AGSL; GPU вычисляет пиксели | P1 эксперимент |
| RUST-02 | Ambient / геометрия | Пакетная генерация сеток, вершин, нормалей, координат частиц и траекторий для сложных сцен, предварительная генерация статических слоёв | Java массивы, android.opengl.Matrix, GPU shaders | P2 при выявленном CPU bottleneck |
| RUST-03 | Изображения и локальные фото | Пакетная обработка уже доступных приложению изображений: resize/crop, цветовой анализ, подготовка миниатюр и кеша; не декодировать каждую картинку через JNI по умолчанию | ImageDecoder, BitmapFactory, Glide, Palette, ExifInterface | P1 эксперимент после async Java pipeline |
| RUST-04 | Большие локальные коллекции | Пакетная индексация метаданных, хеширование файлов, поиск дубликатов, ограниченный fuzzy-поиск в реально больших коллекциях | Java, Android ICU, SQLite/Room при необходимости | P2 только при измеренной проблеме |
| RUST-05 | Математика и анализ | Пакетная обработка крупных массивов статистики кадров/бенчмарков, если обычный Java расчёт не справляется | Существующие AmbientFrameStats и Java | P3; текущие 600 измерений не требуют Rust |

### Где Rust не нужен
- MainActivity, Activity/View/XML, RecyclerView, D-pad, accessibility, фокус, настройки, Clock/Dream, Android lifecycle.
- HDMI, CEC, ARC, аудиомаршруты, VPN Guard, системные Intent, питание и сон. Rust не открывает привилегированные API.
- Connect/QR/NSD/TLS, сетевые протоколы и Android Keystore: текущая Java-реализация и стандартные криптографические библиотеки остаются основной платформой; не писать свою криптографию, VPN или локальный сервер заново.
- GPU-шейдеры на GLSL/AGSL; Rust может готовить данные, но не заменяет выполнение на GPU.
- Камеры, RTSP/ONVIF, Media3, собственный DSP или обработка сторонних HDMI/Android видеопотоков: не входят в Rust-план My TV; новые функции камер в отдельном проектном обсуждении.
- Мелкие списки приложений, JSON настроек, часы, простые синусоидальные эффекты, расчёт FPS, операции с SharedPreferences: Java/Kotlin достаточно, если не доказано обратное.

## Предлагаемое устройство
Android UI / Java (позже Kotlin) -> Java-compatible NativeCompute facade -> узкий JNI -> Rust cdylib; отдельный GL/Canvas renderer. Доступность проверять при явном использовании; при отсутствии ABI, несовместимости, ошибке загрузки/вычисления — Java fallback. Не загружать библиотеку на cold-start без потребности. Не пересекать JNI для каждой частицы, вершины, точки или пикселя. Один пакетный вызов, bounded primitive arrays / direct buffers; проверять размер, stride, переполнение, диапазон, жизненный цикл буфера. Не хранить Activity/Canvas/Bitmap в Rust, не удерживать raw pointer после завершения вызова, не выполнять I/O/декодирование на UI thread. Rust panic не должен пересекать FFI; native fatal errors не гарантированно перехватываются, поэтому эксперимент изолирован и отключаем.

## Библиотеки / инструменты (кандидаты, без пина до проверки)
- rust toolchain + Cargo.lock, cargo-ndk, Android NDK, crate jni; minimal cdylib with Java wrapper.
- noise или FastNoise Lite (проверить Rust реализацию и лицензию, выбрать одну), glam для батчевой математики при необходимости.
- image (только необходимые форматы), fast_image_resize, rayon (ограниченный пул, не запускать на слабом ТВ без измерений); turbojpeg — только если сравнительный тест оправдывает нативный декодер вместо Android.
- blake3 для большого объёма локального хеширования; существующие алгоритмы подписей и идентификации не менять.
- Criterion для host microbenchmarks (dev-only), cargo audit / cargo deny для CI; JUnit + Android instrumentation для JNI и parity. Не подключать все кандидаты одновременно. Не использовать UniFFI/JNA/Tokio/SQLite по умолчанию, если узкого JNI хватает.
- Подтвердить реальную ABI прошивки всех ТВ (не по названию SoC), включая возможный armeabi-v7a на 64-битном процессоре; целевые ABI arm64-v8a и armeabi-v7a после проверки, x86_64 только при потребности эмулятора; сверить NDK, API 30, native page size/ELF alignment, APK и обновление. Сохранить package ID, подпись, no-server policy, настройки, минимальный Android.

## Порядок работ и допуск
1. Сначала версия на Java, каталог зависимостей, Java FastNoise Lite, оптимизация изображений, диагностические замеры. Подготовить интерфейс и тестовые эталоны без обязательной нативной зависимости.
2. RUST-PROTOTYPE: выделенная ветка/экспериментальный вариант, минимальный RUST-01 либо RUST-03 (по результату CPU profiling), host parity/edge tests, затем native ABI/инструментальные тесты; остальные кандидаты только последовательно, при необходимости. Обычная CI не собирает APK; экспериментальная APK только по явной необходимости для аппаратной проверки.
3. RUST-ACCEPTANCE: A/B на одной прошивке и одной сцене/файлах, с одинаковыми настройками, включая время JNI, загрузку .so, p50/p95, PSS/RSS/native memory, нагрев, размер APK, энергопотребление при наличии измерительного прибора. Предложенный критерий: >=20% снижение median wall time в целевой операции, без регрессии p95 запуска/фокуса и существенного ухудшения памяти, нагрева или стабильности; не измеренный результат и не универсальный KPI. На слабом ТВ отдельный Lite budget; не заставлять Rust работать при выключенном дисплее/HDMI.
4. Включить в стабильную Java-версию только подтверждённые модули, затем завершить физическую приёмку и устранить дефекты. Неудачные эксперименты остаются вне production APK, Java fallback обязателен. Если подтверждение недоступно, Rust остаётся экспериментальным и не блокирует стабильную Java-версию.
5. FINAL-KOTLIN остаётся последним этапом после фактического тестирования Java-версии; меняется Android-обвязка, JNI контракт и Rust сохраняются, повторить аппаратную приёмку.

Статус: создан отдельный host-only RUST-03 прототип в experiments/compute; Android Gradle зависимости и JNI не добавлены, аппаратные показатели не измерены. Точный выбор crate, версия NDK, фактическое наличие ускорения и поддерживаемые ABI остаются предметом отдельного исследования/испытаний.
## Additional physical target
TCL Smart TV Pro / BeyondTV4 / rtd288o / AR04 (Android 11 confirmed by owner screenshot). See docs/devices/tcl-beyondtv4-ar04.md. Actual supported ABIs, RAM and GLES driver must be measured, no assumption of 64-bit native support. Include in Java/Rust A/B and final Kotlin regression matrix.

## RUST-03a implementation
Isolated dependency-free Rust 2x box downsampling for premultiplied RGBA8, with Java reference fixtures and bounded input/edge behavior; dedicated host CI. No .so, Android integration or measured speedup. See experiments/compute/README.md. Actual choice of JNI target remains subject to profiling.

## RUST-01a / RUST-02a
Host-only periodic integer value-noise fields and regular height meshes with bounded buffers, seeded deterministic Java/Rust differential fixtures. This is a new algorithm candidate, not equivalent to current FastNoiseLite/Canvas visuals. First Rust host CI and Android CI #99 passed for prior RUST-03a revision. New host parity CI pending; no JNI, native APK or measured bottleneck. Next prioritize actual device profiling before native integration.

## RUST-TEST-01 / ABI-01
Prior host CI #2 passed nine unit tests in both profiles and 56 differential fixtures. Add host timing (720p/1080p/4K RGBA, 128/256 grid+mesh, 12 warmups/11 samples, full-output digest outside timed operation) and validated CSV summary; informational host result only. Manual NDK r28/API30 cross-link standalone parity binary for arm64-v8a and armeabi-v7a, ELF header report, no app build, no device execution. No JNI bridge until physical CPU profiling/ABI evidence supports it. Native release acceptance still requires alignment, JNI lifecycle and actual same-TV A/B. References https://doc.rust-lang.org/rustc/platform-support/android.html and https://developer.android.com/ndk/guides/abis .

## JNI-01 — isolated image kernel bridge
Host CI #3 measured reference Java vs standalone Rust: HD 6.348/3.035 ms, FHD 14.315/6.845, 4K 57.070/27.589, field+mesh 128 0.628/0.303, 256 1.341/1.188 (medians, GitHub runner only, no JNI). Select 2x RGBA for JNI proof of concept; 256 mesh reduction only 11.4%, don't integrate geometry. Separate jni staticlib path dependency on safe core, small audited boundary with checked dimensions/lengths/pointer ranges, panic containment, JNI C shim and private synchronized Java session with reusable direct buffers, Java fallback on unavailable/native error. Host tests for odd edges, parity, missing library, heap/read-only/alias buffer rejection, -Xcheck:jni and copy-inclusive timing; no production Android dependency. Extra direct buffers up to ~42 MiB on 4K, plus caller arrays; do not enable on Lite or claim memory improvement. Native fatal failure cannot be caught. ABI workflow now also triggered by JNI changes; cross-link standalone parity and JNI .so under API30 ARM64/ARMv7, inspect architecture, symbol and LOAD alignment >=16 KiB; report only, no APK or installation. New CI pending, no actual device benchmarks. Host timings not evidence of ART/GPU/Bitmap improvement. Before any Android integration need same-TV profile and A/B, real ABI support, memory pressure/lifecycle and platform decoder comparison.

JNI-01 verification at 4d6a618: host CI #4 passed Java/Rust parity, FFI and JNI fallback/native fixtures; ARM64/ARMv7 ABI workflow #1 passed ELF architecture and 16KiB LOAD checks. Copy-inclusive host medians Java/JNI HD 4.883/2.721, FHD 10.882/6.104, 4K 43.682/25.073 ms. Not ART/device measurements; no production adoption. HW-01 device profile and acceptance protocol prepared in docs/PHYSICAL_ACCEPTANCE.md.


## RUST-03b — seasonal photo row kernel (development branch)
Reuse the existing safe Rust crate, no external dependency or Android/JNI change. A candidate for the existing worker-side PhotoSeasonPixels hot loop: in-place ARGB u32 row processing with exact mask channels, luminance arithmetic, fixed camera/shore protected zones and input alpha preserved. Validate dimensions, season, row index and buffer lengths before writing. Three unit tests plus 100 seeded fixture output digests using the real Java PhotoSeasonPixels class (four profiles, five seasonal modes, five dimensions). Digest comparison is a regression check, not formal equivalence. CI workflow runs debug/release Rust tests and cross-language comparisons; no local Rust compiler available in this environment. No claim that this path improves runtime: benchmark full frame processing including JNI/Android Bitmap conversion, memory and startup after physical Java baseline. A future bridge should batch a full frame or several rows rather than cross JNI per pixel or repeatedly allocate full-resolution buffers; native library remains opt-in with Java fallback. Kotlin migration still deferred.

Compute prototype run 49396176130 completed successfully at source revision f0bc277e2a74dd64f947f322c94da13b1e61fa68: debug/release Rust host fixtures, all 100 seasonal fixture digests, previous Java/Rust comparisons and existing JNI host boundary tests passed. This is host verification, not Android device performance or proof of native integration.


## RUST-01b — masked cloud preparation
Host-only allocation-free fill_frame in experiments/compute/src/sky.rs, max 320×180, exact caller buffer lengths, Java-compatible f32 coordinates and bounded alpha. 32 fixtures (4 dimensions × 8 frames), 599,056 individual ARGB outputs compared with actual PhotoNatureMotion.fillSkyFrame. CI 49397341695 passed with zero differing pixels, max alpha difference 0; tolerance was ≤1 alpha unit and exact RGB. Two new Rust unit tests, total 14 in debug and release, existing JNI host checks pass. This kernel is a candidate for worker-side batch preparation, not per-frame JNI or a GPU replacement. Measure complete cloud preparation including copies and actual device latency before adopting. No performance number or Android-native integration claimed.


## RUST-01c — precipitation batch
Safe Rust weather prototype, max 256 particles, exact caller slice lengths, no external crate or allocation in the kernel. Same bounded rain and three-layer snow motion as Java WeatherParticleMotion, including a second periodic snow sway and strict normalized coordinate wrap. 128 independent seeded fixtures, 59,520 coordinate comparisons, circular tolerance 1e-6, plus three Rust tests. Host CI must confirm parity; actual device performance is unmeasured. At only 48/160 particles in the current renderer, per-frame JNI can easily cost more than Java; keep this experimental unless full copy-inclusive device measurements show benefit. No native APK or Kotlin changes.


## RUST-01e — fire particle batch
Host-only fire.rs: bounded caller-owned spark buffer (max 32, four f32 fields per spark) and ember pulse. Actual Java FireParticleMotion reference, 256 seeded fixtures and 18,880 numeric comparisons. Compute CI 49401311072 passed with max difference 0, all 21 Rust core tests in debug/release and existing JNI host checks. Heat mesh improvements are Java-only at this stage. No native launcher integration, no per-particle JNI, and no claimed speedup. At current spark counts the cost of crossing JNI may dominate, so retain Java unless real-TV measurements justify adoption.
