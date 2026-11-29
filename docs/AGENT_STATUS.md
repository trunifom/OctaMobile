# KI-Agenten-Status

**Pfad:** `docs/AGENT_STATUS.md`
**Zweck:** Liefert KI-Agenten einen prüfbaren, kurzen Fortschrittsstand.

## Aktueller Stand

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
6. Bei erfolgreichen Checks Änderungen einzeln prüfen und committen.

## Offene Entscheidungen

- Q-05 konkrete Abnahmegeräte/Würfelgenerationen.
- Q-08 Aufbewahrung/Backup für Arbeitszeitdaten.
- Q-09 späteres Sideloading/Play-Veröffentlichung.
- P3: Q-01 und Q-02 bleiben für Würfelsemantik offen.

## Commit-Regel

Nur vollständig integrierte und verifizierte Funktionen committen. Das Commit-
Format enthält Datum, Bereich und ausführliche Änderungen sowie den
vorgeschriebenen Co-author-Trailer. Pushen erfolgt niemals ohne ausdrückliche
Anweisung.
