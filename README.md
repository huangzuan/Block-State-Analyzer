# Block State Analyzer
![Minecraft Versions](https://img.shields.io/badge/Minecraft-1.20.1_to_1.21.1-brightgreen)
![Mod Loaders](https://img.shields.io/badge/Loader-Fabric%20%7C%20Quilt-blue)
![License](https://img.shields.io/badge/License-MIT-yellow.svg)

Block State Analyzer is a client-only diagnostic mod for Minecraft on Fabric and Quilt.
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

- Minecraft 1.20.1 through 1.20.6, 1.21, or 1.21.1
- Fabric Loader or Quilt Loader for your Minecraft version
- Java 17 for Minecraft 1.20.1 through 1.20.4, or Java 21 for 1.20.5 through 1.21.1

## Build

Run this command from the project directory:

```sh
./gradlew build
```

The distributable JAR is created at:

```text
build/libs/block-state-analyzer-0.2.jar
```

## Installation

Copy the same JAR into the `mods` folder of any supported Fabric or Quilt instance,
then start the client. No server installation is required. If Mod Menu is installed,
it displays the icon bundled with the mod.

## License

This project is released under the MIT License. See [LICENSE](LICENSE).
