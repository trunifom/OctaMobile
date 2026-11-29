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

Wesentliche Invarianten:

- höchstens ein aktiver Eintrag
- identischer Wechselzeitpunkt für Schließen und Öffnen
- wiederholter Start derselben Tätigkeit ist idempotent
- abgeschlossene Einträge behalten UTC-Instant
- monotone Zeit wird mit Wanduhr verglichen
- ungesicherte Zustände werden sichtbar/unsicher
- Änderungen brauchen einen Begründungstext
- Überlappungen werden abgelehnt

## Persistenz

Version 1 des Datenmodells enthält:

- `activities`
- `projects`
- `time_entries`
- `entry_changes`

`time_entries` speichert Start als UTC-Millis, optional monotone Millisekunden,
Ende, Quelle, Unsicherheitsmarker und optionales Projekt. `entry_changes`
bewahrt Vorher-Zustand, Änderungszeitpunkt, Typ und Begründung.

SQLite-Operationen für Wechsel, Stop und Korrektur laufen über Transaktionen.
Eine zusätzliche aktive Sitzung oder ein nicht eindeutiges aktives Ergebnis wird
nicht still akzeptiert.

## Fehlermodell

Ein P1-Fehler gehört zu einer der drei Gruppen:

- `OM-TIME-INPUT-*`: ungültige Eingabe
- `OM-TIME-OVERLAP-*`: Intervallüberschneidung
- `OM-TIME-DB-*`: Persistenz-/Invarianzfehler

Ein vollständiger Katalog befindet sich in `docs/ERROR_HANDLING.md`.

## Threads

Der ViewModel führt Datenbankzugriffe auf `Dispatchers.IO` aus. Zustände werden
für Compose auf dem Main-Thread aktualisiert. Keine Datenbankarbeit läuft in
Compose-Callbacks direkt.

## Noch nicht implementiert

- Room/Migration oder eine spätere Datenbankschema-Migration
- vollständige Korrektur-/Löschoberfläche
- CSV/JSON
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
