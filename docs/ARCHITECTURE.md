# OctaMobile - Software- und Architektur dokumentiert

## Zielbild

OctaMobile ist eine native Android-App aus Kotlin und Jetpack Compose. P1 ist
vollständig app-lokal: keine Netzwerk-, Account-, Würfel- oder Fremdprojekt-
Abhängigkeit.

## Schichten

```text
Compose-Oberfläche
  -> TimeTrackingViewModel
  -> TimeTrackingEngine
  -> TimeTrackingStore
  -> OctaDatabase/SQLite
```

Die Uhr ist hinter einer `Clock`-Schnittstelle gekapselt. Das macht Domain-Regeln
und Zeitwechsel in JVM-Unit-Tests prüfbar.

## P1-Domain

Die Domain enthält:

- `Activity`
- `Project`
- `TimeEntry`
- `EntryChange`
- `TimeTrackingEngine`
- `TimeRules`
- `InvalidInputException`
- `OctaTimeException`
- `ActiveRecoveryStatus`

Angestrebte Invarianten (P1 ist noch nicht vollständig abgesichert):

- höchstens ein aktiver Eintrag
- identischer Wechselzeitpunkt für Schließen und Öffnen
- wiederholter Start derselben Tätigkeit ist idempotent
- abgeschlossene Einträge behalten UTC-Instant
- monotone Zeit wird mit Wanduhr verglichen
- ungesicherte Zustände werden sichtbar/unsicher
- Änderungen brauchen einen Begründungstext
- Überlappungen werden abgelehnt

## Persistenz

Version 2 des Datenmodells enthält:

- `activities`
- `projects`
- `time_entries`
- `entry_changes`

`time_entries` speichert Start als UTC-Millis, optional monotone Millisekunden,
Ende, Quelle, Unsicherheitsmarker und optionales Projekt. `entry_changes`
bewahrt Vorher-Zustand, Änderungszeitpunkt, Typ und Begründung.

SQLite-Operationen für Wechsel, Stop und Korrektur laufen über Transaktionen.
Ein partieller eindeutiger Index auf eine Konstante verhindert mehrere aktive
Einträge. Migration 1→2 bricht bei bereits mehrfach aktiven Einträgen ab und
löscht diese nicht. Start/Wechsel und Stopp prüfen den aktiven Eintrag in der
Transaktion erneut. Zeitpunkte vor oder gleich dem Start werden abgelehnt.
Die Migration muss noch auf Android geprüft werden.

Manuelles Einfügen, Korrektur und Start prüfen Überschneidungen innerhalb der
Schreibtransaktion. Das Archivieren prüft dort erneut auf einen aktiven Eintrag.
Android-Integrationstests für Parallelität, Rollback und Überschneidungen sind
vorhanden, aber noch nicht ausgeführt.

Im selben Prozess gestartete Einträge können eine monotone Laufzeit anzeigen,
solange Wanduhr und monotone Uhr nicht widersprechen. Neu geladene aktive
Einträge gelten als prüfbedürftig; sie erhalten beim Stoppen oder Wechseln den
Unsicherheitsmarker. Bei erkannten Uhrabweichungen blendet die UI die Dauer
aus. Eine Änderung, die zwischen zwei Prüfungen zurückgenommen wird, kann
unentdeckt bleiben.

Offen: Eine vollständige Wiederherstellungs-/Korrekturoberfläche,
vollständige Eingabevalidierung direkt an allen Store-Grenzen, ein vollständiges
Änderungsjournal und Synchronisierung der übrigen Operationen. Der CSV-Export liest nur nicht archivierte
Namen und ist bei Activity-Neustart und Schreibfehlern nicht robust. Daher ist
die App derzeit nicht für echte Zeitdaten geeignet.

## Fehlermodell

Ein P1-Fehler gehört zu einer der drei Gruppen:

- `OM-TIME-INPUT-*`: ungültige Eingabe
- `OM-TIME-OVERLAP-*`: Intervallüberschneidung
- `OM-TIME-DB-*`: Persistenz-/Invarianzfehler

Ein vollständiger Katalog befindet sich in `docs/ERROR_HANDLING.md`.

## Threads

Das ViewModel führt Datenbankzugriffe grundsätzlich auf `Dispatchers.IO` aus.
Der CSV-Dateischreibpfad läuft derzeit jedoch auf dem UI-Thread und muss
überarbeitet werden. Zustand und Fehler konkurrierender Aktualisierungen sind
ebenfalls noch nicht ausreichend abgesichert.

## Noch nicht implementiert

- Android-Migrationstests und weitere Migrationspfade
- vollständige Korrektur-/Löschoberfläche
- geprüfter CSV-Export sowie JSON-Sicherung
- Benachrichtigungs-/Foreground-Service-Lebenszyklus
- BLE
- Musik

## Projektstruktur

- `app/src/main/java/app/octamobile/MainActivity.kt`: Android-Entrypoint,
  Compose-Oberfläche und ViewModel
- `app/src/main/java/app/octamobile/domain`: reine Fachlogik und Uhrabstraktion
- `app/src/main/java/app/octamobile/data`: Store-Vertrag und SQLite-Adapter
- `app/src/main/java/app/octamobile/ui/theme`: Material-Theme, Farben und Typografie
- `app/src/main/res`: Manifest-Ressourcen, Strings, Theme, Icons und Datenschutz-
  Regeln für Backup/Transfer
- `app/src/test/java`: JVM-Unit-Tests mit Fakes statt Android-Hardware

## Architekturgrenzen

Die Domain darf keine Android-Klassen voraussetzen. Android-Adapter dürfen
`Clock`, SQLite und UI implementieren. Hardwaretests werden von Unit-/JVM-
Tests getrennt dokumentiert.
