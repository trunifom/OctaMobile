# OctaMobile - Android-Projekt, Berechtigungen und GUI

## Aktueller Aufbau

- Kotlin
- Jetpack Compose
- Material 3
- AndroidX Activity, Lifecycle und ViewModel
- Kotlin Coroutines
- Preferences-DataStore 1.1.1 für die experimentelle Darstellungseinstellung
- SQLite über `SQLiteOpenHelper`
- JUnit 4 für JVM-Unit-Tests
- Mindest-API 29
- Compile-/Target-API 35

## Berechtigungen

Die P1-Fassung fordert absichtlich keine Laufzeitberechtigungen an:

- kein Internetzugriff
- kein Bluetooth-Recht
- kein Standortrecht
- kein Speicherrecht
- keine Benachrichtigungsberechtigung
- keine Audio-, Kamera- oder Kontoberechtigung

Das Manifest enthält nur die Launcher-Activity. Daten bleiben app-privat.

Berechtigungen werden erst in der betroffenen späteren Phase ergänzt. Für BLE
werden Android-12+-`BLUETOOTH_SCAN`/`BLUETOOTH_CONNECT` und Legacy-Standort-
Regeln gesondert geprüft. Keine Berechtigung wird vorab angefordert.

## GUI

Das GUI verwendet ein eigenes Material-3-Theme mit Hell-/Dunkelmodus und
dynamischen Android-12+-Farben. Die Startansicht zeigt:

- laufende Tätigkeit
- Beginn und laufende Dauer
- Start-/Stopp-Aktion
- Tätigkeitsverwaltung
- Projektverwaltung
- Journal der letzten Einträge
- sichtbare Fehlerdialoge
- Neustart-/Unsicherheitswarnung
- lokaler Darstellungsmodus „Wie Android“, „Hell“ oder „Dunkel“

Die Oberfläche verwendet deutsche Texte. Rückmeldungen unterscheiden Leere,
Aktiv, Unsicher und Fehler.
Die Startseite verwendet eine gemeinsame scrollbare Liste und angeordnete
Aktionsschaltflächen. Für kleine Displays und große Schrift stehen Testquellen
bereit; Android-, Geräte- und TalkBack-Ergebnisse fehlen noch.

## App-Daten

- Datenbank: app-internes `octamobile.db`
- Android-Backup: deaktiviert
- Cloud-Backup: Datenbank ausgeschlossen
- Geräteübertragung: Datenbank ausgeschlossen
- keine Telemetrie
- keine App-internen Secrets

Diese Datenschutzentscheidung ist bewusst konservativ. Eine spätere eigene
Sicherung muss Nutzerwahl, Umfang und Exportwarnung enthalten.

## Ressourcen

- `values/strings.xml`: ausgewählte Benutzertexte; weitere Texte stehen derzeit direkt im Compose-Code
- `values/colors.xml`: Statusfarben
- `values/themes.xml`: Android-Window-Theme
- `ui/theme`: Compose-Theme
- `drawable`/`mipmap`: Launcher-/App-Symbol
- `xml`: Backup-/Transfer-Richtlinien

## Erforderlicher nächster Build

Ohne JDK 17 und Android SDK kann das Projekt nicht kompiliert oder gerendert
werden. Die vorgesehenen Prüfbefehle sind:

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug
```

Diese Befehle konnten mangels Java noch keine Gradle-Tasks ausführen.

## Aktuelle P1-Erweiterungen

- CSV-Domainformatierung mit UTC- und lokaler Spalte
- Schutz vor Tabellen-Spreadsheets-Formelinjektion
- app-interne SQLite-Datenbank mit Versionskonstanten
- Migration wird konservativ abgelehnt, wenn kein definierter Pfad existiert
- laufende Einträge werden beim Neustart zur Prüfung sichtbar gemacht
- CSV-Export verwendet Storage Access Framework und verlangt keine Speicherberechtigung
- CSV-Export zeigt eine Datenschutz-/Sicherheitswarnung vor der Dateiablage
