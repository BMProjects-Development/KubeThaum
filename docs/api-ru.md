# Скрипты сборки в KubeThaum 1.4

[English](api-en.md) · [Исследования](guide-ru.md) · [Рецепты](recipes-ru.md) · [Главная](../README.md)

[Реестры](#registries) · [Карты данных](#maps) · [Игроки](#players) · [События](#events) · [Магия](#magic) · [Совместимость](#compat)

Сохраните примеры в файлах UTF-8 в `kubejs/server_scripts/`. Указывайте ID с пространством имён. Для изменений реестров заново откройте мир или перезапустите сервер. Для карт данных, рецептов и обработчиков используйте `/reload`. Ошибки кодеков смотрите в `logs/latest.log`.

<a id="registries"></a>

## Сканирование и новый аспект

В `ServerEvents.registry('thaumaturge:<тип>', callback)` используйте `create(id).json(объект)`. Метод `.merge(объект)` заменяет поля верхнего уровня. Результат проверяет родной кодек. Для ссылок на записи, которые загрузятся вместе, применяйте `ThaumData.registry(генератор, тип, id, объект)`. Проверка файла пройдёт при загрузке мира. Для полной замены существующего файла укажите `after_mods`. Частичные изменения исследований удобнее вносить через `ThaumaturgeEvents.research`.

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

Сканирование выдаёт флаг `pack:scanned_ice`. Его можно указать как родителя исследования. [Frost](../examples/standalone/08_registries/server_scripts/frost.js) показывает все 13 форматов. Для одного ID оставьте одно определение.

| Тип | Поля и применение |
| --- | --- |
| `aspect` | `tag, color, texture`. Для составного аспекта укажите два ID в `components`. |
| `research_category` | Вкладка с полями `icon, background, formula, index`. |
| `research_entry` | `category, name, icons, column, row, stages`, при необходимости `parents`. |
| `scan` | `key` и списки ID или тегов в `items`, `blocks` или `entities`. |
| `blueprint` | `x_size, y_size, z_size, keys, pattern`. Массив строк для каждого слоя, сверху вниз. |
| `pech_trade` | В `trades` укажите `tier` от 1 до 5 и `result`. Для изменения торговли замените таблицу forager, mage или stalker. |
| `spell_part` | `behavior, icon, research, vis, complexity`. Тип поведения должен быть зарегистрирован. |
| `spell_affinity` | Используйте ID аспекта. Поля включают `vis, complexity, entity, block, imbue`. |
| `instability_outcome` | Последствие нестабильности с весом `weight` и действием `effect`. |
| `labyrinth_encounter` | Описание босса через `type, entity, name, announcement, reward`. |
| `labyrinth_room` | `templates, sockets`, дополнительно `weight, max_per_maze`. |
| `labyrinth` | `size, rooms, guardians, encounters, gameplay`. Укажите существующие наборы комнат. |
| `obelisk_site` | `template, behavior, labyrinths`. Для размещения нужны правила генерации мира. |

<a id="maps"></a>

## Баланс предметов и существ

`ThaumData.add(e, карта, ключ, значение)` применяет правила объединения карт разных пакетов. `replace` с теми же аргументами заменяет нижестоящие записи ключа. `remove(e, карта, ключ)` удаляет назначение. Ключ — ID или `#пространство:тег`. В пределах одной стадии побеждает последняя запись ключа. Для нескольких бонусов печи используйте [методы печи](recipes-ru.md). После удаления базовых аспектов игра может вывести их из рецептов. Изменения биомов влияют на вновь созданную ауру.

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

Строки можно использовать по отдельности. В `base_aspects` и `entity_aspects` без поля `amount` игра добавит одну единицу аспекта. Количество аспектов положительное, искажение от 1 до 500, шанс чемпиона от 0 до 100, эффективность плавки от 0 до 1. Поле `cycle_time` меняет время в тиках, `cost` — множитель затрат, `stability` — скорость восстановления. Для пьедесталов и колонн нужны соответствующие блоки Thaumaturge. Карта фокусов задаёт пределы, карта аксессуаров големов ссылается на существующий аксессуар. Игра разрешает ссылки и теги при загрузке данных.

<a id="players"></a>

## Прогресс отдельного игрока

Используйте `ThaumProgress` в серверных скриптах. Здесь `p` — игрок, `id` — ID исследования, `n` — целое число. Пример выдаёт очки наблюдения при завершении металлургии. Событие вызывается до изменения, и другой обработчик ещё может его отменить. Для необратимых наград перепроверьте завершение позже.

```js
ThaumProgress.require('thaumaturge:metallurgy', p => p.experienceLevel >= 5)
ThaumaturgeEvents.researchCompleted(e => {
  if (String(e.research()) === 'thaumaturge:metallurgy') {
    ThaumProgress.addKnowledge(e.player(), 'observation', 'thaumaturge:alchemy', 4)
  }
})
```

| Метод ThaumProgress | Действие |
| --- | --- |
| `status(p,id)`, `isKnown(p,id)`, `isComplete(p,id)` | Состояние и логические проверки. `known(p)` и `completed(p)` дают списки ID. |
| `stage(p,id)`, `stageCount(p,id)`, `hasReachedStage(p,id,n)` | Текущий индекс, число этапов и проверка порога. У неизвестного исследования возможен индекс −1. |
| `canUnlock(p,id)`, `canAdvance(p,id)` | Проверяют родителей и условия открытия либо требования текущего этапа. Событие всё ещё может отменить действие. |
| `require(id, p => boolean)` | Дополнительное условие на сервере. Действуют все правила сразу. Перезагрузка заменяет их. |
| `unlock(p,id)`, `advance(p,id[,check])` | Открытие или переход дальше. По умолчанию `true` проверяет требования и списывает ресурсы. `false` пропускает их. |
| `setStage(p,id,n)`, `complete(p,id)` | Переход к промежуточному этапу (от 1 до числа этапов минус 1) либо принудительное завершение. Для обычного прохождения используйте advance. |
| `forget(p,id)`, `revoke(p,id)` | Забыть одну запись или удалить также зависимые исследования. |
| `grant(p,id)`, `prepare(p,id)` | Завершить цепочку вместе с записью либо завершить только предпосылки и заново открыть запись. |
| `completeCategory(p,category)`, `grantAll(p)`, `reset(p)` | Для администраторов. Сброс очищает прогресс и повторяет автоматические открытия. Сохраните резервную копию мира. |
| `hasFlag(p,id,flag)`, `addFlag(p,id,flag)`, `removeFlag(p,id,flag)` | Метки записи `page`, `research`, `popup`. Ключи сканирования остаются отдельными ID прогресса. |
| `knowledge(p,type,category)`, `knowledgePoints(p,type,category)` | Уровни или очки. Один уровень равен 16 очкам observation или 32 очкам theory. Передайте ID категории или `null` для очков без категории. |
| `addKnowledge(p,type,category,n)`, `setKnowledgePoints(p,type,category,n)` | Изменение со знаком или новое число очков. Итог не может быть отрицательным. При отмене или отсутствии изменений возвращается false. |

<a id="events"></a>

## Игровые события

Подписка имеет вид `ThaumaturgeEvents.имя(e => { ... })`. Примеры ниже независимы. В строках с пометкой **cancel** доступен `e.cancel()`, сразу завершающий обработчик. Не повторяйте вызвавшее событие действие внутри него. Все события работают на сервере. Для совпадения предпросмотра верстака установите обработчик стоимости и в `client_scripts`.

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

| Событие | Контекст и изменения |
| --- | --- |
| `researchUnlocked`, `researchCompleted`, `researchStageAdvanced` **cancel** | Вызывайте `player()` и `research()`. При переходе доступны также `previousStage()` и `newStage()`. |
| `knowledgeGained` **cancel** | `player, type, category, amount` до изменения очков. |
| `infusionCrafted` | `level, pos, player, catalyst, result`. Игрок может быть null. Можно заменить результат. |
| `crucibleCrafted` | Чтение `player, pos, result, aspects` после крафта. |
| `crucibleDecompose` **cancel** | `player, pos, item`. Поле `aspects` принимает массив аспектов с количеством. |
| `arcaneCraftCost` | `player, recipe, paidFromWand`. Меняйте `wandCentivis, crystals, auraVis, affordable` или вызовите `free()`. |
| `spellCast` **cancel**, `spellCasted` | `entity, focus, spell, styleName`. Только до применения можно менять `power, visCost`. |
| `spellEffect`, `spellNode` **cancel** | `context, caster, part, aspect, level`. Эффект даёт `target` и изменяемое поле `power`. Узел даёт `targets.keepIf(t => ...)`. |
| `scriptedSpell(key, handler)` | Срабатывает только для скриптового поведения с этим ключом. Доступны `targets, power, setStat(id,value), stop(), proceedLater(ticks)`. |
| `spellInscribe` **cancel** | `player, pos, focus, spell, summary, complexity, xp` до оплаты. |

<a id="magic"></a>

## Проверка магии во время игры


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

Это прямые вызовы. Отдельных событий сканирования, ауры, заражения и искажения нет. Меняйте состояние на сервере. В таблице `pos` — позиция блока, `face` — направление, `a` — ID аспекта, `n` — количество, `stack` — стопка предметов.

| Вызов | Назначение |
| --- | --- |
| `Aura.getFlux(level,pos)`, `Aura.drainVis(level,pos,n,simulate)` | Измерение порчи и извлечение vis. Для симуляции передайте true. |
| `Warp.addWarp(p,n,type)`, `Taint.isNearTaintSeed(level,pos)` | Пулы искажения — `temporary`, `normal` и `permanent`. Проверка близости очага заражения. |
| `Scanning.isStillScannable(p,target)`, `Scanning.scan(p,target)` | Проверка и сканирование позиции блока, существа или стопки. |
| `WandVis.setVis(stack,a,n)`, `addVis(stack,a,n)`, `withVis(stack,a,n)` | Единицы — сотые доли vis. Первые два метода меняют стопку, последний возвращает копию. |
| `Essentia.contents(level,pos,face)`, `amount(level,pos,face,a)`, `insert` / `extract(level,pos,face,a,n)` | Чтение и изменение содержимого совместимых банок и хранилищ. Проверяйте фактическое количество. |
| `Essentia.fillItem(stack,a,n)`, `drainItem(stack,a,n)` | Используйте возвращённые `resultingStack()` и `amountMoved()`. |

<a id="compat"></a>

## Совместная установка

При установке KubeJS Thaumaturge 1.0.0 используются его обработчики, серверные реестры и общие методы магии. KubeThaum добавляет в группу событие `research` и предоставляет общие схемы рецептов с руническими улучшениями. Скриптам, которые должны работать без аддона, подходят `ThaumProgress` и `ThaumData`. Имена `Research` и `ThaumaturgeData` и конструкторы банок, деталей големов и жезлов принадлежат отдельному аддону. Для каждого файла данных выберите один способ генерации. Избегайте повторной подписки из разных файлов. Команда проверки выполняет только обработчики исследований.

Для необязательного аддона нужен NeoForge 26.1.2.122 или новее.
