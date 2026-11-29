# OctaMobile

Eigenständige Android-App für die spätere Steuerung mit Timeular-/ZEI-Würfeln.
OctaMobile ist ein separates Projekt; weder OctaLedger noch OctaPiHub oder ein
Raspberry Pi sind zum Betrieb erforderlich. Das Projekt ist nicht mit den
Herstellern der Würfel verbunden.

## Stand

Dieses Projekt enthält **nur ein Android-Grundgerüst mit Startbildschirm**.
Bluetooth, Würfelverbindungen, Aktionen, Hue, Musik und Hintergrundbetrieb
sind **noch nicht implementiert**. Ein Build oder Test auf einem Android-Gerät
wurde noch nicht durchgeführt. Es werden derzeit keine Berechtigungen angefordert.

## Technik

- Kotlin und Jetpack Compose
- Mindestversion Android 10 (API 29), z. B. Galaxy S9 mit Android 10
- Android SDK 35, JDK 17 und Gradle Wrapper 8.9
- Die Application-ID `app.octamobile` ist vor einer Veröffentlichung zu prüfen;
  eine spätere Änderung verhindert ein normales Update einer installierten App.

## Öffnen und bauen

1. Android Studio und die Android-SDK-Plattform 35 installieren.
2. Diesen Ordner in Android Studio öffnen und die Gradle-Synchronisierung abwarten.
3. Ein Android-Gerät mit aktiviertem USB-Debugging verbinden und die App über
   **Run** starten. Bluetooth-Funktionen erfordern später einen echten Gerätetest.

Unter Windows alternativ in diesem Ordner:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:testDebugUnitTest
```

Die Debug-APK liegt nach erfolgreichem Build unter
`app\build\outputs\apk\debug\app-debug.apk`. Das Android SDK muss eingerichtet
sein; `local.properties` ist gerätespezifisch und wird nicht versioniert.
Für die Kommandozeile muss ein JDK 17 über `JAVA_HOME` oder `PATH` verfügbar
sein; die JDK-Einstellung von Android Studio gilt nicht automatisch dort.

Der erste Buildversuch auf dem Entwicklungsrechner scheiterte, weil kein JDK
gefunden wurde. Das Android SDK war ebenfalls nicht auffindbar.

## Grenzen und nächste Schritte

Das [Pflichtenheft](PFLICHTENHEFT_OctaMobile.md) beschreibt Ziele, priorisierte
Phasen, Abnahmekriterien und offene Entscheidungen. Die ursprüngliche
[Android-Recherche](RECHERCHE_CubeHub-Android-App.md) liegt vollständig und
unverändert bei; neuere Entscheidungen im Pflichtenheft haben Vorrang.
Insbesondere sind BLE-Protokoll, Berechtigungen, Wiederverbindung,
Hintergrundbetrieb und Anbindungen auf echten Geräten zu prüfen. Geheimnisse
gehören weder in den Quelltext noch ins Repository.

Eine Lizenz wurde noch nicht festgelegt. Eine Übernahme von Code aus anderen
Projekten muss vor einer Veröffentlichung rechtlich geklärt werden.
