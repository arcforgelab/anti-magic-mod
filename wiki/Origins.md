# Origins и NeoOrigins

Определите, какой файл стоит на сервере. У трёх реализаций разные обработчики активных способностей. Для одной сборки выберите одну строку таблицы.

| Мод | Аддон | Команда A.M. OS |
| --- | --- | --- |
| Origins (NeoForge) 0.3 и Jupiter 2.3.7 | `antimagick_origins-0.2.0.jar` | `/block antimagick_origins:active_powers` |
| Origins Legacy: NeoForged 1.11.10.3 | `antimagick_origins-0.2.0.jar` | `/block antimagick_origins:active_powers` |
| NeoOrigins 2.2.46 | `antimagick_neoorigins-0.2.0.jar` | `/block antimagick_neoorigins:active_powers` |

Обе реализации Origins используют ID `origins`. При совместном запуске Origins и NeoOrigins обнаружен конфликт регистрации `origins:temporary_cobweb`.

[Origins Legacy Support 1.0-beta.1](https://www.curseforge.com/minecraft/mc-mods/origins-legacy-support/files/8452456) адаптирует датапаки для Origins (NeoForge) 0.3. Его можно добавить к первой строке. Сторонний датапак может запускать способность своим способом. Если запрет не сработал, укажите в [обращении](https://github.com/arcforgelab/anti-magic-mod/issues/new/choose) версию мода, ссылку на датапак, название способности и действие, которое её запускает.

Проверьте одну и ту же способность за пределами поля, внутри него и после снятия запрета командой `/unblock` с тем же ID. Пассивные особенности происхождения могут сохраняться.
