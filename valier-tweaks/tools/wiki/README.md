# The web wiki

`python -I tools/wiki/build_wiki.py` writes the site to `build/wiki` (plain files, no server needed) and checks every link and picture. It exits 1 when something is wrong.

| From | Comes |
| --- | --- |
| `src/.../guidenh/_en_us`, `quests/*.json`, `README.md` | Machine pages, lessons, details. Change them there |
| `docs/wiki/tutorial`, `howto`, `pages`, `home.md` | What is written for the web only |
| `tools/wiki/processes.py` | What each machine takes and gives, and the chains |
| `docs/wiki/data`, `docs/wiki/icons` | Exported from the game |

For a new version: run `valiertweaks selftest all:wikiexport` on a test server (writes `wiki-items.json` and `wiki-flows.json`) and the dev client with `-PvalierPictures=wiki` for the icons, then
`build_wiki.py --collect <folder of the two files> --icons <folder>`, and set `docs/wiki/version.txt`. Pages named in `docs/wiki/soon.txt` ("page version" a line) say that the server does not have them yet; at go-live take out that version's lines and the same words in `home.md`.

In the pages: `{{chain id}}`, `{{machines id id}}`, `{{resources A, B}}`, `{{recipe item}}`, `{{lessons prefix*}}`, `{{readme Chapter}}`, `{{flow A | @Provide | pipe | @Request | B}}`, `{{@Pull}}`, and `[text](lesson:key)`.

Items of other mods are shown by name only: the site is public, and their pictures aren't ours.

## Publishing

Public since 31 Dec 2026: https://eggonomicon.github.io/GTNH_Mods/ , from the branch `gh-pages` of Eggonomicon/GTNH_Mods. That branch holds only the finished site: clone it, replace its files with those of `build/wiki` (keep `.nojekyll`), commit and push. GitHub needs about a minute. Never push source with it.
