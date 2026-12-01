# Codex 32x32 barrel art (source)

The user asked OpenAI Codex for original 32x32 barrel textures in four themes on 30 Nov 2026 (arcane, sci-fi, wooden,
steampunk) and chose **Sci-fi** for Valier Tweaks 2.4.4. Codex drew them with its own script, `make_textures.py`.
That script places every pixel in code. It reads no images, image model, fonts or asset packs; see
`SCI-FI/NOTES.md`, `palette.json` and `validation.json` (sizes, masks and SHA-256 of each PNG).

- `SCI-FI/`: the layers. For each barrel face, `*_body.png` (the face without its frame) and `*_frame.png` (the
  4 px frame in neutral greys). The controller faces are in their finished colours.
- `overview.png`: Codex's comparison of the four themes. Only Sci-fi is used.
- The build never runs Codex's script. `tools/codex_skins.py` turns the layers into the game textures: it recolours
  the frame greys into each of the 8 tiers' metals and copies the controller faces.

The other three themes aren't kept here; they're in the user's `C:\Minecraft\GTNH\art-incoming\32x32\`.
