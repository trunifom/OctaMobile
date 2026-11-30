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

Version 3 des Datenmodells enthält:

- `activities`
- `projects`
- `time_entries`
- `entry_changes`

`time_entries` speichert Start als UTC-Millis, optional monotone Millisekunden,
Ende, Quelle, Unsicherheitsmarker und optionales Projekt. `entry_changes`
bewahrt Änderungszeitpunkt, Typ, Begründung und bei Korrektur/Löschung die
vorherigen Zeitgrenzen. Neue manuelle Journalvermerke enthalten zusätzlich
versionierte Vorher-/Nachher-Snapshots aller Zeiteintragsfelder: `CREATE`
hat nur Nachher-, `CORRECT` beide und `DELETE` nur Vorherdaten. Beim Löschen
bleibt der Nachweis erhalten. Ungültige Snapshot-Daten werden mit
`OM-TIME-DB-020` abgelehnt; gleiche Änderungszeitpunkte werden nach Journal-ID
absteigend sortiert.

Für eine spätere Journal-Oberfläche bietet der Store zusätzlich einen
eintragsübergreifenden, auf 1–100 Vermerke begrenzten Seitenzugriff.
Die Reihenfolge ist die Journal-ID absteigend, nicht die veränderliche Wanduhr;
als Cursor dient die letzte ID der vorherigen Seite. Auch Nachweise gelöschter
Einträge sind so auffindbar. Neue Vermerke erscheinen beim erneuten Laden der
ersten Seite; die Seiten bilden zusammen keinen langlebigen SQLite-Snapshot.
Eine Journal-Oberfläche und Suche/Filter sind weiterhin nicht implementiert.

Manuelle Erstellung schreibt den Eintrag und einen `CREATE`-Journalvermerk
mit Begründung in derselben Transaktion. Korrektur und Löschung schreiben ihren
Vermerk ebenfalls transaktional. Scheitert der Journal-Eintrag, wird die
jeweilige Änderung zurückgerollt. Zeitintervall, Begründung sowie Existenz der
referenzierten Tätigkeit und des optionalen Projekts werden bei manueller
Erstellung und Korrektur innerhalb der Transaktion erneut geprüft. Archivierte
Referenzen bleiben für historische Einträge zulässig. Für ältere Vermerke
kennzeichnet `snapshot_version=0` die fehlenden vollständigen Snapshots;
es werden keine Daten erfunden. Die Migration 1→3 führt zuerst die Prüfung
1→2 aus, 2→3 ergänzt Journalspalten mit diesem Legacy-Marker. Androids
`SQLiteOpenHelper` führt die Schemaaktualisierung in einer Transaktion aus.
Eine Journal-UI, Export der Historie und Android-Migrationstests fehlen
beziehungsweise wurden noch nicht ausgeführt. Start, Wechsel und Stopp
erzeugen weiterhin keine vollständigen Journal-Snapshots.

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
Änderungsjournal und Synchronisierung der übrigen Operationen. Daher ist die
App derzeit nicht für echte Zeitdaten geeignet.

## CSV-Export (ungeprüfter Entwurf)

Nach der Android-Dateiauswahl liest die App Einträge und sämtliche Tätigkeiten
und Projekte einschließlich archivierter Namen innerhalb einer SQLite-Transaktion.
Fehlende Referenzen brechen die Erzeugung mit `OM-TIME-EXPORT-002` ab; es
werden keine Ersatznamen erfunden. Der Export enthält den zum Lesezeitpunkt
aktuellen Datenstand, nicht den beim Öffnen des Dateidialogs. Aktive Einträge
ohne vertrauenswürdige Zeitbasis erhalten im Export einen Unsicherheitsmarker;
dies allein verändert nicht den gespeicherten Eintrag.

CSV-Zellen werden zitiert und Anführungszeichen verdoppelt; führende und
abschließende Leerzeichen bleiben erhalten. Bei potenziellen Tabellenformeln
oder führenden Steuerzeichen wird ein Apostroph vorangestellt. Dieser Schutz
verändert betroffene Exportwerte und ist keine Garantie für alle
Tabellenprogramme oder spätere Weiterverarbeitung. Der Export schreibt UTF-8
mit BOM und lokale ISO-Zeitpunkte mit UTC-Offset, nicht mit Zeitzonen-ID.

Dateiauswahl-Ergebnisse benötigen keinen Activity-lokalen CSV-Zwischenspeicher.
Erstellung und Dateischreiben laufen im ViewModel auf `Dispatchers.IO`.
Schreib-/Schließfehler werden gemeldet; ein Provider kann eine leere oder
teilweise Datei hinterlassen. Die Ausgabe ist nicht atomar. Bei Prozessende
während des Schreibens gibt es weder Fortsetzung noch garantierte Fehlermeldung.
Der Export liegt vollständig im Speicher und kann bei großen Datenmengen
scheitern. Die Activity-Neuerstellung und Provider-Fehler sind noch nicht
auf Android getestet.

## Fehlermodell

Ein P1-Fehler gehört zu einer der drei Gruppen:

- `OM-TIME-INPUT-*`: ungültige Eingabe
- `OM-TIME-OVERLAP-*`: Intervallüberschneidung
- `OM-TIME-DB-*`: Persistenz-/Invarianzfehler

Ein vollständiger Katalog befindet sich in `docs/ERROR_HANDLING.md`.

## Threads

Das ViewModel reiht seine Lese- und Änderungsoperationen über einen Coroutine-
Mutex ein und führt Datenbankarbeit außerhalb des UI-Threads aus. Nach einer
Aktion liest es Tätigkeiten, Projekte und Einträge aus einem transaktionalen
Snapshot; der aktive Eintrag stammt aus derselben Liste. Mehrere aktive Einträge
erzeugen einen sichtbaren Fehler statt eines willkürlichen Ergebnisses.
Vorhandene Fehler- und Exportmeldungen bleiben bei Aktualisierungen erhalten.
Der Export läuft getrennt und verwendet einen eigenen Datenbank-Snapshot.
Diese Koordination gilt nur für das ViewModel; externe Store-Aufrufer und
Prozessende benötigen weiterhin die Datenbankinvarianten. Der Clock-Check
kann auf die Engine-Synchronisation warten. Coroutine- und Android-Tests sind
noch nicht ausgeführt.

## Startoberfläche

Eine `LazyColumn` enthält Statuskarte, untereinander angeordnete Aktionen,
Tätigkeiten, Projekte und höchstens 20 aktuelle Einträge. Damit sind die
Bereiche nicht mehr auf mehrere feste Scrollhöhen verteilt. Überschriften
sind semantisch gekennzeichnet; Start- und Archivierungsaktionen erhalten
Beschreibungen mit Tätigkeits- beziehungsweise Projektnamen. Der Dialog
speichert die ausgewählte Projekt-ID statt eines Listenindexes und verlangt
eine neue Auswahl, wenn dieses Projekt verschwindet. Dialogeingaben sind für
Activity-Neuerstellung speicherbar.

Im festen Hell-/Dunkeltheme wurde der Kontrast der Primärfarbe und ihrer
Textfarbe rechnerisch überprüft (7,18:1 beziehungsweise 8,42:1). Dynamische
Farben, andere Farbkombinationen, TalkBack, große Schrift und kleine Displays
müssen auf Android geprüft werden. Compose-Instrumentierungstests sind als
Testquelle vorhanden, wurden aber nicht ausgeführt.

## Darstellungseinstellung

`AppearanceSettingsRepository` kapselt eine lokal gespeicherte Präferenz.
Der Android-Adapter verwendet einen pro Prozess gemeinsam verwendeten
Preferences-DataStore (`appearance_settings`), dessen Abhängigkeit in der
App-Gradle-Datei festgelegt ist. Fehlt der Schlüssel, gilt `SYSTEM`; ein
unbekannter Wert oder falscher Typ wird als Fehler behandelt. Das ViewModel
liest beim Start und übernimmt eine Änderung erst nach erfolgreichem
DataStore-Schreiben. Fehler werden ohne interne Details angezeigt; bei
unbekanntem Anfangszustand wird vorübergehend das Systemtheme verwendet.
Ein erneutes Laden oder eine ausdrückliche neue Auswahl ist möglich; defekte
Dateien werden nicht automatisch gelöscht. Während einer Operation sind
weitere Auswahlaktionen deaktiviert.

Die drei Modi steuern nur Hell-/Dunkelwahl. Dynamische Android-Farben bleiben
auf unterstützten Geräten wie bisher aktiv. Der aktuelle Implementierungsweg
nimmt einen einzigen UI-Prozess und keine externen Schreibzugriffe an; er
beobachtet spätere Änderungen anderer Prozesse nicht. JVM- und Compose-Tests
für Speicherung, Fehler und Auswahl sind hinzugefügt, aber nicht ausgeführt.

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
