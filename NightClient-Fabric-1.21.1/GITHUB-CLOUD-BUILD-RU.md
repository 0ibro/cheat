# Сборка NightClient через браузер (без Java/Gradle на твоём ПК)

Этот способ не запускает `build.bat` на Windows. Сборка выполняется на серверах GitHub Actions.
Нужен только аккаунт GitHub и браузер. Не отключай Smart App Control или антивирус.

## 1. Создай репозиторий

1. Открой https://github.com/new и войди в аккаунт.
2. Назови репозиторий `NightClient-build`.
3. Выбери **Public** (для приватного репозитория могут действовать лимиты GitHub Actions).
4. Нажми **Create repository**.

## 2. Добавь архив исходников

1. В репозитории нажми **Add file → Upload files**.
2. Перетащи в окно загрузки файл `NightClient-Fabric-1.21.1-source.zip` из скачанного архива.
3. Нажми **Commit changes**.

## 3. Добавь workflow для сборки

1. Нажми **Add file → Create new file**.
2. В имени файла укажи `.github/workflows/build.yml`.
3. Открой файл `NightClient-Fabric-1.21.1/.github/workflows/build.yml` в распакованном проекте, скопируй всё содержимое и вставь в редактор GitHub.
4. Нажми **Commit changes**.

## 4. Запусти сборку

1. Открой вкладку **Actions** репозитория.
2. Слева выбери **Build NightClient JAR**.
3. Нажми **Run workflow → Run workflow**.
4. Дождись зелёной галочки, открой завершённый запуск.
5. Внизу страницы найди **Artifacts** и скачай `NightClient-Minecraft-1.21.1`.

Внутри будет собранный JAR. Для игры положи JAR и Fabric API для Minecraft 1.21.1 в `%appdata%\\.minecraft\\mods`.

## Важно

- Сборка ещё не проверена в GitHub Actions; если Gradle или компилятор выдаст ошибку, открой завершённый/неудачный запуск и пришли скриншот лога.
- Не запускай `.gitignore`: это обычный текстовый файл для Git, а не программа.
- Не отключай защиту Windows ради сборки.
