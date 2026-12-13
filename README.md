# Oculus 26.4 port - sources

Unofficial port of Oculus / Iris to Minecraft 26.4 (NeoForge). LGPL-3.0-only.

## Layout
* iris-src/            upstream Iris 26.4 sources (modified: modId "oculus", branding, NeoForge-only modules)
* build-tools/         toolchain used for the hand-rolled build
  * AwPatch.java       applies iris.accesswidener + interface_injections.json to the Minecraft jar (compile time)
  * AtGen.java         converts the access widener to a NeoForge access transformer
  * Unlzma.java        decompresses the NeoForge binpatch bundle
  * compile.ps1        javac all source sets
  * package.ps1        builds the release jar
  * neoforge.mods.toml mod metadata used in the release jar
  * gen-src/           generated BuildConfig classes

## Rebuild requirements
* JDK 25
* Minecraft 26.4 client jar (official, deobfuscated)
* NeoForge 26.4.0.0-beta installer (for the client binpatches + libraries)
* Sodium 0.9.4+mc26.4, fabric-loader 0.20.1, glsl-transformer 3.0.0-pre3, jcpp 1.4.14, antlr4-runtime 4.13.1, mixin 0.17.5

The manual build is used because the NeoForge Maven repository is unreachable from the build machine; MDG/Gradle based builds cannot resolve net.neoforged:neoform-runtime.