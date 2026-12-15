# Asset provenance and redistribution

## P04 original procedural pixel-art prototype

- Source: `engine-gdx/src/main/java/com/valuetodays/rpgnext/gdx/StoryArt.java` and `engine-gdx/src/main/resources/content/story-art.properties`.
- Author/source: AI-assisted original implementation for RPG Next, 2026-12-15; no third-party art files, game extraction, copied sprites or reference downloads used.
- Distribution: generated textures are produced at runtime from project source; distributed with the project on its applicable terms. No independent third-party asset license is required by this implementation. This does not claim ownership of unrelated assets.
- Modification: procedural 32×32 tiles, 32×64 character sprites, chest/portal icons, four palettes and direction/step variants.
- Font: runtime uses locally installed Windows fonts; no proprietary font file is included or redistributed. Installed-font coverage and appearance remain unverified.
- Audio: no imported assets yet.

Future imported assets must have verified use/modification/redistribution rights and entries here before commit, including required attribution and license text. Do not use ripped commercial game assets.

## P04 original procedural audio

- Source: `engine-gdx/src/main/java/com/valuetodays/rpgnext/gdx/StoryWave.java`.
- AI-assisted original note sequences and synthesized waveforms, 2026-12-15. No third-party composition, recording, sample pack or copied soundtrack used.
- Six short looping motifs and eleven synthesized effects; mono 22,050 Hz signed 16-bit PCM. Generated in a temporary directory at startup, disposed and cleaned on normal exit; no audio files imported. Distributed with project source on applicable terms.
- No external asset license required by this implementation. Actual listening quality and Windows audio device behavior remain unverified.
