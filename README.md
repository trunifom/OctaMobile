# OctaMobile

Eigenständige Android-App für die spätere Steuerung mit Timeular-/ZEI-Würfeln.
OctaMobile ist ein separates Projekt; weder OctaLedger noch OctaPiHub oder ein
Raspberry Pi sind zum Betrieb erforderlich. Das Projekt ist nicht mit den
Herstellern der Würfel verbunden.

## Stand

**Experimenteller Entwicklungsstand: nicht für echte Arbeitszeitdaten
verwenden.** P1 ist weder gebaut noch getestet. Insbesondere sind
Wiederherstellung, Uhrzeitänderungen, parallele Befehle und Export noch nicht
zuverlässig abgesichert.

Die manuelle Zeiterfassung ist als erste vertikale P1-Implementierung vorhanden:
Tätigkeiten und Projekte können lokal angelegt, Tätigkeiten gestartet/gewechselt/
gestoppt und aktive sowie abgeschlossene Einträge in SQLite gespeichert werden.
Ein Build oder Gerätetest wurde noch nicht durchgeführt, weil JDK 17/Android
SDK heute nicht installiert werden konnten. Bluetooth, Würfelverbindungen,
Aktionen, Hue, Musik und Hintergrundbetrieb sind weiterhin nicht implementiert.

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

## Dokumentation

- [KI-Agenten-Status](docs/AGENT_STATUS.md): Fortschritt, Commit-/Buildstatus,
  offene Entscheidungen und nächste verifizierbare Schritte
- [Benutzerhandbuch](docs/USER_MANUAL.md): Bedienung, lokale Datenhaltung,
  Unsicherheit und noch offene Funktionen
- [Software- und Architektur](docs/ARCHITECTURE.md): Schichten, Datenmodell,
  Invarianten, Threads und technische Grenzen
- [Fehlerbehandlung](docs/ERROR_HANDLING.md): Fehlerklassen und stabile Codes
- [GitHub-Vorbereitung](docs/GITHUB_SETUP.md): Repository-Setup und
  Veröffentlichungsprüfungen vor einer späteren Freigabe
- [Android-Projekt und GUI](docs/ANDROID_PROJECT.md): Ressourcen, Theme,
  Berechtigungen, Manifest, Datenhaltung und nächste Buildprüfungen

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
