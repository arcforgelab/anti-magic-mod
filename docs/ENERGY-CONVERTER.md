# Компрессор поля: электрический преобразователь

Работает отдельно от генератора подавления.
Входная энергия сохраняется в общем буфере и может выдаваться через другой поддерживаемый API.
Наличие энергетических модов необязательно: адаптеры подключаются при их загрузке.
Сам преобразователь не устанавливает и не эмулирует отсутствующие моды.

## Использование

1. Поставьте компрессор. Подключите источник снизу, потребитель — к другой грани.
2. ПКМ пустой рукой по грани переключает её: вход → выход → отключено → вход.
   Менять стороны может владелец блока. Текущее новое состояние показывается над хотбаром.
3. Подведите энергию входным кабелем или поставьте поддерживаемый накопитель вплотную к входу.
4. Выходы автоматически питают соседние машины и совместимые кабели.

По умолчанию нижняя грань принимает, остальные пять выдают. Несколько выходов делят общий
лимит; порядок обхода меняется каждый тик, чтобы первая грань не получала постоянного приоритета.
Компрессоры не перекачивают друг другу энергию автоматически; для цепочки используйте кабель.

Буфер: **2 000 000 FE**. Обычный вход и выход: по **100 000 FE/тик на блок**, суммарно для
всех сторон и энергетических API. Разные API используют один баланс. Внутренний учёт ведётся
с точностью до одной миллионной FE; вход округляется вниз, расход — вверх.
Повторное преобразование не увеличивает запас. Собственной генерации у обычного режима нет.
Нельзя принимать отрицательные количества или бесконечные/NaN значения.
Заряд и настройки граней сохраняются в мире и при переносе монтажным ключом.

## Энергетические системы

| Система | Подключение | Коэффициент |
|---|---|---|
| NeoForge FE; современные RF, IF, CF, µI и другие названия при использовании FE API | Стандартные кабели и машины с FE capability | 1:1 |
| Grand Power | Нативный long energy capability и FE | 1:1 |
| Flux Networks | Нативный FN capability и FE | 1:1; лимит компрессора сохраняется |
| Mekanism J | Нативный Strict Energy Handler, кабели и машины | Из `IEnergyConversionHelper`; обычно 1 FE = 2,5 J |
| Modern Industrialization EU | Нативный `MIEnergyStorage`, включая кабели | Из `forgeEnergyPerEu`; обычно 1 EU = 10 FE |
| GregTech CEu EU | Нативный `IEnergyContainer`, пакетный обмен | Из `feToEuRatio`/`euToFeRatio`; обычно 1 EU = 4 FE |
| AE2 AE | Вплотную к ячейке энергии с публичным `IAEPowerStorage`; Energy Acceptor также работает через FE | Из `PowerUnit`; обычно 1 AE = 2 FE |
| Electrodynamics / Voltaic J | Нативный электрический capability | 1 J = 1 FE, согласно FE-мосту Voltaic |
| IndustrialCraft EU, порт с `ic2.api.energy.tile` | Вплотную к накопителю/машине с `IEnergySource`/`IEnergySink` | 1 EU = 4 FE; безопасные пакеты до 32 EU |
| BuildCraft Community Edition MJ, API 2 | Вплотную к устройству с публичным MJ port | Из `EnergyService.conversion()` |

У одноимённых EU Modern Industrialization, GregTech и IndustrialCraft разные API и правила.
Для асимметричных настроек GregTech принимается меньшая стоимость EU, а при выдаче списывается
большая: сам преобразователь не создаёт прибыльного цикла. Исходящие пакеты GT ограничены
32 V и входным напряжением получателя, учитывается допустимый ампераж. Внутренние поля
заряда соседней GT-машины не редактируются: используются её сетевые пакеты.

У Electrodynamics исходящая передача использует рабочее напряжение получателя.
Вход компрессора принимает различные напряжения через собственный адаптер.
У IC2 проверяются разрешённые стороны источника и потребителя. Интеграция IC2 не регистрирует
компрессор участником EnergyNet, поэтому подключение через IC2-провод не заявляется: нужен
накопитель/устройство непосредственно у грани. Аналогично для MJ нужен соседний публичный port,
а не обещание совместимости со всеми старыми вариантами труб BuildCraft.

AE2 поддерживает двусторонний обмен именно с доступными накопителями AE; подключение
произвольного ME-кабеля не создаёт сетевой узел. Учитываются ограничения направления потока
`getPowerFlow`. Питание стандартного Energy Acceptor через FE остаётся доступным.

Исторические API Tesla, старый CoFH RF, старый BuildCraft MJ и Fabric Energy не являются
автоматически доступными API NeoForge 1.21.1. JAR для Fabric не становится совместимым
от одного наличия его в папке mods. Мана, Source, LP, вращение, пар, тепло и давление
не входят в этот электрический преобразователь.

## Производительность и диагностика

Рассматриваются только шесть соседей в уже загруженных чанках. Сканирования мира,
загрузки чанков, дисковых операций и логирования каждой передачи нет. Пустые выходы не
опрашиваются; активное извлечение из соседнего входного накопителя проверяется раз в четыре
тика. Внешняя подача через capability принимается сразу.
Методы необязательных API разрешаются и кэшируются. Для одного соседа за тик выбирается
один API, чтобы не использовать его параллельно через FE и собственный интерфейс.
Если установленный мод изменил контракт API, несовместимый адаптер отключается с одним
предупреждением в логе. Это сообщение сообщает о несовместимости, а не о каждой операции.

## Первичные источники

- [NeoForge 1.21.1 capabilities](https://docs.neoforged.net/docs/1.21.1/inventories/capabilities/)
- [Mekanism energy API](https://github.com/mekanism/Mekanism/tree/1.21.x/src/api/java/mekanism/api/energy)
- [Modern Industrialization energy API](https://github.com/AztechMC/Modern-Industrialization/tree/1.21.x/src/main/java/aztech/modern_industrialization/api/energy)
- [GregTech IEnergyContainer](https://github.com/GregTechCEu/GregTech-Modern/blob/1.21/src/main/java/com/gregtechceu/gtceu/api/capability/IEnergyContainer.java)
- [AE2 IAEPowerStorage](https://github.com/AppliedEnergistics/Applied-Energistics-2/blob/1.21.1/src/main/java/appeng/api/networking/energy/IAEPowerStorage.java)
- [Grand Power](https://github.com/Technici4n/GrandPower)
- [Flux Networks API](https://github.com/SonarSonic/Flux-Networks/tree/1.21/src/main/java/sonar/fluxnetworks/api)
- [Voltaic electrical API](https://github.com/aurilisdev/Voltaic/blob/1.21.1/src/main/java/voltaic/api/electricity/ICapabilityElectrodynamic.java)
- [IndustrialCraft NeoForge port](https://github.com/EugeneHeisst/industrialcraft-port)
- [BuildCraft API 2 energy](https://github.com/BCCE-team/BuildCraft/tree/main/source-shared/src/main/java/buildcraft/api/v2/energy)

## Воспроизведение проверки с установленными модами

Необязательная матрица закреплена в `scripts/energy-test-mods.json` вместе с SHA-512.
Она скачивается только в `core/build/energy-test-mods`, отдельно от игровых инстансов.
Проверялись Mekanism 10.7.19.85, Modern Industrialization 2.5.11, Grand Power 3.0.0,
AE2 19.2.18, Voltaic 1.2.0, Electrodynamics 1.1.0, Flux Networks 8.0.0,
IC2 Modern 0.1.31, BuildCraft CE 8.0.25 и GregTech 8.0.0-SNAPSHOT `5e9817b`.
Именно эта матрица требует NeoForge 21.1.256 из-за требований выбранных сторонних JAR.
Основные сборки Core по-прежнему собираются с исходной NeoForge 21.1.214.

```sh
python3 scripts/fetch-energy-test-mods.py
./gradlew :core:runGameTestServer -Pedition=public -Pneo_version=21.1.256 -PenergyIntegrationTests=true
```

Результат подтверждается строкой `All N required tests passed`, а не только успешным
завершением Gradle: сторонний мод может завершить запуск ещё до создания тестового сервера.
В тестах используются реальные нативные capabilities, ячейка AE2, BatBox IC2,
LV-машина GregTech и хранилище, созданное сервисом BuildCraft.
Это автоматические серверные проверки; полноценная проверка в игровом клиенте
и всех существующих сочетаний версий модов отдельно не заявляется.

GregTech 7.0.2 из Modrinth в использованной среде завершал загрузку на обращении
к клиентскому классу `ClientLevel` на выделенном сервере. Для проверки нативного
EU использована текущая upstream-сборка 8.0.0-SNAPSHOT. Поддержка API не исправляет
собственные ошибки запуска сторонних модов.
