# Категории Core

Core использует стабильные идентификаторы категорий. Они сохраняются в контроллере и управляются командами консоли.

| Идентификатор | Что подавляется |
| --- | --- |
| `antimagick:enchantments` | Использование и атаки зачарованными предметами, подбор зачарованного лута, торговля зачарованным результатом, зачарованные атаки и пассивные эффекты экипировки мобов. |
| `antimagick:teleport` | Телепортация игроков. |
| `antimagick:dimension_travel` | Переход игрока между измерениями, включая порталы. |
| `antimagick:totems` | Срабатывание тотема бессмертия. |
| `antimagick:spawn_eggs` | Использование яиц призыва. |
| `antimagick:entity_abilities` | Отмеченные сверхъестественные способности сущностей и их снаряды. |
| `antimagick:arcane_devices` | Стол зачарований, маяк и проводник. |
| `antimagick:ritual_summoning` | Визер, големы и воскрешение дракона. |
| `antimagick:soul_and_sculk` | Крикун, катализатор, поглощение опыта, распространение скалка и появление Хранителя. |
| `antimagick:end_artifacts` | Жемчуг, хорусы, око Эндера, эндер-сундук, яйцо дракона и врата Энда. |
| `antimagick:supernatural_spawning` | Фантомы, ловушки лошади-скелета, trial spawner, vault и ominous-механики. |
| `antimagick:illager_magic` | Клыки, вызов вредин и `wololo` заклинателя. |
| `antimagick:world_transmutations` | Превращения от молнии: заряженный крипер, грибные коровы, пиглины, ведьмы и ловушка лошади-скелета. |
| `antimagick:anomalous_effects` | Слизистость, заражение, плетение и ветровой заряд. |
| `antimagick:death_artifacts` | Зачарованное золотое яблоко, якорь возрождения, компас восстановления и эхо-осколок. |

## Важные границы

- Переходы между измерениями — отдельная категория, поэтому их можно оставить разрешёнными.
- Обычные зелья, эффекты и алхимия не подавляются Core; исключение — четыре эффекта категории `anomalous_effects`.
- Аддоны добавляют собственные категории без изменения этого списка.
- Элитры, обычные зелья, сон, естественный спавн и другие физические либо базовые механики не входят в Core.

## Полный набор команд ванильного подавления

```text
/block enchantments
/block teleport
/block dimension_travel
/block totems
/block spawn_eggs
/block entity_abilities
/block arcane_devices
/block ritual_summoning
/block soul_and_sculk
/block end_artifacts
/block supernatural_spawning
/block illager_magic
/block world_transmutations
/block anomalous_effects
/block death_artifacts
/start
```
