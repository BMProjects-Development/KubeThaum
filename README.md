# KubeThaum

Customize **Thaumaturge** with KubeJS: write your own research, shape your
modpack's progression, and add or rebalance magical recipes in JavaScript.

[Download](https://www.curseforge.com/minecraft/mc-mods/kubethaum/files/all)
· [Examples](examples)
· [What's changed](changelogs/README.md)
· [Report an issue](https://github.com/BMProjects-Development/KubeThaum/issues)

## What you can do

| Feature | In your modpack |
| --- | --- |
| **Research** | Create your own Thaumonomicon tabs and entries, connect them into a progression tree, or edit existing research. |
| **Stages** | Set item requirements, knowledge rewards, research notes, warp, and additional pages. |
| **Recipes** | Add crucible, arcane workbench, infusion, runic shielding, and Salis Mundus recipes. Adjust costs and ingredients, or lock recipes behind research. |
| **Player progress** | Check requirements, grant stages and award knowledge to individual players. |
| **Data and events** | Add scans, rebalance aspects, adjust vis costs and respond to spells. |
| **Furnace bonuses** | Choose bonus items, quantities, and chances for the infernal furnace. |
| **Script checking** | Run `/kubethaum check` to find research errors before reopening the world. |

## Getting started

1. Install KubeThaum, Thaumaturge, KubeJS and their dependencies on both the server and the client. The separate KubeJS Thaumaturge addon is optional.
2. Pick a guide below or copy an [example](examples). Put research and recipe
   scripts in `kubejs/server_scripts/`, and translations in `kubejs/client_scripts/`.
3. Reopen the world to apply research. For recipe changes, run `/reload`.

KubeJS updates are accepted without an upper version limit. Install a version
that matches your Minecraft and NeoForge versions.

KubeThaum 1.4.1 supports Thaumaturge 1.1.x and 1.2.0. If you use Thaumic Tracker 1.1,
stay on Thaumaturge 1.1.x until a compatible Tracker release is available.

Start with the [Frost example](examples/standalone/08_registries) to explore data-driven content.

## Guides

| Topic | Русский | English |
| --- | --- | --- |
| Research and progression | [Исследования](docs/guide-ru.md) | [Research](docs/guide-en.md) |
| Recipes and processing | [Рецепты](docs/recipes-ru.md) | [Recipes](docs/recipes-en.md) |
| Player API, events and data | [API и события](docs/api-ru.md) | [API and events](docs/api-en.md) |
