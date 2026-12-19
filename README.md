# Potato Graphics 1.1.0 — восстановление проекта из APK

Это набор для автоматического восстановления исходников из APK на GitHub.

1. Загрузите всё содержимое этого архива в КОРЕНЬ репозитория.
2. Если вкладка Actions не показывает workflows, откройте на GitHub файл decompile.yml, нажмите карандаш (Edit) и в поле имени файла напишите:
   .github/workflows/decompile.yml
   Нажмите Commit. То же сделайте для build.yml (.github/workflows/build.yml).
3. Actions -> "Decompile APK" -> Run workflow.
4. Скачайте артефакт recovered-project, положите его содержимое в папку recovered/ репозитория.
5. Actions -> "Build debug APK" -> Run workflow. Лог ошибок пришлите Claude.

Ограничение: декомпиляция Compose-кода даёт неидеальный код, часть файлов придётся править.
