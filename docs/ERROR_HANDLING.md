# OctaMobile - Fehlerbehandlung

## Grundsatz

Ein Daten- oder Eingabefehler darf keine Arbeitszeit erfinden oder still
überschreiben. Öffentliche Fehlermeldungen enthalten keine Stacktraces,
persönlichen Daten oder vollständigen Gerätekennungen.

## Fehlerklassen

| Präfix | Bedeutung | Sichtbares Verhalten |
|---|---|---|
| `OM-TIME-INPUT-*` | Ungültige Tätigkeit, Projekt, Name oder Begründung | Benutzerfreundliche Validierungsnachricht; kein Datenzustand. |
| `OM-TIME-OVERLAP-*` | Zeitintervalle würden sich überschneiden | Abgelehnt mit Hinweis auf bestehenden Eintrag. |
| `OM-TIME-DB-*` | SQLite-/Invarianz-/Transaktionsproblem | Sichtbare Meldung; Diagnosecode für Support. |
| `OM-TIME-EXPORT-*` | Fehler beim Lesen, Erzeugen oder Speichern eines Exports | Sichtbare Meldung; eine angelegte Datei kann unvollständig sein. |
| `OM-SETTINGS-*` | Darstellungseinstellungen können nicht gelesen oder gespeichert werden | Sichtbare Meldung; bestehende Auswahl bleibt bei einem Schreibfehler angezeigt. |

## Aktuelle Codes

| Code | Bedeutung |
|---|---|
| `OM-SETTINGS-001` | Darstellungseinstellungen konnten nicht gelesen werden; erneutes Laden ist möglich. |
| `OM-SETTINGS-002` | Gespeicherter Darstellungswert hat einen unbekannten Wert oder falschen Datentyp. |
| `OM-SETTINGS-003` | Eine Änderung der Darstellungseinstellung konnte nicht gespeichert werden. |
| `OM-TIME-INPUT-001` | Ungültige oder unbekannte Eingabe. |
| `OM-TIME-INPUT-002` | Korrekturbegründung zu kurz. |
| `OM-TIME-INPUT-003` | Korrekturbegründung zu lang. |
| `OM-TIME-INPUT-004` | Laufende Tätigkeit darf nicht archiviert werden. |
| `OM-TIME-INPUT-005` | Wechsel oder Stopp liegt nicht nach dem Beginn; Eintrag bleibt aktiv, Uhr prüfen. |
| `OM-TIME-OVERLAP-001` | Neuer oder korrigierter Eintrag überschneidet bestehenden Eintrag. |
| `OM-TIME-EXPORT-001` | Dateiauswahl fehlt oder die CSV-Zieldatei konnte nicht geöffnet oder gespeichert werden; Datei gegebenenfalls prüfen/löschen. |
| `OM-TIME-EXPORT-002` | Exportdaten konnten nicht gelesen oder verarbeitet werden, etwa wegen einer fehlenden Tätigkeits- oder Projektreferenz. |
| `OM-TIME-DB-001` | Datenbankaktualisierung ohne oder mit ungültigem/fehlendem Migrationspfad. |
| `OM-TIME-DB-002` | Mehrere aktive Einträge gefunden. |
| `OM-TIME-DB-003` | Neuer Eintrag konnte nicht eingefügt werden. |
| `OM-TIME-DB-004` | Stop ohne aktiven Eintrag. |
| `OM-TIME-DB-005` | Stop-Update traf keinen eindeutigen Eintrag. |
| `OM-TIME-DB-006` | Allgemeiner Datenbank-/IO-Fehler ohne vertrauliche Exception-Ausgabe. |
| `OM-TIME-DB-007` | Wechsel konnte aktiven Eintrag nicht atomar schließen. |
| `OM-TIME-DB-008` | Manueller Eintrag erhielt keine gültige Speicher-ID. |
| `OM-TIME-DB-009` | Tätigkeit konnte nicht archiviert werden. |
| `OM-TIME-DB-010` | Projekt konnte nicht archiviert werden. |
| `OM-TIME-DB-011` | Aktiver Eintrag verhindert zweiten aktiven Eintrag. |
| `OM-TIME-DB-012` | Manueller Eintrag konnte nicht eingefügt werden. |
| `OM-TIME-DB-013` | Zu korrigierender Eintrag fehlt. |
| `OM-TIME-DB-014` | Korrektur würde Einträge überschneiden. |
| `OM-TIME-DB-015` | Korrektur konnte nicht gespeichert werden. |
| `OM-TIME-DB-016` | Zu löschender Eintrag fehlt. |
| `OM-TIME-DB-017` | Laufender Eintrag darf nicht gelöscht werden. |
| `OM-TIME-DB-018` | Eintrag konnte nicht gelöscht werden. |
| `OM-TIME-DB-019` | Änderungsjournal konnte nicht gespeichert werden. |
| `OM-TIME-DB-020` | Ein versionierter Änderungsnachweis enthält fehlende, ungültige oder widersprüchliche Snapshotdaten. |
