# KI-Agenten-Status

**Pfad:** `docs/AGENT_STATUS.md`
**Zweck:** Liefert KI-Agenten einen prüfbaren, kurzen Fortschrittsstand.

## Aktueller Stand

**Warnung:** Frühere Aussagen, P1 oder CSV seien fertig, waren verfrüht.
Kein Kotlin-/Android-Build oder Testlauf hat stattgefunden; keine echten
Arbeitszeitdaten verwenden. Die untenstehenden historischen Einträge
beschreiben Codeänderungen, keine Abnahme.

| Datum/Uhrzeit | Commit/HEAD | Bereich | Status | Nachweis / Grenzen |
|---|---|---|---|---|
| 29.11.2026 21:46 CET | `323e543` (Grundgerüst-Dokumentationsstand); neue Änderungen uncommitted | P0 | blockiert | Kein JDK 17, kein Android Studio/SDK, kein `adb`; keine Installation zugelassen. |
| 29.11.2026 21:55 CET | kein Commit für P1; Arbeitsbaum enthält uncommitted Änderungen | P1 manuelle Erfassung | begonnen, nicht verifiziert | SQLite/Compose/Domain ergänzt; Build, Tests und Gerätetest noch nicht ausgeführt. |
| 29.11.2026 21:55 CET | kein Commit; Arbeitsbaum enthält uncommitted Änderungen | P1 Fehler-/Korrekturhärtung | begonnen, nicht verifiziert | Errorcodes, Recoverystatus, Archivierung, manuelle Einträge und Änderungsjournal ergänzt; Syntax-/Buildprüfung fehlt. |
| 29.11.2026 22:00 CET | `e8f6573` | P1 Basis-/Härtungscommit | commit erstellt, noch nicht Android-verifiziert | Umfangreiche P1-Quelle, Unit-Test-Dateien und vier Dokumenttypen committed. JDK 17/Android SDK/ADB fehlen; kein Build, kein Testlauf und kein Gerätetest. |
| 29.11.2026 22:03 CET | e8f6573; neue Änderungen uncommitted | Android-Projektbasis und GUI | begonnen, nicht verifiziert | Material-3-Theme, deutsche Ressourcen, Manifest, Backup-Ausschlüsse, App-Symbol und Archivierungsaktionen ergänzt. Keine Laufzeitberechtigungen angefordert. Kein Build oder Gerätetest. |
| 29.11.2026 22:07 CET | `ad079b3`; neue Änderungen uncommitted | P1 CSV/Migration | begonnen, nicht verifiziert | UTF-8-CSV-Domainformatierung, Formel-Injektionsschutz und explizite Datenbankversionskonstanten ergänzt. Kein Android-Build-/Testlauf. |
| 29.11.2026 22:09 CET | `49f359d` | P1 CSV/Migration | commit erstellt, nicht Android-verifiziert | CSV-Domainformatierung, Formula-Injektionsschutz, DST-/Zeitzonentests und konservative Migrationserkennung committed. Kein Build, kein Testlauf, kein Gerätetest. |
| 29.11.2026 22:10 CET | `49f359d`; neue Änderungen uncommitted | P1 CSV-Android-Export | begonnen, nicht verifiziert | Storage-Acess-Framework-Dateiauswahl, UTF-8/BOM-Ausgabe, Exportwarnung und Erfolgs-/Fehlerstatus ergänzt. Kein Build, kein Testlauf, kein Gerätetest. |
| 29.11.2026 22:12 CET | `a5b0e79` | P1 CSV-Android-Export | commit erstellt, nicht Android-verifiziert | SAF-Export, Bestätigungswarnung, UTF-8/BOM und sichtbare Exportfehler committed. Kein Build, kein Testlauf, kein Gerätetest. |
| 30.11.2026 07:42 CET | `1ae8e1b` | P1-Datenbanksicherheit | commit erstellt, nicht Android-verifiziert | Version-2-Migration für aktive Einträge, transaktionale Idempotenz und Stopp; SQLite-Index und Rollback isoliert mit Node/SQLite geprüft. Android-Instrumentierungstests hinzugefügt, nicht ausgeführt; Gradle-Aufruf scheiterte mangels Java vor Beginn der Tasks. |
| 30.11.2026 07:49 CET | `7d64753` | P1-Transaktionen | commit erstellt, nicht Android-verifiziert | Überschneidungs- und Archivprüfungen in Transaktionen; Android-Tests für Parallelität und Rollback ergänzt, nicht ausgeführt. |
| 30.11.2026 07:52 CET | `9d9194e` | P1-Uhr und Wiederherstellung | commit erstellt, nicht Android-verifiziert | Monotone Anzeige für im Prozess gestartete Einträge; bei Prozessneustart oder Uhrabweichung keine verlässliche Dauer und beim Schließen unsicher. Tests hinzugefügt, nicht ausgeführt. |
| 30.11.2026 07:56 CET | `bd830d1` | CSV-Export | commit erstellt, nicht Android-verifiziert | Transaktionaler Snapshot inklusive Archivnamen, explizite Referenzfehler, SAF-Ergebnis ohne Activity-Zwischenspeicher, IO-Schreibpfad, Formula-Minderung und Tests. Die verwendeten SELECTs wurden isoliert mit Node/SQLite geprüft; Kotlin/Android wurde dabei nicht ausgeführt. Gradle scheitert vor den Tasks an fehlendem Java. Teil-Dateien und Prozessabbruch bleiben möglich. |
| 30.11.2026 09:13 CET | `a44f761` | Manuelle Änderungen | commit erstellt, nicht Android-verifiziert | CREATE-Journal mit Grund und erneute transaktionale Validierung von Begründung, Intervall und Referenzen; Tests hinzugefügt, nicht ausgeführt. Vorher-/Nachher-Journal bleibt unvollständig. |
| 30.11.2026 09:15 CET | `f0324aa` | UI-Aktualisierung | commit erstellt, nicht Android-verifiziert | ViewModel-Operationen serialisiert und konsistenter SQLite-Snapshot; Fehler-/Exportmeldungen bleiben erhalten. Coroutine-Tests ergänzt, nicht ausgeführt. |
| 30.11.2026 09:27 CET | `539127b` | Journal und Migration 1/2→3 | commit erstellt, nicht Android-verifiziert | Versionierte Vorher-/Nachher-Snapshots für neue manuelle Änderungen; Legacy-Journal bleibt unvollständig markiert. Tatsächliche Schema-/Spaltendefinitionen und DDL-Rollback isoliert mit Node/SQLite geprüft; Kotlin/Android- und Migrationstests nicht ausgeführt. |
| 30.11.2026 09:29 CET | `29b7e36` | Journal-Seitenzugriff | commit erstellt, nicht Android-verifiziert | Eintragsübergreifende Cursor-Seiten auch für gelöschte Einträge; verwendete SQL-Abfragen isoliert mit Node/SQLite geprüft. Android-Testquellen ergänzt, nicht ausgeführt; Journal-Oberfläche fehlt. |
| 30.11.2026 09:36 CET | `5bf44b9` | Startoberfläche | commit erstellt, nicht Android-verifiziert | Gemeinsames Scrolllayout, Statuskarte, Screenreader-Beschriftungen, stabile Projektwahl und verbesserter Dunkelkontrast. Kontrast der festen Primärfarbpaare mit Node berechnet; Compose-Tests ergänzt, Gradle-Tasks mangels Java nicht gestartet. |
| 30.11.2026 10:18:37 CET | `4a1566e` | Darstellungseinstellung | commit erstellt, nicht Android-verifiziert | System/Hell/Dunkel per DataStore und GUI, explizite Lese-/Schreibfehler und Testquellen. Neue Gradle-Abhängigkeit noch nicht aufgelöst; Gradle-Aufruf scheiterte vor den Tasks mangels Java. |
| 30.11.2026 12:07 CET | `6de1398` (HEAD bei Einrichtung) | GitHub-Verbindung | lokal eingerichtet | `origin` auf das vom Nutzer angegebene Repository gesetzt; `git ls-remote --symref origin` erfolgreich ohne Referenzen. Kein Push; Schreibzugriff ungeprüft. Remote-Konfiguration ist nicht Teil eines Commits. |
| 30.11.2026 12:09 CET | `d3e6d6b` | Erster GitHub-Push | auf GitHub bestätigt | Lesende Abfrage zeigt GitHub-`master` und `HEAD` auf demselben Commit wie der damalige lokale `master`; `origin/master` ist als Upstream eingerichtet. Spätere lokale Commits sind separat zu pushen. |

> Bei jeder neuen Agentensitzung zuerst `git status`, `git log -1`, Buildstatus,
> Dokumentstatus und dieses Dokument lesen. Ein Eintrag darf erst nach
> tatsächlich ausgeführten Checks auf `erledigt` gesetzt werden.

## Verbindliche Definitionen

- **entwurf/existiert:** Quelltext oder Dokument wurde geändert.
- **automatisiert getestet:** Ein tatsächlicher Testlauf auf einer dokumentierten
  Toolchain wurde ausgeführt.
- **gebaut:** `assembleDebug`, `lintDebug` und die betroffenen Gradle-Tasks
  wurden tatsächlich ausgeführt.
- **gerätetest:** Ein physisches oder geeignetes Android-Gerät wurde verbunden
  und das beobachtete Ergebnis protokolliert.
- **fertig:** Nur nach Build, relevanten Tests, Dokumentation und offenem
  Geräte-/Hardwarestatus.

## Nächste verifizierbare Schritte

1. JDK 17 bereitstellen.
2. Android Studio/SDK bereitstellen und `local.properties` lokal konfigurieren.
3. `.\gradlew.bat :app:testDebugUnitTest` ausführen.
4. `.\gradlew.bat :app:lintDebug` ausführen.
5. `.\gradlew.bat :app:assembleDebug` ausführen.
6. Android-Instrumentierung mit `.\gradlew.bat :app:connectedDebugAndroidTest`
   auf einem geeigneten Gerät ausführen. BLE-Hardware ist dafür nicht nötig.
7. Uhr-/Neustartlogik, alle Überlappungs- und Änderungsjournalpfade sowie
   CSV-Sicherheit, Provider-Schreibfehler und Activity-/Prozesslebenszyklus
   vor produktiver Nutzung prüfen und verbleibende Mängel beheben.

## Offene Entscheidungen

- Q-05 konkrete Abnahmegeräte/Würfelgenerationen.
- Q-08 Aufbewahrung/Backup für Arbeitszeitdaten.
- Q-09 späteres Sideloading/Play-Veröffentlichung.
- P3: Q-01 und Q-02 bleiben für Würfelsemantik offen.

## Commit-Regel

Der Nutzer hat am 29.11.2026 ausdrücklich auch ungeprüfte lokale Commits
erlaubt. Diese müssen im Committext und hier als ungeprüft gekennzeichnet
werden; sie sind keine fertigen Funktionen. Pushen erfolgt niemals ohne
ausdrückliche Anweisung. Den Hash des eigenen Status-Commits liefert `git log`,
da ein Commit seinen eigenen Hash nicht stabil enthalten kann.
