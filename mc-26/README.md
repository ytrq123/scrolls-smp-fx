# Scrolls SMP FX for Minecraft 26.x

Same mod for Minecraft 26.1 to 26.3. The effect code under `src/main` is shared with `../mc-1.21.11`
(`./sync-shared.sh` copies it over); `src/mc/<line>` holds the Minecraft-facing code of each version line.

## Build

Java 25, Fabric Loom:

```
gradle build -Pline=26.3 -Pmc=26.3 -PmcRange=26.3 -PjarLabel=26.3 -PfabricApi=0.169.0+26.3
gradle build -Pline=26.2 -Pmc=26.2 -PmcRange=26.2 -PjarLabel=26.2 -PfabricApi=0.161.1+26.2
gradle build -Pline=26.1 -Pmc=26.1.2 -PmcRange=">=26.1 <=26.1.2" -PjarLabel=26.1-26.1.2 -PfabricApi=0.155.4+26.1.2
```
