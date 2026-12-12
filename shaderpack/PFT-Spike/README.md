# PFT-Spike

A minimal Iris shader pack for testing the `pft_*` uniforms that PhoenixCore adds to Iris.

Copy the whole `PFT-Spike` folder into the game's `shaderpacks` folder (for the dev client:
`run-1211/shaderpacks`), then pick it in Video Settings > Shader Packs.

Look at the top-left corner:
- square 1 pulses between black and white (`pft_pulse`)
- square 2 is green at full health, red when hurt (`pft_health`)
- square 3 is black in the normal world and brighter in each Conflux dimension (`pft_discipline`)

Inside a Conflux dimension the pack paints a sky for the discipline (void, phoenix, sculk, sealed), taking over from the mod's own sky shaders.

The log should contain `[PFT shaders] Added the pft_* uniforms to Iris` once the pack is loaded.
