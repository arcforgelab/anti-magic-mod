# Состав категорий из datapack

Core читает предметы, сущности и эффекты категорий из стандартных Minecraft-тегов. Серверный datapack может расширить состав без пересборки мода.

Чтобы добавить предмет в состав категории, создайте в своём datapack файл с тем же путём, например `data/antimagick/tags/items/end_artifacts.json`:

```json
{"replace": false, "values": ["example:your_item"]}
```

`replace: false` объединяет значения с набором Core. После `/reload` состав категории обновится.
