# Подключение (Potato Graphics, package com.potatographics.app)

build.gradle (app):
    buildFeatures { aidl = true }
    implementation "dev.rikka.shizuku:api:13.1.5"
    implementation "dev.rikka.shizuku:provider:13.1.5"

AndroidManifest.xml внутри <application>:
    <provider android:name="rikka.shizuku.ShizukuProvider"
        android:authorities="${applicationId}.shizuku"
        android:multiprocess="false" android:enabled="true" android:exported="true"
        android:permission="android.permission.INTERACT_ACROSS_USERS_FULL" />
и в <manifest> (Android 11+ видимость пакета):
    <queries><package android:name="moe.shizuku.privileged.api" /></queries>

Логика кнопки «Применить разрешение»:
    1. access.register() в onStart, unregister() в onStop.
    2. По status: NOT_INSTALLED -> ссылка на установку; NOT_RUNNING -> инструкция + кнопка openShizuku();
       NEEDS_PERMISSION -> requestPermission() автоматически; DENIED_FOREVER -> подсказка.
    3. onPermissionResult(true) -> grantSecureSettings(); если true — применять wm size / wm density.
    4. Кнопка «Запросить снова» -> requestPermission().
