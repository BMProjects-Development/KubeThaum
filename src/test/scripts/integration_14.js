// Verify native dispatch, targeted listeners and mutable results through Rhino.
function hit14(name) { Java.loadClass('org.bmp.kubethaum.IntegrationSmoke').hit(name) }
ServerEvents.generateData('after_mods', e => {
  ThaumData.add(e, 'warp', 'minecraft:blue_ice', { amount: 1 })
  ThaumData.remove(e, 'warp', 'minecraft:blue_ice')
  ThaumData.replace(e, 'warp', 'minecraft:blue_ice', { amount: 3 })
  ThaumData.add(e, 'warp', 'minecraft:stone', { amount: 2 })
  ThaumData.remove(e, 'warp', 'minecraft:stone')
  ThaumData.replace(e, 'base_aspects', 'minecraft:blue_ice', [{ aspect: 'pack:glacies', amount: 6 }])
  ThaumData.replace(e, 'entity_aspects', 'minecraft:cow', [{aspect:'thaumaturge:terra', amount:9}])
  ThaumData.replace(e, 'base_aspects', 'minecraft:cyan_concrete', [{aspect:'pack:glacies'}])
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
  let errors = 0
  try { ThaumData.add(e, 'warp', 'minecraft:stone', { amount: 501 }) } catch (error) { errors++ }
  try { ThaumData.remove(e, 'missing_map', 'minecraft:stone') } catch (error) { errors++ }
  try { ThaumData.add(e, 'entity_aspects', 'minecraft:cow', [{aspect:'bad id', amount:0}]) } catch (error) { errors++ }
  try { ThaumData.replace(e, 'infernal_bonus', 'minecraft:andesite', [{items:'minecraft:stick', chance:2}]) } catch (error) { errors++ }
  try { ThaumData.registry(e, 'unknown', 'pack:bad', {}) } catch (error) { errors++ }
  try { ThaumData.registry(e, 'aspect', 'pack:bad', {}) } catch (error) { errors++ }
  if (errors !== 6) throw new Error('Data map validation failed')
  ThaumData.replace(e, 'warp', 'minecraft:amethyst_shard', { amount: 4 })
})
ServerEvents.recipes(e => {
  e.recipes.thaumaturge.infusion_patch(
    { 'minecraft:damage': 0 }, 'minecraft:iron_pickaxe', ['minecraft:iron_ingot'], { 'thaumaturge:ordo': 2 }
  ).instability(1).research('kubejs:basic_metallurgy').id('kubethaum:repair')
  e.recipes.thaumaturge.arcane_workbench_shapeless(
    'minecraft:packed_ice', ['minecraft:ice'], 3
  ).showNotification(false).id('kubethaum:freeze')
})

ThaumProgress.require('pack:copy_source', player => false)
ThaumaturgeEvents.researchUnlocked(e => {
  if (String(e.research()) !== 'pack:blocked') return
  const p = e.player()
  if (ThaumProgress.isKnown(p, 'pack:blocked')) throw new Error('Already unlocked')
  const pos = p.blockPosition()
  const vis = Aura.getVis(p.level, pos)
  Aura.drainVis(p.level, pos, 1, true)
  if (Aura.getVis(p.level, pos) !== vis) throw new Error('Simulated drain changed aura')
  Warp.getActualWarp(p)
  Taint.isTainted(p.level, pos)
  if (Scanning.itemAspects(Item.of('minecraft:blue_ice')).totalAmount() !== 6 ||
      Scanning.itemAspects(Item.of('minecraft:cyan_concrete')).totalAmount() !== 1) throw new Error('Aspect index')
  const wand = Item.of('thaumaturge:wand')
  if (WandVis.setVis(wand, 'thaumaturge:aer', 12) !== 12 || WandVis.addVis(wand, 'thaumaturge:aer', -5) !== 7) throw new Error('Wand vis')
  const filled = Essentia.fillItem(Item.of('thaumaturge:jar_normal'), 'thaumaturge:aer', 3)
  if (filled.amountMoved() !== 3 || Essentia.drainItem(filled.resultingStack(), 'thaumaturge:aer', 2).amountMoved() !== 2) throw new Error('Jar transfer')
  WandVis.getVis(Item.of('minecraft:stick'), 'thaumaturge:aer')
  if (String(Essentia.crystalAspect(Essentia.crystal('thaumaturge:aer', 1))) !== 'thaumaturge:aer') throw new Error('Crystal round trip')
  hit14('unlock')
  e.cancel()
})
ThaumaturgeEvents.researchCompleted(e => {
  if (String(e.research()) === 'pack:blocked') { hit14('complete'); e.cancel() }
})
ThaumaturgeEvents.researchStageAdvanced(e => {
  if (String(e.research()) === 'pack:blocked' && e.newStage() === 1) { hit14('advance'); e.cancel() }
})
ThaumaturgeEvents.knowledgeGained(e => {
  if (e.amount === 77) { hit14('gain'); e.cancel() }
})
ThaumaturgeEvents.infusionCrafted(e => { hit14('infusion'); e.result = Item.of('minecraft:diamond') })
ThaumaturgeEvents.crucibleCrafted(e => { if (e.result.id === 'minecraft:stick') hit14('craft') })
ThaumaturgeEvents.crucibleDecompose(e => { hit14('melt'); e.cancel() })
ThaumaturgeEvents.arcaneCraftCost(e => { hit14('cost'); e.free() })
ThaumaturgeEvents.spellCast(e => { hit14('cast'); e.power = 4; e.cancel() })
ThaumaturgeEvents.spellCasted(e => { if (e.spell) hit14('casted') })
ThaumaturgeEvents.spellEffect(e => { hit14('effect'); e.power = 2; e.cancel() })
ThaumaturgeEvents.spellNode(e => {
  e.targets.keepIf(target => !target.isEntity())
  hit14('node')
  e.cancel()
})
ThaumaturgeEvents.scriptedSpell('pack:ice', e => { hit14('scripted'); e.stop() })
ThaumaturgeEvents.spellInscribe(e => { hit14('inscribe'); e.cancel() })
