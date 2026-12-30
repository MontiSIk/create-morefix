# MoreFix

Building improvements and compatibility fixes for Create on Minecraft 1.21.1 / NeoForge.

- **Pipes inside supports:** combine Create, Create Encased and Copycats fluid pipes with Create Deco supports. Place either part first, keep native fluid transport and materials, and rotate the support independently with a wrench or Create's rotation menu.
- **Catwalks and railings:** six-way placement with embedded railings that follow the catwalk's orientation.
- **Ladder attachments:** add either an upright ordinary support or railings with right-click while keeping the ladder climbable. Supports and railings cannot be combined in one ladder, and support wedges cannot be installed inside ladders. Supports all registered vanilla, Create, Create Deco and Copycats ladder variants, with their materials and orientations preserved.
- **Storage and boilers:** horizontal fluid tanks, vertical item vaults and vertical Steam 'n' Rails locomotive boilers, including supported variants.
- **Connected textures:** casings, metals, stone, glass and panes. Hold Ctrl during placement. You can rebind the key.
- **Copycat materials:** improved bars and panel-backed grates, small-part visibility, glass connections, and preservation of materials in schematics, previews and resource lists.
- **Mechanisms and sublevels:** a horizontal output shaft for gantry carriages; moving docking ports and automatic assembly of glued sublevel structures; Copycat-covered wireless links retain their settings, materials and signals.

[CurseForge](https://www.curseforge.com/minecraft/mc-mods/create-morefix) · [GitHub](https://github.com/MontiSIk/create-morefix) · [Contact on Discord](https://discord.com/users/307551324956917760)

## Requirements

[**MoreFix 0.5.22 beta**](https://www.curseforge.com/minecraft/mc-mods/create-morefix/files/10742466) requires **Minecraft 1.21.1, NeoForge 21.1.228+, Java 21 and Create 6.0.10**.

**Create Deco 2.1.3 and Copycats 3.0.4+ are optional.** Their integrations activate only when the respective addon is installed. Other integrations support Create Encased, Steam 'n' Rails, Forgematica, Sable 2.0.3 and Create: Simulated 1.3.0.

## Installing and updating

Back up your world. Close Minecraft and stop the server. Replace the old MoreFix JAR in the `mods` folder with the new file on both the client and the server. Keep only one version of MoreFix installed.

## What's new in 0.5.22

[Issue #1](https://github.com/MontiSIk/create-morefix/issues/1) — Plain casings now connect to matching encased shafts, cogwheels and fluid pipes in Create and Create Encased. Railway casings use the correct side and end textures. Small and large cogwheel sides join around the gear opening, and exposed shafts and pipe ports stay visible.

**Hold left Ctrl on both blocks.** Hold it when placing the plain casing and again when applying a casing to a mechanism. A casing placed without Ctrl keeps its border, even beside another encased mechanism.

**Upgrading from 0.5.19 or earlier** — Remove the old casing from the mechanism with a wrench and reapply it with Ctrl to enable the connection. If the plain casing was also placed without Ctrl, replace it while holding Ctrl.

## What's new in 0.5.19

- Embedded catwalk railings can use a material independent of the catwalk plate. Per-edge materials persist in saved data and Create schematics, follow native structure rotations and return the actual attached items when removed.
- Install ladder supports upright, independent of the clicked face.
- Allow either an ordinary support or railings in a ladder; reject support wedges and mixed attachments without consuming the item.
- Remove ladder attachments with Ctrl + wrench + right-click; survival players recover the attached items while the ladder and Copycat coating remain.
- Connected vertical andesite, copper, brass and iron railing sections use full opaque metal textures, including post collars and the top of the joined column. Isolated sections retain their original finish.
- Place ladder railings only on the left, right and back; reject occupied sides without consuming items.
- Remove overlapping faces at railing corners and join matching vertical posts, including a standalone railing below a ladder.

## What's new in 1.5.18

- Forgematica pastes belts with their complete data in one block command and resolves the controller within the new belt chain, retaining intermediate pulleys.
- Falling blocks are deferred until the supporting structure is pasted, then placed from the bottom upward at Forgematica's normal command rate. Unsupported blocks still fall normally afterward.

## What's new in 1.5.17

- Forgematica restores complete block-entity data and the original block state through server commands, preserving Copycat coatings and orientation without temporary picked blocks near the player.
- Moving docking joints retain their original anchors and orientation through world saves and reloads.
- Temporarily unloaded sublevels wait for their peers to reload; permanently removed sublevels still receive safe cleanup.
- Moving contraptions with docking ports send the exact controller position to clients, preventing pulley contraptions from disappearing after rejoining.

## What's new in 1.5.16

- Combined ladder, support and railing assemblies, including Copycat material preservation.
- The technical mod ID is now `morefix`, and the display name is **MoreFix**. Registry aliases load blocks and block entities from older worlds.
- Updated dependency ranges for newer Minecraft 1.21.1 addon releases.
- Corrected physical and visual alignment of docking ports on rotating bearings.
- Safe cleanup when a docked sublevel is removed, preventing updates to a nonexistent plot.

For **Forgematica server pasting with 1.5.17**, use **Place and clone** (`place_clone`) or **Place and data modify** (`place_data_modify`). MoreFix replaces the temporary placement or per-field restore with the exact block state and one complete NBT merge. The `none` mode still omits coatings. Pasting requires the appropriate server permissions.

## What's new in 1.5.15

- Optional Create Deco and Copycats dependencies, with conditional registration, client models and mixins.
- Create Deco supports on Copycat fluid pipes, preserving materials and native transport.
- A fix for invalid Copycats texture coordinates at atlas edges, including invisible small parts covered with zinc bars.

## Verification

MoreFix 0.5.22 passed 5,308 casing checks on Minecraft 1.21.1 with NeoForge 21.1.228, Create 6.0.10, Create Encased 1.10.1-fix1, Create Deco 2.1.3 and Copycats 3.0.4. The checks cover texture coordinates, the six faces of railway casings, and 16 in-world casing placements.

If a seam persists, include a screenshot, your mod versions and `logs/latest.log` in a [bug report](https://github.com/MontiSIk/create-morefix/issues). Check the log for private information before sharing it.

## Building from source

With the Modrinth App profile `Kriate` and JDK 21 on PATH, run `pwsh -File tools/build.ps1` from the project root. To override the defaults, use the example below.

The build script uses **Windows, PowerShell 7 and JDK 21**, with libraries from an installed Minecraft profile. A Gradle project is not provided yet.

Compile-time dependencies include Create, Create Deco, Copycats, Forgematica 0.4.2, MaFgLib 0.4.3, Sable 2.0.3 and Create: Simulated 1.3.0. Exact JAR names and library versions are listed in `tools/build.ps1`. Installed Create Encased and Steam 'n' Rails assets are needed for their additional models. Optional runtime dependencies are still needed to compile their integrations.

```powershell
pwsh -File tools/build.ps1 -Profile 'C:/Minecraft/Profiles/Kriate' -Libraries 'C:/Minecraft/Libraries' -Jdk 'C:/Program Files/Java/jdk-21.0.11'
```

The script builds `dist/create-more-fix-0.5.22-mc1.21.1.jar`. Its technical mod ID and resource namespace are `morefix`; a compatibility adapter handles older saved identifiers.

After building, run `pwsh -File tools/casing-qa.ps1 -WithCopycats -Encased 'C:/Minecraft/Mods/Create Encased-1.21.1-1.10.1-fix1.jar'` with your own path to the addon. The test creates a separate Minecraft instance under `build/casing`. Use `-CreateOnly` instead to test without addons.

Sources and model extensions are under `src/main`. Game dependencies, worlds, credentials and personal settings are excluded from this repository. Derived Create textures are generated locally from the user's installed Create assets.

## Credits and license

A project by **MontiSIk**, developed with substantial assistance from **OpenAI Codex**. Create and compatible addons belong to their respective authors. MoreFix's source code is licensed under **MIT**; see [LICENSE](LICENSE).
