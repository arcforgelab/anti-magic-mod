# Iron's Spells 'n Spellbooks

Аддон `antimagick_irons_spells` добавляет управляемое подавление механик Iron's Spells 'n Spellbooks 3.16.4 для Minecraft 1.21.1. Он нужен на сервере и у всех клиентов вместе с Anti Magick Core, Iron's Spells и обычными зависимостями целевого мода.

Проверенный набор зависимостей включает Curios 9.6.1, GeckoLib 4.9.6, Player Animator 2.0.4 и Iron’s Lib 2.4.0. Для порталов учитывается положение входа, выхода и путешественника.

Аддон определяет магию по выполняемой механике, а не по названию предмета. Обычный удар магическим мечом, защита брони или работа самозарядного арбалета сохраняются; заклинание, призыв или сверхъестественная способность того же предмета подавляются своей категорией.

## Категории

| Категория | Что подавляет | Что сохраняет |
| --- | --- | --- |
| `antimagick_irons_spells:spells` | Касты игроков и магических мобов, уже начатые касты, магические снаряды, поля и конструкции | Обычные атаки мобов и оружия, естественных существ, бросок копья Twilight Gale |
| `antimagick_irons_spells:equipment_passives` | Mana, mana regen, spell power/resist, cooldown, cast time, summon damage и другие магические атрибуты надетого или удерживаемого снаряжения | Armor, toughness, attack damage, attack speed, movement speed и механические функции предметов |
| `antimagick_irons_spells:artifacts` | Атрибуты и способности колец, амулетов, spellbook-слота и Staff of the Nines | Сам предмет остаётся надетым, его можно переносить и хранить |
| `antimagick_irons_spells:summons` | Owner-bound призывы и призванное оружие при создании или входе в купол | Естественный спавн мобов, worldgen и обычных существ Iron's Spells |
| `antimagick_irons_spells:portal_travel` | Переход через уже существующие порталы Iron's Spells, включая межпространственные | Портал не уничтожается и остаётся доступен за пределами купола |
| `antimagick_irons_spells:arcane_devices` | Inscription Table, Scroll Forge, Arcane Anvil и Blood Cauldron | Alchemist Cauldron, декоративные блоки, хранилища, руды и обычный крафт |
| `antimagick_irons_spells:magic_effects` | Наложение и сохранение эффектов namespace `irons_spellbooks` | Ванильные эффекты зелий и эффекты других модов |

`magic_effects` является строгой опциональной категорией. Iron's Spells не сохраняет происхождение эффекта после его наложения, поэтому эта категория удаляет эффект и от заклинания, и от эликсира. Не включайте её, если алхимия должна работать внутри купола без ограничений.

## Заклинания

`spells` распространяется на все зарегистрированные школы и способы применения заклинаний:

- Blood: кровавые иглы и разрезы, Blood Step, Heartstop, Raise Dead, Ray of Siphoning и Sacrifice;
- Ender: Counterspell, Teleport, Recall, Portal, Dragon Breath, Black Hole, Arcane Shackle и призванные мечи;
- Evocation: клыки, Creeper, Gust, Invisibility, Shield, Spectral Hammer, Vex и Horse;
- Fire: Firebolt, Fireball, Fire Breath, Burning Dash, Wall of Fire, Magma Bomb и Raise Hell;
- Holy: лечение, Blessing, Fortify, Angel Wings, Sunbeam, Wisp и Divine Smite;
- Ice: Icicle, Frost Step, Ice Tomb, Ice Spikes, Blizzard и Polar Bear;
- Lightning: Lightning Bolt/Lance, Chain Lightning, Electrocute, Thunderstorm, Ball Lightning и Volt Strike;
- Nature: Poison, Acid, Root, Oakskin, Earthquake, Firefly Swarm и Gluttony;
- Eldritch/Void: Abyssal Shroud, Sculk Tentacles, Sonic Boom, Telekinesis, Eldritch Blast и Pocket Dimension.

К источникам каста относятся spellbook, scroll, staff, встроенное заклинание оружия и быстрый слот заклинания брони. Попытка начать такой каст внутри купола отменяется. Если игрок или магический моб начал продолжительный каст снаружи, при входе в купол каст прекращается. Созданный снаружи магический снаряд или spell-entity исчезает после пересечения границы.

Обычный бой магов, боссов, Ice Spider и других существ остаётся доступен. Аддон не удаляет самого моба и не отменяет его обычную ближнюю атаку.

## Снаряжение и оружие

`equipment_passives` отключает только атрибуты самого Iron's Spells. В частности, внутри купола перестают учитываться запас и регенерация маны, сила и сопротивление заклинаниям, сокращение перезарядки/времени каста и усиление призывов.

Ванильные атрибуты предмета сохраняются. Броня продолжает защищать, оружие сохраняет базовый урон и скорость атаки, Boots of Speed сохраняют обычный movement speed. Улучшения обычных боевых характеристик также не считаются отдельным заклинанием.

Для оружия со встроенными заклинаниями действует разделение:

- Spellbreaker, Amethyst Rapier, Misery, Hellrazor и Boreal Blade продолжают наносить обычный урон, но их встроенный каст блокирует `spells`;
- Twilight Gale можно бросать как механическое копьё, но его Volt Strike блокируется;
- посох можно использовать в обычном ближнем бою, но каст через него блокируется;
- Autoloader Crossbow продолжает заряжаться и стрелять как арбалет;
- Staff of the Nines блокируется категорией `artifacts`, потому что его прямой луч не проходит через стандартное событие заклинания.

## Артефакты и Curios

`artifacts` временно делает Curios-предметы неактивными, не снимая их со слота. Категория охватывает:

- кольца и амулеты на ману, spell power/resist, cooldown, cast time и summon damage;
- Expulsion Ring, Lurker Ring и Signet of the Betrayer;
- Wicked Bone Ring и его дополнительный рикошет;
- Teleportation Amulet;
- Invisibility, Visibility, Fireward, Frostward и Poisonward Rings;
- Concentration Amulet;
- Emerald Stoneplate Ring;
- Affinity Ring и бонусы уровня заклинаний;
- магические атрибуты предмета в spellbook-слоте;
- прямую способность Staff of the Nines.

После выхода из зоны бонусы возвращаются без переэкипировки. Предмет, его данные, улучшения и содержимое не изменяются.

## Призывы и магические сущности

`summons` подавляет только сущности, которые Iron's Spells помечает как магический призыв. В эту группу входят Spectral Steed, Summoned Vex, Zombie, Skeleton и Polar Bear, призванные sword/claymore/rapier и Undead Rift. Они не появляются внутри купола и удаляются, если входят в активную зону снаружи.

Снаряды и самостоятельные результаты заклинаний относятся к `spells`: Magic Missile, Fireball, Lightning Lance, Black Hole, Poison Cloud, Wall of Fire, Shield, Root, Ice Tomb, Sunbeam, Wisp, tentacles и аналогичные сущности.

Аддон намеренно не блокирует естественное появление Pyromancer, Cryomancer, Necromancer, Archevoker, Priest, Apothecarist, Cultist, Ice Spider, Dead King и других существ. Spawn eggs уже контролирует категория Core `antimagick:spawn_eggs`.

## Порталы и устройства

Заклинания Portal и Pocket Dimension нельзя начать при активной `spells`. Отдельная `portal_travel` нужна для портала, который был создан заранее или расположен у границы зоны. Она запрещает конкретному существу пройти через портал, но не уничтожает связанную пару порталов.

`arcane_devices` блокирует использование рабочих мест, которые создают или изменяют заклинания и магические предметы. Alchemist Cauldron исключён, поскольку базовая политика Anti Magick не относит алхимию к автоматически запрещённой магии.

## Что не считается магией по умолчанию

- обычный урон, скорость атаки, защита, toughness и movement speed;
- Autoloader Crossbow и механический бросок Twilight Gale;
- материалы, чернила, руны, эссенции, слитки, manuscripts и upgrade orbs;
- хранение, перенос, лут и крафт книг или свитков;
- Alchemist Cauldron, эликсиры и обычные эффекты зелий;
- декоративные блоки, руды, структуры, хранилища и генерация мира;
- существование и естественный спавн мобов;
- обычные атаки мобов и боссов.

## Рекомендуемые наборы

Сбалансированное подавление боевой магии:

```text
/block antimagick_irons_spells:spells
/block antimagick_irons_spells:equipment_passives
/block antimagick_irons_spells:artifacts
/block antimagick_irons_spells:summons
/block antimagick_irons_spells:portal_travel
```

Полный строгий режим дополнительно запрещает магические рабочие места и любые активные эффекты Iron's Spells:

```text
/block antimagick_irons_spells:arcane_devices
/block antimagick_irons_spells:magic_effects
```

После изменения набора используйте `/status`, затем `/start` или перезапустите активный контроллер согласно обычному сценарию настройки комплекса.
