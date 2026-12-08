# Build Instructions

This document explains how to build **Held Item Glow** from the reconstructed Gradle project.

## Prerequisites

- **JDK 25** (required by **Fabric Loom 1.19.7** / `net.fabricmc.fabric-loom-remap` to execute the Gradle build).
  - Tested with **Eclipse Temurin OpenJDK 25.0.5.1**.
  - Note: Even though Gradle runs on Java 25, `build.gradle` sets `options.release = 21` and `sourceCompatibility` / `targetCompatibility = JavaVersion.VERSION_21`, so the compiled mod classes produce Java 21 bytecode (`class` major version 65) matching the original JAR.
- **Internet access** (on first build, if dependencies such as `com.terraformersmc:modmenu:17.0.0`, Fabric API, or Minecraft artifacts are not already in `~/.gradle/caches`).
- **Gradle Wrapper** (included: `gradlew` / `gradlew.bat`, configured for Gradle `9.8.2`).

## Building the Mod

### Windows (PowerShell / Command Prompt)

From inside `Held-Item-Glow-Source/`:

```powershell
.\gradlew.bat build
```

### Linux / macOS

```bash
chmod +x gradlew
./gradlew build
```

### Clean Build

```powershell
.\gradlew.bat clean build
```

## Build Outputs

After a successful build, the generated artifacts are placed in `build/libs/`:

- `build/libs/held-item-glow-1.1.0+mc1.21.11.jar` — Remapped production mod JAR (ready to drop into `.minecraft/mods/`)
- `build/libs/held-item-glow-1.1.0+mc1.21.11-sources.jar` — Remapped sources JAR

## Configuration Details

Key build settings are stored in `gradle.properties`:

```properties
minecraft_version=1.21.11
loader_version=0.20.1
mod_version=1.1.0
maven_group=com.zyphoplays.helditemglow
archives_base_name=held-item-glow
fabric_api_version=0.141.7+1.21.11
modmenu_version=17.0.0
```

`build.gradle` uses:
- Plugin: `net.fabricmc.fabric-loom-remap` version `1.19-SNAPSHOT` (resolves `net.fabricmc:fabric-loom:1.19.7`)
- Mappings: `loom.officialMojangMappings()`
- Repositories: Fabric Maven, Maven Central, Gradle Plugin Portal, and `https://maven.terraformersmc.com/releases/` for Mod Menu.

## Troubleshooting

### Error: `Dependency requires at least JVM runtime version 25. This build uses a Java 21 JVM.`
Fabric Loom `1.19.7` requires Java 25 at build time. Ensure `JAVA_HOME` (or your system `PATH`) points to a **JDK 25** installation when invoking Gradle:

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
.\gradlew.bat build
```

### Mod Menu Dependency Resolution
`ModMenuIntegration.java` compiles against `com.terraformersmc:modmenu:17.0.0` via `modCompileOnly`. If TerraformersMC Maven is unreachable, ensure you have internet connectivity or a populated Gradle cache.
