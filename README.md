# Sentinel Monitor

Sentinel Monitor is a Kotlin Multiplatform security and fire-monitoring simulator built around a small binary UDP protocol. It models three security zones, receives events from network devices, validates and parses their packets, persists the event history in SQLite, and exposes the current state through a Compose Multiplatform UI.

The project demonstrates boundary work common in industrial monitoring software: binary data, checksums, UDP datagrams, asynchronous streams, persistence, and platform-specific networking/database implementations.

## Highlights

- Kotlin Multiplatform application for Android and Desktop/JVM.
- Compose Multiplatform UI with a shared presentation layer.
- Six-byte binary packet protocol with header, device ID, device type, status, and checksum.
- UDP listener on port `9876`.
- Room KMP + SQLite as the single source of truth for event history.
- Coroutines and `Flow` for continuous monitoring and reactive UI updates.
- Koin Multiplatform dependency injection.
- Unit, integration, parser, repository, ViewModel, and UDP transport tests.
- Desktop UDP device simulator for repeatable manual testing.

## Architecture

The project follows a pragmatic Clean Architecture split inside the shared module:

```mermaid
flowchart TB
    UI[Compose Multiplatform UI\nMonitoringScreen]
    PRESENTATION[Presentation\nMonitoringViewModel\nMonitoringUiState]
    DOMAIN[Domain\nSecurityDevice\nSecurityEvent\nSecurityRepository interface]
    DATA[Data\nSecurityRepositoryImpl\nPacketParser\nDAOs]
    UDP[UDP Data Source\nAndroid / JVM actual implementations]
    DB[Room KMP + SQLite\nAndroid / JVM actual implementations]
    DI[Koin Multiplatform\nDependency wiring]

    UI --> PRESENTATION
    PRESENTATION --> DOMAIN
    PRESENTATION -. observes Flow .-> DATA
    DATA --> DOMAIN
    DATA --> UDP
    DATA --> DB
    DI -. provides .-> PRESENTATION
    DI -. provides .-> DATA

    classDef presentation fill:#dbeafe,stroke:#2563eb,color:#172554
    classDef domain fill:#dcfce7,stroke:#16a34a,color:#14532d
    classDef data fill:#fef3c7,stroke:#d97706,color:#78350f
    classDef infrastructure fill:#f3e8ff,stroke:#9333ea,color:#581c87

    class UI,PRESENTATION presentation
    class DOMAIN domain
    class DATA data
    class UDP,DB,DI infrastructure
```

### Data flow

1. A security device sends a UDP datagram to port `9876`.
2. The platform-specific `UdpPacketDataSource` receives the raw bytes.
3. `PacketParser` validates packet length, header, enum codes, and checksum.
4. `SecurityRepositoryImpl` updates the in-memory device state.
5. The parsed event is persisted through the Room DAO.
6. The ViewModel observes device and event `Flow`s and exposes a UI state.
7. Compose recomposes the screen when the state changes.

The domain layer does not depend on Android, Desktop, Compose, Room, or UDP implementation details. Platform-specific code is isolated behind `expect/actual` factories in `androidMain` and `jvmMain`.

## Modules and source sets

```text
shared/
  commonMain/   Domain, data contracts, parser, repository, ViewModel, UI, DI
  commonTest/   Shared parser, repository, and ViewModel tests
  androidMain/  Android UDP and Room implementations
  jvmMain/      Desktop UDP and SQLite implementations
  jvmTest/      JVM transport and integration tests

androidApp/     Android application shell and MainActivity
desktopApp/     Desktop application shell and UDP simulator
```

## Binary packet format

Every packet is exactly six bytes:

| Byte | Meaning | Example |
|---:|---|---:|
| 0 | Header | `AA` |
| 1 | Device ID, high byte | `00` |
| 2 | Device ID, low byte | `01` |
| 3 | Device type | `01` = smoke, `02` = motion, `03` = glass break |
| 4 | Status | `00` = normal, `01` = alarm |
| 5 | Checksum | Sum of bytes `0..4` modulo `256` |

For example, device `1`, smoke detector, alarm status is:

```text
AA 00 01 01 01 AD
```

The parser rejects malformed packets instead of allowing invalid device state to reach the UI or database.

## Requirements

- JDK compatible with the Gradle toolchain configured by the project.
- Android Studio with an Android emulator or physical device for Android.
- Network access on the first Gradle build so dependencies and the Gradle distribution can be downloaded.

## Run the Desktop application

```bash
./gradlew :desktopApp:run
```

For Compose Desktop hot reload:

```bash
./gradlew :desktopApp:hotRun --auto
```

The application listens for UDP packets on `127.0.0.1:9876`.

## Simulate UDP packets

Start the Desktop application in one terminal, then start the simulator in another:

```bash
./gradlew :desktopApp:run
./gradlew :desktopApp:runSimulator
```

The simulator sends a valid six-byte packet every two seconds for three devices. It randomly emits `NORMAL` and `ALARM` statuses and prints the raw packet in hexadecimal:

```text
[TICK #1] Sent -> ID: 1 (...) | Status: NORMAL | HEX: [AA 00 01 01 00 AC]
```

Stop the simulator with `Ctrl+C`.

The simulator and Desktop app intentionally communicate through localhost. When testing Android on an emulator, the Android app runs in the emulator's own network namespace, so the Desktop simulator is not automatically visible through `127.0.0.1`. For Android smoke testing, use the in-app test actions or connect an external simulator to the device's reachable address and port `9876`.

## Run the Android application

Build the debug APK:

```bash
./gradlew :androidApp:assembleDebug
```

Then run the `androidApp` configuration from Android Studio on an emulator or physical device. The Android manifest includes the `INTERNET` permission required by the UDP data source.

## Test commands

Run all shared JVM tests, including UDP transport and integration coverage:

```bash
./gradlew :shared:jvmTest
```

Run Android host tests:

```bash
./gradlew :shared:testAndroidHostTest
```

Useful focused commands:

```bash
./gradlew :shared:jvmTest --tests '*PacketParserTest*'
./gradlew :shared:jvmTest --tests '*UdpPacketDataSourceTest*'
./gradlew :shared:jvmTest --tests '*SentinelIntegrationTest*'
```

The tests cover valid packet parsing, invalid length/header/type/status/checksum handling, repository state updates, persistence behavior, ViewModel state, UDP delivery, and an end-to-end alarm/normal event flow.

## Engineering decisions

- Room/SQLite is the source of truth for event history; the in-memory `StateFlow` is used for the current device snapshot and UI responsiveness.
- Parsing is centralized in one `PacketParser` so production code, simulator code, and tests share the same protocol rules.
- UDP transport is abstracted behind an interface so the repository can be tested without coupling it to a concrete socket implementation.
- Coroutines isolate continuous network collection from the UI thread.
- Platform-specific code is kept at the edges, allowing the domain and most of the presentation/data logic to remain shared.

## Project status

This is a portfolio/interview project focused on demonstrating Kotlin Multiplatform architecture, binary protocol handling, low-level UDP communication, reactive state management, and testable application design.
