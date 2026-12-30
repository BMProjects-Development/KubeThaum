# Pack scripting with KubeThaum 1.4

[Русский](api-ru.md) · [Research](guide-en.md) · [Recipes](recipes-en.md) · [Home](../README.md)

[Registries](#registries) · [Data maps](#maps) · [Players](#players) · [Events](#events) · [Magic](#magic) · [Compatibility](#compat)

Save examples as UTF-8 files in `kubejs/server_scripts/`. Use namespaced IDs. Reopen the world or restart the server for registry changes. Use `/reload` for maps, recipes and handlers. Check `logs/latest.log` for native codec errors.

<a id="registries"></a>

## Register a scan and an aspect

Use `ServerEvents.registry('thaumaturge:<kind>', callback)` with `create(id).json(object)`. Chain `.merge(object)` for a shallow field update. The native codec validates the result. For references to entries that load together, use `ThaumData.registry(generator, kind, id, object)`. This generates a registry file and defers decoding until the world loads. Use `after_mods` to replace an existing file in full. Keep partial edits of research in `ThaumaturgeEvents.research`.

```js
ServerEvents.registry('thaumaturge:aspect', e => {
  e.create('pack:glacies').json({
    tag: 'glacies', color: 0xAADDFF, texture: 'minecraft:textures/item/snowball.png'
  })
})
ServerEvents.generateData('before_mods', e => {
  ThaumData.registry(e, 'scan', 'pack:ice', {
    key: 'pack:scanned_ice', items: ['minecraft:blue_ice']
  })
})
```

The scan grants the flag `pack:scanned_ice`. Use it as a parent in research. [Frost](../examples/standalone/08_registries/server_scripts/frost.js) shows all 13 formats. Pick one definition per ID.

| Kind | Fields and use |
| --- | --- |
| `aspect` | `tag, color, texture`. Compound aspects take two IDs in `components`. |
| `research_category` | Tab with `icon, background, formula, index`. |
| `research_entry` | `category, name, icons, column, row, stages`, optional `parents`. |
| `scan` | `key` plus `items`, `blocks` or `entities` with IDs or tags. |
| `blueprint` | `x_size, y_size, z_size, keys, pattern`. Nested rows by layer, top first. |
| `pech_trade` | `trades` with `tier` 1–5 and `result`. Replace forager, mage or stalker to affect existing trades. |
| `spell_part` | `behavior, icon, research, vis, complexity`. Requires a registered behavior type. |
| `spell_affinity` | Use the aspect ID. Set `vis, complexity, entity, block, imbue`. |
| `instability_outcome` | Weighted mishap with `weight, effect`. |
| `labyrinth_encounter` | Boss definition with `type, entity, name, announcement, reward`. |
| `labyrinth_room` | `templates, sockets`, optional `weight, max_per_maze`. |
| `labyrinth` | `size, rooms, guardians, encounters, gameplay`. Reference real room pools. |
| `obelisk_site` | `template, behavior, labyrinths`. Site placement needs world generation rules. |

<a id="maps"></a>

## Rebalance items and mobs

`ThaumData.add(e, map, key, value)` uses native merging across packs. `replace` has the same arguments and overrides lower packs for that key. `remove(e, map, key)` removes the assignment. Keys are IDs or `#namespace:tag`. In one stage the last write for a key wins. For repeated furnace additions use the [furnace helpers](recipes-en.md). A removed base aspect assignment can still be inferred from recipes. Biome changes affect newly generated aura.

```js
ServerEvents.generateData('after_mods', e => {
  ThaumData.add(e, 'warp', 'minecraft:blue_ice', {amount:3})
  ThaumData.remove(e, 'warp', 'minecraft:stone')
  ThaumData.replace(e, 'base_aspects', 'minecraft:blue_ice', [{aspect:'thaumaturge:aqua', amount:6}])
  ThaumData.replace(e, 'entity_aspects', 'minecraft:cow', [{aspect:'thaumaturge:terra', amount:9}])
  ThaumData.replace(e, 'aura_modifier', 'minecraft:plains', {value:0.4})
  ThaumData.replace(e, 'biome_aspects', 'minecraft:plains', ['thaumaturge:aer'])
  ThaumData.replace(e, 'champion_whitelist', 'minecraft:zombie', 5)
  ThaumData.replace(e, 'tainted_profile', 'minecraft:cow', {hunts_animals:true})
  ThaumData.replace(e, 'spell_focus', 'minecraft:emerald', {complexity:20, depth:4})
  ThaumData.replace(e, 'trim_bonus', 'minecraft:iron', {vis_discount:1})
  ThaumData.replace(e, 'trim_material', 'thaumaturge:aer', 'thaumaturge:essentia_crystal/aer')
  ThaumData.replace(e, 'smelter_stats', 'thaumaturge:smelter_basic', {efficiency:0.9, smelt_interval:15})
  ThaumData.replace(e, 'infusion_matrix_upgrade', 'minecraft:gold_block', {stability:0.1})
  ThaumData.replace(e, 'infusion_pedestal', 'thaumaturge:pedestal_ancient', {cost:-0.01})
  ThaumData.replace(e, 'infusion_pillar_set', 'thaumaturge:pillar_ancient', {cycle_time:2})
  ThaumData.replace(e, 'golem_accessory', 'minecraft:feather', {accessory:'thaumaturge:bowtie'})
  ThaumData.replace(e, 'infernal_bonus', 'minecraft:andesite', [{items:'minecraft:gold_nugget', chance:0.3}])
})
```

Each line works independently. In `base_aspects` and `entity_aspects`, omitting `amount` gives one unit of the aspect. Use positive aspect amounts, warp 1–500, champion chance 0–100, and smelter efficiency 0–1. `cycle_time` adjusts ticks, `cost` the cost multiplier and `stability` the recovery rate. Pedestals and pillar sets need native blocks. A focus map supplies limits, a golem accessory map needs an existing accessory. Holder references and tags resolve during data loading.

<a id="players"></a>

## Change one player’s progress

Use `ThaumProgress` in server scripts. Here `p` is the player, `id` a research ID, `n` an integer. The example grants observation points when completing Metallurgy. The completion hook fires before the change, so another listener could still cancel it. Use a later check for irreversible rewards.

```js
ThaumProgress.require('thaumaturge:metallurgy', p => p.experienceLevel >= 5)
ThaumaturgeEvents.researchCompleted(e => {
  if (String(e.research()) === 'thaumaturge:metallurgy') {
    ThaumProgress.addKnowledge(e.player(), 'observation', 'thaumaturge:alchemy', 4)
  }
})
```

| ThaumProgress method | Behavior |
| --- | --- |
| `status(p,id)`, `isKnown(p,id)`, `isComplete(p,id)` | State or boolean checks. `known(p)` and `completed(p)` list IDs. |
| `stage(p,id)`, `stageCount(p,id)`, `hasReachedStage(p,id,n)` | Current index, number of stages and threshold check. Unknown entries can have index −1. |
| `canUnlock(p,id)`, `canAdvance(p,id)` | Check parents and unlock rules or the current stage requirements. Events can still veto. |
| `require(id, p => boolean)` | Additional server condition. All registered rules must pass. Reload to replace them. |
| `unlock(p,id)`, `advance(p,id[,check])` | Learn the entry or advance. Default `true` checks and consumes requirements. `false` bypasses them. |
| `setStage(p,id,n)`, `complete(p,id)` | Jump to an intermediate stage (1 through count−1), or force completion. Use advance for normal play. |
| `forget(p,id)`, `revoke(p,id)` | Forget one entry, or also remove dependent research. |
| `grant(p,id)`, `prepare(p,id)` | Complete prerequisites and the entry, or only prerequisites and reopen the entry. |
| `completeCategory(p,category)`, `grantAll(p)`, `reset(p)` | Administrative operations. Reset clears progress and reapplies automatic unlocks. Back up the world. |
| `hasFlag(p,id,flag)`, `addFlag(p,id,flag)`, `removeFlag(p,id,flag)` | Entry markers `page`, `research`, `popup`. Scan keys remain separate progress IDs. |
| `knowledge(p,type,category)`, `knowledgePoints(p,type,category)` | Levels or raw points. One level takes 16 observation or 32 theory points. Category ID or `null` for uncategorized points. |
| `addKnowledge(p,type,category,n)`, `setKnowledgePoints(p,type,category,n)` | Signed delta or absolute total in raw points. Total must stay nonnegative. A veto or no change returns false. |

<a id="events"></a>

## Gameplay events

Use `ThaumaturgeEvents.name(e => { ... })`. Each example below is a separate rule. Only rows with **cancel** accept `e.cancel()`, which stops the callback. Avoid repeating a triggering operation from its handler. All events run on the server. For consistent workbench previews install the same cost handler in `client_scripts` too.

```js
ThaumaturgeEvents.researchUnlocked(e => console.info(String(e.research())))
ThaumaturgeEvents.researchStageAdvanced(e => console.info(e.newStage()))
ThaumaturgeEvents.researchCompleted(e => console.info(e.player().username))
ThaumaturgeEvents.knowledgeGained(e => { if (e.amount > 100) e.cancel() })
ThaumaturgeEvents.infusionCrafted(e => {
  if (e.result.id === 'minecraft:iron_ingot') e.result = Item.of('minecraft:gold_ingot')
})
ThaumaturgeEvents.crucibleCrafted(e => console.info(e.result.id))
ThaumaturgeEvents.crucibleDecompose(e => { if (e.item.id === 'minecraft:nether_star') e.cancel() })
ThaumaturgeEvents.arcaneCraftCost(e => { e.auraVis = Math.ceil(e.auraVis * 0.9) })
ThaumaturgeEvents.spellCast(e => { e.visCost = Math.max(1, e.visCost) })
ThaumaturgeEvents.spellCasted(e => console.info(e.styleName))
ThaumaturgeEvents.spellEffect(e => { e.power = Math.min(e.power, 4) })
ThaumaturgeEvents.spellNode(e => { if (e.targets.size() > 12) e.cancel() })
ThaumaturgeEvents.scriptedSpell('pack:ice', e => { if (!e.caster) e.stop() })
ThaumaturgeEvents.spellInscribe(e => { if (e.complexity > 80) e.cancel() })
```

| Event | Context and changes |
| --- | --- |
| `researchUnlocked`, `researchCompleted`, `researchStageAdvanced` **cancel** | Call `player()` and `research()`. Stage changes also have `previousStage()` and `newStage()`. |
| `knowledgeGained` **cancel** | `player, type, category, amount` before applying the delta. |
| `infusionCrafted` | `level, pos, player, catalyst, result`. Player may be null. Assign a new result. |
| `crucibleCrafted` | Read `player, pos, result, aspects` after crafting. |
| `crucibleDecompose` **cancel** | `player, pos, item`. Assign an array of aspect amounts to `aspects`. |
| `arcaneCraftCost` | `player, recipe, paidFromWand`. Set `wandCentivis, crystals, auraVis, affordable`, or call `free()`. |
| `spellCast` **cancel**, `spellCasted` | `entity, focus, spell, styleName`. Only the pre-cast hook changes `power, visCost`. |
| `spellEffect`, `spellNode` **cancel** | `context, caster, part, aspect, level`. Effects expose `target` and mutable `power`. Nodes expose `targets.keepIf(t => ...)`. |
| `scriptedSpell(key, handler)` | Only a scripted behavior with that key triggers it. Use `targets, power, setStat(id,value), stop(), proceedLater(ticks)`. |
| `spellInscribe` **cancel** | `player, pos, focus, spell, summary, complexity, xp` before payment. |

<a id="magic"></a>

## Check magic during gameplay


```js
ThaumaturgeEvents.researchUnlocked(e => {
  const p = e.player()
  const pos = p.blockPosition()
  console.info(Aura.getVis(p.level, pos))
  console.info(Warp.getActualWarp(p))
  console.info(Taint.isTainted(p.level, pos))
  console.info(Scanning.itemAspects(Item.of('minecraft:blue_ice')))
  console.info(WandVis.getVis(p.mainHandItem, 'thaumaturge:aer'))
  const crystal = Essentia.crystal('thaumaturge:aer', 1)
  console.info(Essentia.crystalAspect(crystal))
})
```

These are direct calls. There are no separate scan, aura, taint or warp events. Use server-side actions for mutations. In the table `pos` is a block position, `face` a direction, `a` an aspect ID, `n` an amount and `stack` an item stack.

| Call | Use |
| --- | --- |
| `Aura.getFlux(level,pos)`, `Aura.drainVis(level,pos,n,simulate)` | Read flux or drain vis. Pass true to simulate. |
| `Warp.addWarp(p,n,type)`, `Taint.isNearTaintSeed(level,pos)` | Warp pools are `temporary`, `normal` and `permanent`. Check for a nearby seed. |
| `Scanning.isStillScannable(p,target)`, `Scanning.scan(p,target)` | Check or scan a block position, entity or stack. |
| `WandVis.setVis(stack,a,n)`, `addVis(stack,a,n)`, `withVis(stack,a,n)` | Use centivis. The first two mutate the stack, the last returns a copy. |
| `Essentia.contents(level,pos,face)`, `amount(level,pos,face,a)`, `insert` / `extract(level,pos,face,a,n)` | Inspect or change compatible jars and containers. Check the actual amount moved. |
| `Essentia.fillItem(stack,a,n)`, `drainItem(stack,a,n)` | Use the returned `resultingStack()` and `amountMoved()`. |

<a id="compat"></a>

## Using both addons

With KubeJS Thaumaturge 1.0.0 installed, its event bridge, server registries and shared magic bindings are used once. KubeThaum adds `research` to that group and supplies the combined recipe schemas, including runic augments. Use `ThaumProgress` and `ThaumData` for scripts that should also work without the addon. Its `Research` and `ThaumaturgeData` names and startup builders for jars, golem parts and wand parts belong to the separate addon. Choose one writer for each generated file. Avoid duplicating handlers across files. The research checker only evaluates research callbacks.

The optional addon requires NeoForge 26.1.2.122 or newer.
