// A frost-themed data pack. Copy only the entries you need and their dependencies.
ServerEvents.registry('thaumaturge:aspect', e => {
  e.create('pack:glacies').json({ tag: 'glacies', color: 0xAADDFF, texture: 'minecraft:textures/item/snowball.png' })
})
ServerEvents.generateData('before_mods', e => {
  ThaumData.registry(e, 'scan', 'pack:ice', { key: 'pack:scanned_ice', items: ['minecraft:blue_ice'] })

  const put = (kind, data) => ThaumData.registry(e, kind, 'pack:frost', data)
  put('research_category', {
    icon: 'minecraft:textures/item/snowball.png',
    background: 'thaumaturge:textures/gui/gui_research_back_1_smooth.png',
    formula: [{aspect:'thaumaturge:aqua', amount:2}], index:36
  })
  put('research_entry', {
    category:'pack:frost', name:'research.pack.frost', column:0, row:0,
    icons:['minecraft:snowball'], stages:[{text:'research.pack.frost.intro'}]
  })
  put('blueprint', {
    x_size:1, y_size:1, z_size:1, pattern:[['I']],
    keys:{ I:{source:{type:'block', block:'minecraft:ice'}, target:{type:'block', block:'minecraft:blue_ice'}} }
  })
  // A new trade table needs a consumer. Use an existing pech table ID to replace its trades.
  put('pech_trade', {trades:[{tier:2, result:{id:'minecraft:packed_ice', count:3}}]})
  put('spell_part', {
    behavior:{type:'thaumaturge:origin'}, icon:'minecraft:textures/item/snowball.png', hidden:true
  })
  ThaumData.registry(e, 'spell_affinity', 'pack:glacies', {complexity:3, vis:0.25})
  put('instability_outcome', {weight:1, effect:{type:'thaumaturge:eject'}})
  put('labyrinth_encounter', {
    type:'thaumaturge:single_boss', entity:'minecraft:stray', name:{text:'Frost archer'},
    announcement:{text:'An icy wind rises'}, reward:'minecraft:chests/igloo_chest'
  })
  put('labyrinth_room', {
    templates:[{data:'thaumaturge:outer_lands/bend/glyphs', weight:1}],
    sockets:[{side:'east'}, {side:'north'}], max_per_maze:1
  })
  put('labyrinth', {
    size:15, encounters:[{encounter:'pack:frost', weight:1}],
    rooms:{
      portal:'#thaumaturge:labyrinth/portal', key:'#thaumaturge:labyrinth/key',
      passages:'#thaumaturge:labyrinth/passages', fallback:'#thaumaturge:labyrinth/fallback',
      boss_halls:'#thaumaturge:labyrinth/boss_halls'
    },
    guardians:{entries:[{data:'minecraft:stray', weight:1}]},
    gameplay:{arrival_pad:{Name:'minecraft:packed_ice'}, key_room_loot:'minecraft:chests/igloo_chest'}
  })
  put('obelisk_site', {
    template:'thaumaturge:obelisk/site', behavior:{type:'thaumaturge:dormant'},
    labyrinths:[{data:'pack:frost', weight:1}]
  })
})
