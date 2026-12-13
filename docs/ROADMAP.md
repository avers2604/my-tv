# My TV — approved development roadmap
Дата согласования: 13.12.2026. База: main, версия 4.4 (versionCode 25).
Статус: функциональный объём согласован; реализация и аппаратная проверка не завершены.

## Границы
Личный Android TV launcher, Java 17/XML, minSdk 26. Сохранять существующий package ID, ключ подписи, обновление поверх 4.4 и настройки. Основной сценарий TCL + HDMI Триколор. Не добавлять общий умный дом, управление светом/розетками, общий движок автоматизации, новый центр управления, отдельный Doctor или переписывание на Compose. Поддержка камеры (ее собственная подсветка/PTZ) допустима только через подтверждённый интерфейс камеры. Без root, облачного сервера, открытого ADB, рекламы. Возможности, не предоставляемые прошивкой, обозначать явно.

## Блок 1. My TV Remote
- REM-01: Расширить RemoteKeys.Presses, HomeKeyService, InputKeyService, TclRemote, TricolorRemote и существующие app_keys; единый реестр действий, короткое/двойное/длительное нажатие, подавление повторов, отмена при смене контекста, совместимость с прежними настройками. Не задерживать обычные кнопки без назначения двойного нажатия. Защитить Power, Home, Back, OK, навигацию, громкость и каналы по умолчанию; глобальный перехват только при явном согласии и доступности события; не нарушать CEC и gamepad passthrough.
- REM-02: TV-UI редактора: обучение кнопки, keycode/scancode, контексты HOME/HDMI (только при надёжном определении)/APP/UNKNOWN, запуск приложения, HDMI, камеры, Ambient, VPN, таймер; конфликт-детектор, тест, сброс, импорт/экспорт с версией схемы. Сохранить резервный путь управления.
- Приёмка: тесты одиночного/двойного/долгого/отменённого нажатия, повторов и конфликтов; на TCL проверить HDMI-CEC, штатные кнопки и сон/пробуждение.

## Блок 2. My TV Ambient
- AMB-01: Каталог сцен поверх существующих ClockDream, ClockActivity, WallpaperPlayer и addons/winter-cabin. Единая схема метаданных сцены, локальные фотографии через SAF и настоящие живые обои: программно анимируемые в реальном времени слои/частицы/шейдеры; ручной запуск и DreamService, интеграция с фоном Home. Сначала камин, Winter Cabin, часы, фотографии, затем дождь, природа, Петербург, аквариум, космос. Только собственные или лицензированные графические материалы; видеофайлы, циклические видеозаписи, GIF как имитация живых обоев и видеоплеер для Ambient исключены.
- AMB-02: Настройки расписания, случайного выбора, яркости внутри сцены и ночного режима; экономичный режим Ambient только для слабого оборудования, по фактическим характеристикам и замерам, не общий режим для всех ТВ. Выход по пульту; останавливать анимацию и освобождать графические ресурсы при скрытии, паузе, переходе в HDMI/приложение или сне; не запускать заставку автоматически во время HDMI. Если системный выбор заставки недоступен, показать инструкцию или ручной запуск без обхода ограничений.
- Приёмка: циклы старт/стоп, смена сцен, ошибки файла, повторное открытие, отсутствие фонового воспроизведения и утечек.

## Блок 3. My TV Cameras
- CAM-01: Локальный реестр камер, ручное добавление RTSP и ONVIF WS-Discovery в локальной сети, получение Profiles/GetStreamUri, H.264 RTSP через Media3 после проверки совместимости с API 26 и SDK/AGP; TCP fallback, main/substream, таймауты и ограниченный backoff. Секреты хранить с Android Keystore (AES-GCM), исключить из backup, логов, URL в UI. Не сканировать внешние сети, не требовать iCSee cloud. Не считать все iCSee камеры совместимыми.
- CAM-02: Полноэкранный режим, сетка 1/2/4 с субпотоками и ограничением декодеров; D-pad, выбор звука одной камеры (по умолчанию mute), восстановление после потери сети. Затем capability-based PTZ, ONVIF events, уведомления, подсветка и автослежение только при фактически поддерживаемом API; отключать неподдерживаемые функции. Никакого постоянного фонового видеопотока.
- Приёмка: проверка на реальной iCSee/Onvier-совместимой камере; неверный пароль, отключение сети, ошибки кодеков, выход в HDMI, ограничение декодеров и отсутствие секретов в логах.

## Блок 4. My TV VPN Guard
- VPN-01: Выделить state machine из существующих VpnClient/VpnBadge, использовать ConnectivityManager.NetworkCallback (наблюдаемый VPN, не гарантия внешнего IP), UNKNOWN/OFF/CONNECTING/UP/DROPPED/INTENTIONAL_OFF; debounce, отсутствие уведомления при первом запуске, уведомление только при реальной потере ранее активного VPN; отсутствие спама, хранить локальную ограниченную историю. Не опрашивать сеть непрерывно.
- VPN-02: Опциональное восстановление с ограниченным backoff, максимум попыток, отмена при явном OFF и отключении функции. v2rayNG Tasker через текущую проверку доступности; v2RayTun только открытие клиента до проверки официальной интеграции. Не запускать activity поверх HDMI автоматически. Уведомления через канал и разрешение Android 13+ при необходимости; если нет доступа к уведомлениям или процесс выгружен, показать состояние при возвращении. При внешнем отключении, которое нельзя отличить от сбоя, по умолчанию только уведомление. Не обещать kill switch/постоянную фоновую работу.
- Приёмка: тесты initial off, up→drop, ручного OFF, краткого разрыва, повторных событий, reconnect success/fail, разных VPN и уничтожения процесса.

## Блок 5. My TV Connect
- CON-01: Локальный адаптивный веб-пульт (первый этап без APK для телефона); сервер включается пользователем, слушает только нужный LAN-интерфейс, не публикуется в интернет, без UPnP. QR/адрес + одноразовый код с коротким TTL, rate limiting, подтверждение на TV, отзыв сессий, привязка к конкретному устройству; шифрованный транспорт с проверкой доверия/сертификата либо защищённое сопряжение с криптографической защитой канала. Не передавать секреты по открытому HTTP. Защита CSRF/Origin/Host, ограниченные типизированные команды, без shell/ADB.
- CON-02: Пульт и выбор источника/приложения/громкости/камер/Ambient/VPN/таймера, ввод текста только там, где допустимо; питание/глобальные клавиши лишь при наличии разрешённого API. Отправка APK/фото с лимитом размера, проверкой типа/подписи, явным подтверждением системной установки; без удалённой тихой установки. При смене сети пересопряжение/перезапуск по правилам. Остановка сервера при выключении режима; доступ в HDMI только в рамках жизненного цикла Android.
- Приёмка: неавторизованные запросы, перебор кода, отзыв сессии, подмена Origin, сетевой разрыв, ошибочный файл, тест с телефона в домашней сети.

## Блок 6. My TV Performance
- PERF-01: Снять baseline версии 4.4 на TCL: cold/warm Home start, p50/p95 задержки фокуса, PSS/RSS, CPU и wakeups при 30 мин HDMI, память и декодеры при Ambient/камерах. Macrobenchmark/UI Automator и при необходимости Perfetto/adb dumpsys. Полноценный режим для нормального оборудования, облегчённый Lite только для слабого оборудования; при HDMI остановить анимации, обложки, ненужные фоновые задачи; переиспользовать lifecycle MainActivity/WallpaperPlayer, не убивать сторонние приложения, сохранять только явно активные VPN Guard/Connect в допустимом режиме.
- PERF-02: Постепенно выделять контроллеры из MainActivity (4450 строк на исходной ревизии), единые executor/cache/lifecycle. Baseline Profiles/ProfileInstaller после замеров и проверки сборки. R8 уже включён; сохранить. Цели (проектные, не измеренные): без регрессий запуска/фокуса, снижение CPU/PSS на HDMI, отсутствие фонового декодирования; числовые пороги определить после baseline. Ввести CI на PR/push без ключа публикации, реальные unit/lint проверки, не отключать существующие тесты.
- Приёмка: A/B результаты на одном ТВ, стабильный HDMI и сон/пробуждение, 30-мин циклы, отсутствие утечек и новых ANR.

## Блок 7. Библиотеки и upstream
- LIB-01: Инвентаризировать Gradle/AGP (8.5.2), compile/target 34, Java 17, minSdk 26. Не добавлять все зависимости сразу. Кандидаты: Media3 ExoPlayer + RTSP (только камера; не для Ambient), OkHttp (сеть), Glide (кэш; сравнить с текущим), Palette (цвета Ambient), ZXing Core (QR), WorkManager (только гарантированно отложенная работа, не мониторинг VPN), NanoHTTPD (кандидат, оценить сопровождение/TLS; альтернативы), ProfileInstaller/Macrobenchmark/UI Automator/Robolectric (по потребности). Проверить лицензии, security advisories, транзитивные зависимости, размер APK, SDK/AGP и конфликтующие ресурсы. Фиксировать версии/контрольные суммы, без динамических версий; не обновлять minSdk без отдельного согласования.
- LIB-02: Сравнить CleanYourTV с исходной ревизией 1c3254d68d3f0e530de8d31e0076d179cd578ab9; AerialViews (только UX каталога, не видеозаставки; отдельная проверка лицензии), Projectivy Launcher (UX reference, не считать открытым исходным кодом), Jellyfin Android TV (плеер/UX и лицензия), Home Assistant (только камеры, необязательный адаптер), tronikos/androidtvremote2 (Python reference протокола, не готовый Android SDK/сервер), GET TV (переносимые решения производительности и совместимости). Не копировать код/медиа без лицензионной совместимости с MIT проекта; вести NOTICE/происхождение; upstream-изменения переносить по одному с тестами.

## Порядок (предложенная разбивка, версии не релизные)
1. PERF-01/LIB-01 — baseline, инвентаризация, CI. 
2. VPN-01/02 — наблюдение, уведомления, безопасное восстановление.
3. REM-01/02 — единый движок действий и UI.
4. AMB-01/02 — сцены и жизненный цикл.
5. CAM-01/02 — камеры.
6. CON-01/02 — защищённый телефонный интерфейс.
7. PERF-02/LIB-02 — сравнительные замеры, оптимизация, upstream; выполнять также постепенно в каждом этапе.

Каждый PR: тесты до реализации логики, ./gradlew testReleaseUnitTest lintRelease, проверка APK на TCL для аппаратных функций. Не объявлять тесты/сборку успешными без фактических результатов. Сохранить действующий канал публикации через Яндекс Диск и ключ подписи. 

## Ссылки
- https://developer.android.com/develop/connectivity/network-ops/reading-network-state
- https://developer.android.com/media/media3/exoplayer/rtsp
- https://developer.android.com/topic/performance/baselineprofiles/overview
- https://github.com/Gathin23/cleanyourtv
- https://github.com/theothernt/AerialViews
- https://github.com/tronikos/androidtvremote2

## Блок 8. My TV Audio & Vision (исследование и поэтапная реализация)
- AV-01: Системные панели изображения и звука, приоритет доступного TCL-обработчика с исходным Intent action, fallback на штатный Android, проверка экспортирования/разрешений; родное меню только при наличии установленного системного компонента из существующего списка. Проверка на двух TCL в HDMI и Android-приложениях. Не менять глобальные настройки без подтверждённого API.
- AV-02: Руководство калибровки и тестовые изображения SDR; профили как рекомендации до подтверждения аппаратного чтения/записи; в дальнейшем отдельный capability-based адаптер прошивки. Целевые источники только сторонние Android-приложения (VK Видео, RUTUBE и другие) и HDMI (в том числе Триколор). Собственный медиаплеер, Sound Engine/DSP для него, Media3 Effect, собственное согласование кадровой частоты и passthrough исключены из Audio & Vision. Диагностические тесты сохраняются; Ambient и Cameras не затрагиваются. Управление только доступными и проверенными системными/аппаратными средствами TCL; при отсутствии API — родное меню и рекомендации. Lite: без фоновой обработки и программных фильтров. Не выдавать настройки лаунчера за настройки HDMI. Без root, скрытых service/factory меню и фоновых макросов.
- Приёмка: открыть настройки без потери HDMI, Back возвращает к источнику, недоступный обработчик не вызывает падения; фактическое изменение и восстановление параметров только после проверки на устройстве. Документация: docs/AUDIO_VISION.md.

- AV-03: Диагностика Android уже реализована; на обоих TCL проверить отдельно HDMI и сторонние приложения, наличие штатных пресетов, автовыравнивания громкости, улучшения речи, подсветки и шумоподавления, возврат к источнику. Раздельные настройки по входу или приложению — только при подтверждённой поддержке; локальная рекомендация не является аппаратным состоянием. Проверка CI коммита c3f47039cc579403020ded48d3d8ca4de7f6d8b8 завершилась успешно; аппаратная проверка не выполнена.

## Shared action layer (Remote / Audio & Vision / future Connect)
First increment: TvAction enum, TvActionDispatcher, stable argument-free IDs mytv:volume_down, mytv:volume_up, mytv:mute, mytv:picture_settings, mytv:sound_settings, mytv:tricolor, mytv:quick_control. Existing local app_keys supports these identifiers through RemoteKeys; Quick Control and volume menu reuse dispatcher. Existing legacy mute uses same dispatcher. Unknown reserved IDs fail closed. No change to key assignments, event routing or HDMI startup; dispatcher uses existing InputPlayback and configured port/CEC mode. SENT means accepted/requested, not confirmed hardware state. Connect is not implemented by this increment; future pairing/authentication, replay protection, rate limits, foreground checks and explicit command allowlist must precede network dispatch. Never expose legacy raw intents, components, shell or app_keys over network. GUI constructor, double press and contextual bindings remain separate REM tasks. Tests cover ID mapping; hardware and CI verification pending.

## REM-01 increment: spare-key editor
Launcher settings → Remote editor. Learn a colored button or F1–F12 from its exact keycode/scancode; choose tap and optional hold action from typed TV controls plus source menu, screensaver, RUTUBE and VPN client launch. Max 16 bindings, explicit Save and Remove. Existing Tricolor/Source/TCL shortcuts and theme mappings take precedence; capture rejects known conflicts. Power/Home/Back/OK/volume/channel/navigation and gamepad keys cannot be assigned by this editor. Reuses existing RemoteKeys.Presses and service release logic; Home fallback when events reach the launcher. No new service, privileges or polling. Device-specific bindings not exported via portable backup. Double press, contextual actions, arbitrary installed-app picker and visual remote layout remain next increments. Verify accessibility filtering/standby and D-pad on all three devices; CI pending. No new APK release.

## REM-02 increment: actual TCL/iFFALCON remote layout
Owner photo shows six branded physical keys: IVI, TCL Channel, Okko, Кинопоиск, Guard, Media. Add named learning flow for these buttons. Standard app-key family or OEM key >=1000 with nonzero captured scan accepted only after selecting the physical label. No guessed key codes; exact pair stored per device; old four-field bindings remain readable. Known TCL quick control/VPN/RUTUBE pairs, theme entries, source/Tricolor and standard navigation/power/volume/gamepad remain protected. A firmware may intercept a key before Android delivers it. No promise of universal access. Hardware verification required. Double-tap not included in this increment.

## REM-03 increment: optional double press
Only editor bindings with a configured double action use DoublePresses; all other bindings use the unchanged legacy short/hold path. 300 ms window after first UP, a second DOWN within window commits to the second gesture, long second press wins if hold assigned; cancel/owner release drops pending action. Per device/key/scancode identity, duplicate delivery suppression, bounded state, existing 500 ms hold. Existing 4/5-field saved records migrate transparently to optional sixth field. No new permissions or polling. Unit tests cover delay, double, hold, cancellation, duplicate delivery and migration. Timing and foreground-context transitions require testing on the physical remotes. App picker and graphical remote UI still pending. No new release or hardware confirmation.

## REM-04: installed application picker
All three gestures can select an installed launchable application. Use existing package visibility queries for LEANBACK_LAUNCHER and LAUNCHER; TV entries first, deduplicated by package, localized sort and package displayed to disambiguate labels. Mobile-only entries marked. My TV excluded. Stored typed app:<package> targets are validated and only opened via normal launcher intent; no arbitrary URI, component, extra or shell. Resolve again at execution; removed/disabled app stays visibly unavailable until edited, no crash or silent substitution. Old bindings remain readable. No QUERY_ALL_PACKAGES, no new dependencies or background process, no network exposure. Tests cover three gestures and invalid targets. CI and device tests pending. Physical remote graphic remains next stage.

## REM-05: physical remote schematic
Default editor opens a two-panel, D-pad focusable schematic with six branded keys in the owner photo order (IVI / TCL Channel, Okko / Кинопоиск, Guard / Media). Static drawn upper silhouette only; protected keys are not actionable. Focus shows short/double/hold assignments or learning status; OK opens the existing editor or explicit capture. Duplicate labels route to all assignments rather than guessing key codes. Existing list available through dialog button and retains color/F-key learning. No automatic remapping, new permissions, bitmap assets, continuous effects, or new dependencies. Compact scrolling layout and native focus state for Lite; real 32-inch and 4K focus/legibility checks outstanding. Tests cover layout labels and ambiguous bindings, not actual UI navigation. No release yet.

## REM-06: contextual Home overrides
Optional per-gesture Home action, otherwise general assignment. Only a resumed MainActivity with actual window focus counts as Home; settings/dialogs and other windows use general action. Resolve context at action execution, not guessed source or package; if focus changes before delayed tap resolves, current focus decides. Base hold/double action must exist before its Home override; clearing base clears override, preserving timing (no additional double window just for Home). All targets use existing validated catalog/app picker. Old 4–6 field records remain readable; optional 9-field record adds Home overrides. No new permissions, usage monitoring or HDMI heuristics. Dedicated HDMI and per-app contexts remain blocked on reliable source evidence. Unit tests cover migration and routing; real focus/remote timing checks pending.

## REM-07: device-local profiles and recovery
All assignments → profile menu: Main retains existing preference key; Family and Extra start empty. Explicit switching, copy active profile to another slot, per-slot local snapshot/restore, clear active custom assignments with confirmation. Built-in/theme/Tricolor/Source mappings, other profiles and backup preserved on reset. Validation rejects malformed/duplicate key pairs and >16 records; switching/copy/restore checks conflicts against existing assignments. Pending gestures canceled on active changes. Spare-key diagnostics via existing capture dialog; displays delivered keycode/scancode and assignment/conflict only, no attempt to intercept protected standard keys or guarantee firmware delivery. Local snapshots are not external backup and are lost with app data. Device-to-device export/import deliberately not enabled; future portable action-only template with destination re-learning and explicit conflict review. No new permissions, services or dependencies. Unit tests added for slot mapping and snapshot integrity; full Gradle CI and device tests pending.

## CON-01a: pairing/authorization policy foundation
Added ConnectSessions and unit tests. No network listener, browser UI or command dispatch yet. Browser-first retained; trusted encrypted transport is a blocking prerequisite. See docs/CONNECT.md for security contract, pairing limits and transport acceptance. No new dependency or permission.

## CON-01b: direct native Android client
Owner asked for no external server. Native phone app replaces browser-first as initial direction, with listener embedded in each TV only after TLS and lifecycle gates. Added :connect Android module, foreground NSD candidate discovery and certificate fingerprint validation utility; no command connection, advertisement, QR or active remote yet. No new TV permissions or services. Phone uses INTERNET only; no new third-party dependencies. See CONNECT.md.

## CON-01c: temporary pinned TLS identity diagnostic
TV and phone opt-in diagnostic with manual address/port/pin, dedicated Keystore identity, strict local subnet and short lifetime. No actual remote commands or pairing. Unit tests for address policy and rejection of invalid trust. Device compatibility pending. See CONNECT.md.

## CON-01d: NSD publication and selection
Temporary TV discovery advertisement, phone selection/resolution, manual out-of-band pin remains required. Fixed previous compile error. No background listener or control. See CONNECT.md.

## CON-01e: QR identity provisioning
Shared strict QR codec, TV QR image and phone in-app scanner with explicit confirmation; no session credential, no automatic remote actions. Manual entry remains; no camera permission on TV. See CONNECT.md for dependencies, license and testing gates. Still diagnostic, not full pairing.

## CI policy (owner approved 13.12.2026)
Ordinary pushes/PRs: testReleaseUnitTest and lintRelease only for affected Android modules, no assembleDebug or assembleRelease. TV and Connect tested independently; shared launcher code/build config checks both, Winter Cabin only its own changes. Documentation/wallpaper-only changes skip Android CI. Unknown shared changes and unavailable diff fall back to all modules. Gradle cache enabled. Manual Validate My TV workflow: select all or one module; optional debug APK build/artifact, default on. Build My TV release workflow is manual only (tag push no longer starts it); explicit dispatch on a version tag retains existing tagged publication logic, signing key and artifact. No new release or tag created. This is branch-local until merged. Selector unit tests cover module boundaries and fallback.

## CON-01f: temporary pairing + volume trial
ConnectSessions integrated with pinned TLS, local consent, strict volume-only command frames and native dispatcher. Phone shows three volume controls after approval. Foreground, one connection, short timeout; no permanent pairing/HDMI access. Tests added; no APK build requested. See CONNECT.md.

## CON-01g: saved verified TVs
Phone-local identity catalog, stable discovery hint, rediscovery after address changes, explicit confirmation with locked saved pin. Fresh TV PIN/approval still required; no permanent control grant. No APK requested. See CONNECT.md.

## CON-01h: trusted phone grant
Explicit persistent approval, hashed TV grant registry, Android Keystore encrypted phone vault, PIN-less explicit resume on pinned channel, TV-side individual revoke. Still foreground-only volume trial; service and reconnect automation remain separate. No APK requested. See CONNECT.md.

## CON-01i: foreground Connect Service
Explicit start/stop, trusted-only resume, volume commands, network callback, bounded admission and no idle polling. Does not launch apps or support fresh pairing in background. Requires foreground service permissions for target 34; no boot start or auto recovery. Actual HDMI operation and device performance unverified. No APK requested.

## CON-01j: one-shot reconnect
One foreground retry after command transport failure for persistent grants, rediscover same saved identity and verify TLS anew; never resend ambiguous command. VPN help explains user-controlled LAN/split tunneling; service still stops on network change and does not bypass VPN. Device testing pending. No APK requested.

## CON-02: reuse-first remote architecture (proposal)
See docs/CONNECT_UPSTREAM_RESEARCH.md. Prefer standard Android TV Remote v2 for native keys/media and app launches where installed service supports them, retain custom Connect for launcher-specific functions. No source imported; upstream license/security issues must be resolved. Do not build APK yet.

## CON-02a: Google TV and native discovery
Google TV explicit target for My TV and Connect; independent phone-side native Remote v2 discovery implemented. Pairing/control, HOME replacement and hardware matrix pending. No APK requested. See CONNECT_UPSTREAM_RESEARCH.md.

## CON-02b: native protocol foundation
Pinned upstream Protobuf schemas, Java Lite generation, bounded frame codec, RSA-bound hexadecimal PIN and ordered pairing exchange. No socket or native control UI yet; existing Connect unchanged. No APK requested.

## CON-02c: native TLS pairing
RSA Android Keystore identity, explicit native pairing on 6467, six hex code, local saved certificate after ACK, cancellation/deadlines, separate local forget. Native controls on 6466 and integration with discovery selection pending. No APK requested.

## CON-02d: native virtual remote
Paired device selection, pinned TLS command session 6466, negotiated native key controls, foreground D-pad/Home/Back/volume/media/power. Hardware tests and native discovery-to-pair integration pending. No APK requested.

## CON-02e: select discovered native TV
Click discovery result → validate native private endpoint → known certificate opens remote, unknown address opens prefilled pairing. Pair success offers direct control. Late pairing timeout callbacks ignored. Changed IP still requires fresh pairing. No APK requested.

## Connect expanded scope — owner accepted all proposed improvements
1. Native Android TV / Google TV discovery, pairing, key remote, named device catalog and certificate-safe rediscovery/reconnect (IP change still requires explicit pairing until improved).
2. CON-02f: touchpad, bounded long click, digital/channel/media/source/HDMI key controls implemented; actual firmware/CEC/ARC tests pending. Continuous hold and smooth swipe repetition to evaluate separately.
3. Native app-link capability and curated app shortcuts; integrate installed-app list via custom Connect only if appropriate, no arbitrary intent/shell.
4. Native IME keyboard. Voice control and voice dictation integration are deferred by the owner; do not implement microphone capture or request microphone permission.
5. Bluetooth HID fallback feasibility and license review; no mandatory external server.
6. Modern unified remote UI with accessibility, one-handed layout, custom shortcuts and per-device capability states.
7. Optional custom Connect integration for configured Tricolor input, Ambient, cameras and Audio & Vision; no duplicate command execution. Preserve all prior launcher features.
8. Hardware matrix: iFFALCON 65Q72/50Q72, TCL 32S65A, Google TV, HDMI/CEC/ARC, VPN and weak-device performance. Selective CI only, APK after explicit request.

## CON-02g: favorites and native app launch
Per-TV favorites, native APP_LINK package launch, editable shortcuts incl VK Video. Native market handler compatibility remains uncertain; actual installed app inventory and reliable custom Connect typed launch are next. No APK requested.

## CON-02h: TV-side actual app catalog
Optional explicit service-start consent, bounded authenticated catalog, connection-local selection and normal Leanback launch only while My TV Home focused. No arbitrary package launch, no background bypass. Native favorites preserved. Next: unified native/custom shortcuts and keyboard/IME. No APK requested.

## CON-02i: unified native/custom catalog
Native remote includes linked My TV app catalog via explicit two-certificate association, fresh local discovery and pinned grant resume. No implicit routing by IP or resend. Ordinary buttons stay native, app catalog uses custom channel. Remaining unified shortcuts and IME next. No APK requested.

## CON-02j: phone keyboard
Native IME text insertion with Cyrillic, observed field counters, revision checks, explicit send and no stored drafts. No automatic clipboard reads or password handling. Actual TV fields and Unicode offsets require device tests. Next: Bluetooth HID feasibility, then UI polish. No APK requested.

## Scope decision: defer voice control
Owner explicitly asked to skip voice control. Do not implement native voice streaming, app-owned speech recognition, microphone capture or microphone permission in the current scope. Keep existing text keyboard and upstream protocol schemas unchanged. Next: Bluetooth HID feasibility and fallback, then smartphone widgets, quick settings tile, modern remote UI and My TV-specific integrations. No APK requested.

## CON-02k: Bluetooth fallback (experimental)
Independent public Android HID API implementation, paired-device selection, keyboard/consumer reports, foreground lifecycle, runtime Bluetooth connection permission. Android 9+ for HID only, no Wi-Fi or TV companion required. New-device discoverability/bonding flow and physical phone/TV compatibility pending; voice excluded. Next: widgets and quick settings tile. No APK requested.

## CON-02l: smartphone widget
Per-widget native TV selection, volume +/-/mute and open remote through visible short-lived verified session. Standard RemoteViews, no periodic work, no microphone or additional permissions. Next: Android Quick Settings tile and remote profiles. No APK requested.

## CON-02m: quick settings tile
Open saved native TV remote from Android shade, explicit TV selection and lockscreen checks, no direct commands or background work. Standard TileService, Android 14+ PendingIntent path. Next: configurable buttons and TV profiles, then modern UI. No APK requested.

## CON-02n: profiles and shortcut row
Per-TV certificate-bound name and three configurable native keys; update widget and tile labels. Fix previous tile lint error on pre-34 compatibility branch. No APK.

## PiP — owner-requested extension
Primary assumed use case: camera preview while watching TV/HDMI or using other apps, not capture of protected third-party content. Read-only PiP capability in Audio & Vision diagnostics implemented. Official Android TV PiP path is compatible API34+ devices (https://developer.android.com/training/tv/get-started/multitasking); Android 11 devices require verified vendor-specific support. Plan: camera-owned RTSP preview with single low-resolution substream and explicit open/close; in-launcher inset as universal fallback; TV native PiP with eligible category and feature/runtime checks where available; verify HDMI coexistence and hardware decoder limits on each TCL/iFFALCON. No root, overlay permission, HDMI capture or second decoder assumptions. Phone PiP compact remote is a separate candidate; standard PiP supports limited system actions rather than full interactive remote. No actual PiP video/player implementation in this increment. Voice remains excluded.

## CON-02o: modern phone remote first pass
Reordered groups and lightweight shared native button style, full-screen remote, optional touchpad visibility, native focus and disabled states. All existing commands and profiles retained. No APK. Next: Tricolor custom action with explicit TV consent, then cameras/PiP and Ambient/Audio & Vision.

## CON-02p: Tricolor shortcut
Optional per-TV button in phone remote, linked custom service with explicit opt-in, configured HDMI/CEC reuse and Home-only launch. No receiver channel/EPG guarantee. Next: camera capability and PiP preview. No APK requested.

## CAM-01a: camera registry and local reachability
Manual encrypted local RTSP profiles (max 8), separate user/password, private IPv4 only, no embedded URI user info, no exported activity, secure window, separate camera_profiles_v1 preference file outside portable TvBackup. One user-invoked TCP test with active directly attached Wi-Fi/Ethernet subnet, explicit network socket, two-second deadline, no scan/VPN/cloud, no credential transmission or RTSP validation. Access through Quick Control. Playback and ONVIF discovery not implemented yet; review SDK-compatible RTSP dependency and bounded network behavior first. See CAMERAS.md. No APK/new permissions/dependencies.

## CAM-01b: foreground preview
Single muted RTSP/TCP stream via pinned Media3 1.4.1 candidate, endpoint-restricted network socket, explicit retry, release on stop/network change, no background. CI and hardware compatibility pending. No APK. Next ONVIF discovery and profile selection, then PiP.

## CAM-01c: local ONVIF discovery
Bounded user-started WS-Discovery, strict correlated response parsing, same-subnet/sender endpoint check and explicit candidate selection. Manual RTSP path still required. Next: read-only GetProfiles/GetStreamUri with endpoint and XML limits; then PTZ/PiP. Prior RTSP CI dependency resolution blocked compilation. No APK.

## CAM-01d: automatic stream selection
Read-only ONVIF Media1 capabilities, profiles and stream URI with explicit credentials/selection, H264 lower resolution first, encrypted selected profile. WS-Security UsernameToken; bounded direct LAN SOAP, no redirects or arbitrary configuration. Fix prior Media3 compile classpath with direct common/exoplayer dependencies. Next: persist verified PTZ capability and profile token, then PTZ/presets and PiP. No APK.

## CAM-02a–c: PTZ and native PiP
Encrypted ONVIF association with migration, revalidated PTZ options, finite relative steps and existing preset recall, explicit stop; camera-only PiP on compatible Android TV API34+ (smartHome). No background/nonvisible playback, no unbounded motion. Remaining: preset write/speed/zoom, vendor light/tracking, legacy in-app inset, phone controls, physical tests. No APK.

## CAM-03a: DVRIP lighting diagnostic
Explicit legacy login and read-only bounded camera lighting query; reported fields only, no configuration writes or automatic retries. Next: verify on owner camera before narrow write adapter; continue with single-decoder multi-camera view and in-app legacy inset. No APK.

## CAM-04a/b: camera grid and image fit
1/2/4 cells, pages up to eight profiles, only selected stream live, inactive placeholders, release before switch, fit video ratio. Preserve PTZ and single-cell native PiP. Next: in-launcher inset with a single decoder and explicit lifecycle; optional simultaneous streams only after decoder/RAM measurements. No APK.

## CAM-04c: Home-only camera inset
Explicit local selection from Home gear menu, one muted secure video surface inside launcher, compatible API26+ path (Android11 target). Close on focus loss/pause/input/resize/back; full-screen transition releases first. Not OS PiP or HDMI overlay; no persistent/automatic playback. Next: Ambient standalone camera mode and hardware-gated multi-stream. No APK.

## Scope decision — defer further camera work
Owner requested continuing My TV outside iCSee; no new camera feature work here. Preserve prior source, fix only the existing lambda shadowing compile error. Next block AMB-01 catalog, AMB-02 local scenes and lifecycle; then performance/Audio & Vision/Connect as applicable. Camera development is a separate conversation; no changes transferred automatically.

## AMB-01a: manual Ambient catalog
Quick Control replaces the single screensaver shortcut with an explicit scene chooser: configured clock, black moving clock (no wallpaper/glow; does not change settings), Winter Cabin only when its app is launchable, and native screensaver settings. No new automatic starts or change to Dream/idle clock behavior. No APK, permissions, background playback or downloads. Actual D-pad navigation, task return from HDMI and Cabin launch require device testing. Fix pre-existing compilation failure in DvripLightingDialog by renaming nested lambda parameter only.

## Scope correction — живые обои, Lite только на слабом железе (13.12.2026)
Владелец уточнил: Ambient — живые обои, не видеозаписи. AMB-01b: фотоколлекции и каталог; AMB-01c: общий рендерер анимированных сцен (Canvas/слои/частицы; GPU-шейдеры только по поддержке и после замеров), фон Home и полноэкранный запуск; AMB-02a/b: расписание, выбор и ночь; AMB-02c: упрощённые сцены только для слабых ТВ. Для остальных телевизоров полноценные эффекты без принудительного Eco. Существующий аппаратный критерий Lite (low-RAM flag либо RAM <=1536 MiB) — начальный ориентир, не доказательство мощности GPU; уточнять по измерениям. Существующий ручной override лаунчера не меняется этой документационной правкой. Целевые iFFALCON Q72 — полный режим при подтверждённых возможностях; TCL 32S65A — кандидат Lite. Любой режим останавливает рендер вне видимой сцены. Не добавлять видеоплеер, видеодекодер, загрузку видео, новые серверы. Предыдущий AMB-01a CI 49143737807 успешен; новый код в этом коммите не добавлен.

## AMB-03 — weather-aware live wallpaper (owner request)
Reuse HomeWeather and its explicitly configured city; no location permission, own server, second provider or separate polling loop. Extend the existing Open-Meteo current request with is_day, cloud_cover, wind_speed_10m and optionally wind_direction_10m, rain, snowfall; keep old cache compatibility, validate optional values independently. Source: https://open-meteo.com/en/docs. Weather-code categories map to clear/partly cloudy/overcast/fog/drizzle/rain/freezing precipitation/snow/thunderstorm; unknown values fall back to neutral. Model-derived conditions are not a live sensor. Three user-selectable modes: fixed scene, scene adapted to weather, automatic weather-based scene. Day/night and season are independent visual inputs; use selected-city daylight where available, offline sun calculation only with suitable coordinates/timezone; otherwise neutral local time fallback, no false assertion of current weather. Weather changes animate smoothly; no rapid lightning flashes or sound by default. Share existing 30 min refresh/cache while foreground Home is active; Ambient reads cache and may request a coalesced refresh only while visible, never background polling in HDMI/apps. Proposed freshness cutoff 90 min; reject future timestamps/wrong city; stale or unavailable data yields neutral/time-based animation rather than pretending conditions are current. Renderer accepts immutable bounded parameters, not raw network responses; no I/O from draw loop. Lite only for weak hardware, same weather semantics with reduced graphical complexity. Preserve saved wallpaper and manual override. Tests: WMO categories, missing/invalid fields, stale/future data, city change, transitions and no-network fallback; physical FPS/PSS and lifecycle verification. No implementation or APK in this documentation commit.

## AMB-03a / AMB-01c — first procedural live weather scene
Manual Ambient catalog entry uses existing ClockActivity and moving clock above a local Canvas landscape (sky gradient, clouds, water, fog, precipitation, night stars). WMO mapping and freshness policy, shared HomeWeather cached city only; existing forecast query now requests optional is_day; no additional fetch from scene, no new polling network, no videos. Visible scene checks cache once per minute; stale/future/missing data becomes neutral with local-time day/night fallback. No flashes/audio. Frame scheduling stops on pause, detach, invisibility or focus loss; weak hardware detected by existing automatic RAM policy, not manual global Eco override; target intervals 33/66 ms and particle limits 160/48 are engineering defaults, not measured FPS. No new dependencies/permissions. First renderer is stylized, not photorealistic; no Home background binding, transition smoothing, wind/season, fixed/adaptive settings or scheduler in this increment. Existing static wallpaper/clock untouched. JVM fixtures added; CI/device verification pending. No APK.

## AMB-03b/c — gradual weather transitions and model-driven animation
Existing Open-Meteo request adds optional cloud_cover, wind_speed_10m, wind_direction_10m, rain, snowfall, showers; defaults km/h, degrees, mm and cm (current precipitation accumulation, not hourly rate). Source https://open-meteo.com/en/docs. Old caches remain valid; individually invalid values fall back to code-based visuals. Pure bounded WeatherMotion target; five-second maximum full-scale visual ramp (wind signed east-west), separate rain/snow layers, cloud opacity, fog and day/night gradient blending. Integrate particle movement per frame with capped delta rather than absolute time multiplied by wind, so changing wind does not teleport particles. Water motion and precipitation angle respond to wind; no lightning flashes. Current visual intensity is an artistic mapping, not a meteorological instrument. Weak hardware retains 48-particle/66 ms budget per precipitation layer; normal 160/33 ms. No additional HTTP requests or background polling; cached data only in Ambient. Actual frame pacing, image quality and UI verification outstanding. Five new JVM tests; no APK.

## AMB-03d / AMB-04a — seasonal procedural landscape layers
Selected city cached latitude and optional IANA timezone from existing report choose meteorological seasons (opposite hemispheres; neutral within tropics or when location unknown). Seasonal colors and stylized winter snow on ground/trees are artistic defaults, not observations of local snow cover. New original Canvas paths for distant mountains, foreground ridges, shoreline and animated conifers; fixed geometry allocated once, wind sway and weather/day-night palette retained. Weak devices draw six trees and simplified ridges; normal draws eighteen. No bitmap assets, video, new network calls or dependencies. Existing weather cache compatible. No real-world photo-quality claim; next increment layered original artwork and launcher Home integration. Four JVM tests cover seasonal policy, selected timezone fallback and budget. CI and physical visual/performance tests pending. No APK.

## AMB-05a — opt-in Home live wallpaper
Quick Control → Home live wallpaper → existing wallpaper/theme or live weather. Default static, independent local mode; does not change saved wallpaper files, rotation position or theme. Home live uses same Canvas renderer behind UI; skips construction/decoding/rotation of WallpaperPlayer, disables competing sky and cinematic artwork for this mode, adds at least 35% dark scrim for legibility (respects higher saved dim). Reduced-motion or disabled animations explicitly freeze motion on Home, still updating cached weather once per minute while visible; this is accessibility, not a universal Eco mode. Activity pause/destroy and renderer visibility/focus stop callbacks; resume after settings uses existing revision check. No new network polling, permissions, dependencies, videos or APK. Fullscreen Ambient and idle clock behavior unchanged. Home/HDMI return, D-pad focus, contrast and performance need physical verification. Two JVM tests added; prior CI pending.

## AMB-05b / AMB-06a — live scene selection and effects
Three stable procedural scene IDs: mountain lake (existing live_weather), stylized Petersburg skyline with Lakhta-inspired silhouette, coast with lighthouse. Quick Control Home wallpaper chooser selects existing static theme or any live scene; fullscreen Ambient catalog explicitly selects a live scene without altering Home choice. Shared independent preferences weather adaptation, day/night, season, wind (all default on). Weather off selects clear visual state; day/night and season remain independent; wind off leaves precipitation/weather intact. Day/night off uses daytime lighting; season off neutral palette. Preferences applied only on confirmation and revision persisted; renderer reads preferences only during visible cache refresh/focus, not each frame. No automatic weather-based scene rotation or thumbnail gallery yet. Original stylized vector paths and bounded low-RAM details; no video/photo assets, network calls or dependencies. Three new pure tests and updated catalog fixtures; no APK. Prior Home CI 49145184041 successful; current verification pending.

## AMB-08a — artistic live scenes
Three additional stable scene IDs for Home and fullscreen Ambient: aurora (animated ribbons, stars and mountain silhouette), space (shaded planet, ring and orbiting moon), abstract (moving radial gradients). Artistic scenes are explicitly decorative and do not claim current aurora/astronomical or weather conditions; no weather/season/precipitation simulation in these modes. Existing weather-aware landscapes unchanged. Reuse Canvas Paint/Path/Shader/Matrix and fixed arrays; artistic renderer created only on first active artistic selection. Time phase advances only while visible, preserves reduced motion behavior on Home, bounded periodic animation, no lightning/strobe. Weak-only geometry budgets 3/7 ribbons, 18/42 samples, 48/144 stars; actual FPS and visual quality remain unmeasured. Three pure tests and updated catalog fixtures. No new dependencies, permissions, video, network calls or APK. Next: fireplace/aquarium/window rain, gallery thumbnails and automatic weather-based selection restricted to weather-aware scenes.

## AMB-08b — fireplace, aquarium, weather window
Three new scene IDs shared by Home and manual Ambient. Fireplace uses bounded flame paths, glow and rising embers; aquarium uses swimming fish, plants and rising bubbles; window overlays original frame and moving glass drops on existing weather-aware landscape. Window follows current cached conditions rather than forcing rain in clear weather; stale/disabled weather yields neutral/clear behavior. Fireplace and aquarium are independent decorative scenes, no audio or real weather claims. Native reusable Canvas paths/shaders, lazy scene allocation, 4/9 flames, 5/12 fish, 24/80 drops on weak/normal hardware. Existing motion/lifecycle settings preserved. Four pure tests plus catalog fixtures; no APK, new dependencies or video. Physical rendering and current CI pending; previous CI 49146677137 passed. Next thumbnail gallery and auto scene selection.

## AMB-06c — corrected pure fireplace/window and visual gallery
Owner correction: fireplace is an edge-to-edge firebox close-up with flames, embers and logs only, no room/interior/furniture; window is an edge-to-edge frame with panes and outdoor landscape/glass drops only, no wall/sill/interior. Explicit fullscreen fireplace/window hide the clock and do not start its refresh/animation; Home UI remains functional above either wallpaper. Other clock/scene behavior unchanged. Quick Control Home and manual Ambient lists use native selectable rows with actual static 192x108 thumbnails from the shared renderer, lazy bounded bitmap cache (nine live previews max per dialog, about 729 KiB), no preview timers or network; fallback to text on allocation failure. Existing non-live entries remain text. This is a thumbnail list, not a final grid or interactive preview. One new pure test; previous CI 49147479575 passed; current CI and hardware visual/focus validation pending. No APK, no new dependencies.

## AMB-06d / AMB-02a — fullscreen preview and weather-based Home selection
Home gallery manual selection now offers apply or fullscreen preview. Preview is a distinct explicit ClockActivity mode with no clock/UI, no preference changes until a fresh uncancelled OK down/up pair; Back/other keys or pause exit without applying. Apply returns to previous source and stores fixed Home scene, disables auto, preserves static wallpaper. Manual Ambient remains separate. Auto option is opt-in Home-only: rain/storm → window, fog → coast, cloudy → city, clear/snow → lake. Uses shared existing cache and minute visibility tick, never schedules new network calls or launches Ambient over HDMI. Unknown/stale cache or disabled weather uses last stored fixed scene; explicit preview and manual fullscreen scene never auto-switch. Switching scenes is immediate at cache check; weather effects still ramp independently. No crossfade or favorite scheduling in this increment. Three pure tests; actual key handling and firmware transitions need device verification. No APK, permissions, dependencies or videos.

## AMB-02b — favorites, shuffle and day/night schedule
Home gallery adds mutually exclusive opt-in shuffle favorites and day/night modes alongside fixed/weather/static. Choose favorite scenes and a 5/15/30/60 minute interval; no immediate repeat when at least two valid favorites. Rotation counts only visible uptime in the current renderer session (resets on activity recreation); minute tick may delay a change up to one minute. Day/night selects two scenes and user-configurable start times (device local time, default 07:00/19:00, wrap through midnight supported). Choices saved only after final confirmation; invalid/equal schedule times rejected. Manual apply clears auto/rotation/schedule without deleting favorites or schedule. Existing weather effects independently apply to eligible scenes. Explicit Ambient and preview ignore Home rotation. No background alarms, services or network changes. Scene switches currently immediate, smooth fade between scenes remains next stage. Five pure tests added; device testing/CI pending, no APK.

## AMB-02c — smooth single-renderer scene transitions
Automatic Home scene changes (weather, rotation, day/night) fade to black in 0.8 seconds and fade the new scene in over 0.8 seconds nominal visible animation time. Latest request wins; returning to the displayed scene reverses the fade, no extra render surface, texture snapshot, offscreen framebuffer or simultaneous scenes. New scene geometry prepared in visible preference/cache refresh, immutable pending weather target applied only at fully dark midpoint. Combine fade and Home contrast scrim in one rectangle. Reduced-motion/disabled animation, first scene, detached thumbnails and explicit previews switch immediately; hidden time does not advance animation. Existing clock/HDMI behavior untouched. Six new JVM policy tests; previous CI 49148951183 passed; current CI/device testing pending. No APK, permissions, dependencies or videos. Next: GPU effects on supported Android and visual fidelity; retain existing Canvas fallback on older hardware, validate on physical devices before claiming performance improvement.

## AMB-07a — first enhanced GPU shader
Abstract scene optionally takes native AGSL RuntimeShader backend when Android API >=33, View/Canvas hardware acceleration and existing non-weak hardware policy allow it. Uses normalized opaque procedural color waves with periodic phase uniforms, no texture samples/loops or extra surface. Class loading isolated in API-33 nested implementation; shader creation/runtime Java exceptions or unsupported/software canvas fall back to existing Canvas gradients, including detached thumbnails. One creation attempt per renderer; no changes to weak-device budget or minimum SDK (26), no dependencies or APK. Android reference https://developer.android.com/reference/android/graphics/RuntimeShader. Two new capability policy tests. CI and physical AGSL compilation/rendering/driver behavior still need verification; no measured performance improvement claimed. Other scenes remain Canvas; expand shader effects after device validation, not blanket replacement.

## AMB-07b1 — firebox and wet-glass visual refinement
Preserve owner-approved pure fireplace and window compositions. Canvas firebox now uses multi-frequency bounded flame shape, warm layered gradients with translucent flame tips and inner cores, seeded ember bed and textured charred logs with end grain. Window keeps only frame/glass/outdoor view; fixed drop slots fade individually with rain and lifetime, aspect-correct oval bodies, dark rims, highlights and subtle trails. This is a stylized optical approximation, not physical refraction/heat distortion. No scene video, room, clock overlay, sound, new permissions or dependencies. Weak-only detail budgets (24/72 embers; simplified cores, bark and trails); all Android 8+ devices keep Canvas effects. Pure FireGlassMotion model checked locally with javac (red missing class, green bounded motion/loop/drop harness); four JUnit tests added, Android CI and physical visuals not yet verified. No APK. Next water reflection/atmosphere and optional measured GPU refinements.

## AMB-07b2 — water and atmosphere refinement
Weather landscapes (lake, city, coast, window) now share gradient sun glow, soft layered cloud puffs, horizon haze, bounded water ripple/glint geometry and rain rings. Sun position is artistic, not astronomical; brightness follows cloud/fog/night. Full profile mirrors existing landscape paths into a clipped, vertically compressed water region, overlays water tint/fade and ripples; no bitmap capture, extra framebuffer or second active scene. Weak profile skips mirrored geometry and reduces ripples/puffs (12/36 ripples, 1/3 puffs per cloud); existing weather semantics unchanged. Water roughness responds to wind magnitude and rain; higher roughness/fog attenuates reflection. Tree sway now uses the same periodic time base. All effects work on Canvas API 26+, no new dependencies, permissions, server, video or APK. Five new JVM policy tests; current CI and physical visual/frame pacing pending. Reflection is stylized, not physical ray tracing or actual volumetric clouds; optional GPU water/atmosphere after hardware profiling.
