# Scrolls SMP FX for Minecraft 1.21.11

Fabric client mod. Visuals only: it never changes gameplay and never shows anything a player without it could not see.

## Build

Fabric Loom, official Mojang mappings, Java 21. With a system Gradle:

```
gradle build
```

The jar is `build/libs/scrollsfx-<version>.jar`.

## Layout

```
src/main/java/dev/scrollsmp/fx/
  FxCore.java     decodes server messages, drives the clock
  proto/          wire format
  show/           clocks
  config/         settings (config/scrollsfx.json, /scrollsfx in game)
  render/         renderer-independent drawing API
  shattering/     the effects, plain Java
  mc/             everything that touches Minecraft
src/dev/          development driver, never part of the release jar
```
