# Разработка CalculatorTitanium

[Руководство пользователя](../README.md) · [Манифест](../AndroidManifest.xml) · [Тесты](../test/Checks.java)

| Параметр | Значение |
| --- | --- |
| Пакет | `app.plaincalculator.titanium` |
| Версия | `3.7` (код `370`) |
| Минимальная версия Android | 12 (API 31) |
| Целевой API и платформа сборки | 35 |
| Инструменты | JDK 17, Android SDK Build-Tools 35.0.0 |
| Компиляция Java | `javac --release 11`, UTF-8 |

Все команды выполняются из корня репозитория.

## Проверка вычислений

Для тестов достаточно JDK 17. Команды `javac` и `java` должны быть в `PATH`.

**Bash**

```bash
./test.sh
```

**PowerShell**

```powershell
javac -encoding UTF-8 --release 11 -d build/tests src/app/plaincalculator/titanium/Calculator.java src/app/plaincalculator/titanium/Units.java test/Checks.java
if ($LASTEXITCODE -ne 0) { throw "Ошибка компиляции тестов" }
java -cp build/tests app.plaincalculator.titanium.Checks
```

Ожидаемый результат — `Passed 37 checks`. Набор проверяет арифметику, обработку ошибок, память, инженерные функции, системы счисления, операции с битами и перевод единиц. Интерфейс Android и загрузка курсов требуют отдельной проверки.

## Сборка APK в Linux

Установите Bash, `zip`, JDK 17 и Android SDK Command-line Tools. Добавьте `sdkmanager` в `PATH` и укажите путь к SDK.

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
sdkmanager --sdk_root="$ANDROID_HOME" "platforms;android-35" "build-tools;35.0.0" "platform-tools"
./build.sh
```

[Скрипт сборки](../build.sh) очищает каталог `build/`, компилирует ресурсы и Java-код, создаёт DEX, выравнивает APK, подписывает его и проверяет подпись. Результат — `out/CalculatorTitanium.apk`.

По умолчанию скрипт создаёт отладочный ключ `out/debug.p12` и повторно использует его при последующих сборках. Для собственной подписи задайте путь к существующему хранилищу и введите пароль в Bash.

```bash
export KEYSTORE="$HOME/keys/titanium.p12"
read -rsp "Пароль хранилища: " STORE_PASS
echo
export STORE_PASS
./build.sh
unset STORE_PASS
```

Для обновления установленного приложения нужна совместимая подпись. Сохраните резервную копию ключа отдельно от репозитория. Отладочный ключ предназначен только для локальных проверок.

## Проверка на устройстве

Подключите устройство с включённой отладкой по USB или запустите эмулятор Android 12+. Для установки собранного APK выполните

```bash
"$ANDROID_HOME/platform-tools/adb" install -r out/CalculatorTitanium.apk
```

- В приложении проверьте выражение `2 + 3 × 4` в обычном и инженерном режимах. Ожидаемые результаты — `20` и `14` соответственно.
- Добавьте два виджета, задайте им разные режимы и измените размеры. Проверьте доступность кнопок, сохранение значений и независимость виджетов от приложения.
- В режиме «Программист» выберите BYTE и DEC. При вычислении `127 + 1` должно получиться `-128`. Переключитесь на «Биты» и проверьте старший бит.
- Обновите курсы в каждом валютном режиме, проверьте дату и смену направления пересчёта. Отключите сеть и убедитесь, что после неудачного обновления доступны сохранённые курсы.

## Устройство проекта

| Файлы | Назначение |
| --- | --- |
| [Calculator.java](../src/app/plaincalculator/titanium/Calculator.java) | Обработка клавиш, вычисление выражений, память и форматирование результата. |
| [Units.java](../src/app/plaincalculator/titanium/Units.java) | Таблицы коэффициентов относительно метра и литра, пересчёт между единицами. |
| [Rates.java](../src/app/plaincalculator/titanium/Rates.java) | Загрузка XML Нацбанка РК и JSON Frankfurter, разбор котировок и хранение дат. |
| [Panel.java](../src/app/plaincalculator/titanium/Panel.java) и [ресурсы](../res/) | Общая панель на `RemoteViews`, разметка и оформление кнопок. |
| [Main.java](../src/app/plaincalculator/titanium/Main.java) и [Picker.java](../src/app/plaincalculator/titanium/Picker.java) | Экран приложения и диалоги выбора режима, функций и единиц. |
| [Widget.java](../src/app/plaincalculator/titanium/Widget.java) и [widget.xml](../res/xml/widget.xml) | Обработка нажатий, обновление виджетов, размеры и сохранение состояния. |

Состояние хранится в `SharedPreferences`. Для приложения используется `panel0`, для виджета — `panel<appWidgetId>`. Общие таблицы курсов находятся в `rates5` (Нацбанк РК) и `rates6` (Frankfurter).
