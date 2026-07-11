# Категории Core

Core использует стабильные идентификаторы категорий. Они сохраняются в контроллере и импортируются в сценариях.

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

## Полный сценарий ванильного подавления

```text
import antimagick:enchantments as Enchantments
import antimagick:teleport as Teleport
import antimagick:dimension_travel as Dimensions
import antimagick:totems as Totems
import antimagick:spawn_eggs as Summons
import antimagick:entity_abilities as Abilities
import antimagick:arcane_devices as Devices
import antimagick:ritual_summoning as Rituals
import antimagick:soul_and_sculk as Sculk
import antimagick:end_artifacts as End
import antimagick:supernatural_spawning as Spawning
import antimagick:illager_magic as Illagers
import antimagick:world_transmutations as Transformations
import antimagick:anomalous_effects as Effects
import antimagick:death_artifacts as Death

block Enchantments
block Teleport
block Dimensions
block Totems
block Summons
block Abilities
block Devices
block Rituals
block Sculk
block End
block Spawning
block Illagers
block Transformations
block Effects
block Death
start
```
