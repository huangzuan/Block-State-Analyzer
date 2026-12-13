# Block State Analyzer
![Minecraft Version](https://img.shields.io/badge/Minecraft-1.20.4-brightgreen)
![Mod Loader](https://img.shields.io/badge/Loader-Fabric-blue)
![License](https://img.shields.io/badge/License-MIT-yellow.svg)
[![Modrinth](https://img.shields.io/badge/Modrinth-Visit-1bd96a?logo=modrinth&logoColor=white)](https://modrinth.com/mod/death_back)

Block State Analyzer is a client-only diagnostic mod for Minecraft 1.20.4 on Fabric.
It reports how many blocks and block states are registered by each mod namespace.
This is useful when investigating unusually high memory usage during startup.

The mod only reads registry and block-state metadata. It does not change worlds,
blocks, resource packs, rendering, or save data. It has no Fabric API dependency and
does not use mixins.

## Features

- Counts all registered blocks and block states.
- Groups block and state counts by registry namespace.
- Lists the 100 blocks with the most states.
- Records each block's properties, values, and calculated property combinations.
- Logs a compact summary to `latest.log`.

## Report

After the client starts, the mod writes `blockstates-report.json` to the Minecraft
instance directory. The report contains the totals, namespace summary, complete
block list, and top-100 list.

## Requirements

- Minecraft 1.20.4
- Fabric Loader 0.20.1 or newer
- Java 17 or newer

## Build

Run this command from the project directory:

```sh
./gradlew build
```

The distributable JAR is created at:

```text
build/libs/block-state-analyzer-0.1.jar
```

## Installation

Copy the JAR into the `mods` folder of a Minecraft 1.20.4 Fabric instance, then
start the client. No server installation is required.

## License

This project is released under the MIT License. See [LICENSE](LICENSE).
