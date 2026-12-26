# Credits

## God Wand art

Art from God Wand by HyIsNoob, used with the author's permission.

God Wand's assets are All Rights Reserved and may only be reused with the author's explicit written
permission. That permission is recorded in [`docs/permissions/godwand.md`](docs/permissions/godwand.md):
the project owner states he is HyIsNoob, God Wand's author, and permits Project Zero to use God Wand's
art, sounds and code (2026-12-07).

Files (changes: renamed, and the falling-blade sheet cropped into three single blades):

| Our file | From God Wand | Used for |
|---|---|---|
| `assets/projectzero/textures/godwand/vfx/impact_frame_0..3.png` | `textures/vfx/impact_frame_0..3.png` | Impact frames when ultimates and full-charge spells land |
| `assets/projectzero/textures/godwand/misc/golden_blade_0..2.png` | `textures/misc/sword_rain.png` (cropped) | Blade Rain and Hanging Armory's falling blades |
| `assets/projectzero/shaders/core/gw_bluered.fsh/.vsh/.json` | `shaders/core/godwand_bluered.*` | Erasure's spheres, singularities, the sky rift, pillars, drill cone, golden ripples (`VoidFx`) |

The shader is ported from Minecraft 1.21.11 to 1.21.1: its uniform blocks became plain uniforms, the time
uniform is set by `VoidFxRenderer`, and the GALAXY effect's slit tapers to points at both ends. The
client option `godWandArt` (projectzero-client.toml) switches the textures back to our own art. No other
God Wand code, sounds, models, names or branding are used; the terrain behaviour of our spells is our own
code written to match what God Wand's spells do.

## Hit sounds

The combat sounds in `assets/projectzero/sounds/combat/` are mixed by `tools/sounds/hits.py` from our own synthesis and
recordings from "Impact Sounds" and "RPG Audio" by [Kenney](https://kenney.nl), CC0 1.0 (no credit required).
