# OctaMobile - GitHub-Repository-Vorbereitung

**Stand:** 30.11.2026

Das lokale Repository ist mit dem vom Nutzer angegebenen GitHub-Repository
verbunden. Pushes führt ausschließlich der Nutzer selbst aus.

## Empfohlene Repository-Information

- Name: `OctaMobile`
- Sichtbarkeit: privat bis Lizenz und Veröffentlichung geklärt sind
- Beschreibung: Native Android-App für lokale Zeiterfassung, Würfelsteuerung,
  lokale Musik und spätere Smart-Home-Funktionen
- Sprache: Kotlin
- Lizenz: noch nicht festgelegt

## Empfohlene Dateien

- `README.md`
- `PFLICHTENHEFT_OctaMobile.md`
- `docs/AGENT_STATUS.md`
- `docs/USER_MANUAL.md`
- `docs/ARCHITECTURE.md`
- `docs/ERROR_HANDLING.md`
- `docs/GITHUB_SETUP.md`
- `.gitignore`

## Vor Veröffentlichung prüfen

- Application-ID `app.octamobile`
- eigene Signatur
- Lizenz für übernommene Konzepte/Code
- Android-Target-/Compile-/Store-Anforderungen
- Backup-/Exportdatenschutz
- keine persönlichen Daten in Testfixtures
- keine lokalen SDK-Pfade oder Signaturschlüssel

## Empfohlene erste GitHub-Labels

- `P0-toolchain`
- `P1-time-tracking`
- `P2-cube-spike`
- `hardware-test`
- `needs-user-decision`
- `bug`
- `documentation`

## Verbindung und Push

Am 30.11.2026 wurde lokal der Remote `origin` mit
`https://github.com/trunifom/OctaMobile.git` eingerichtet. Der Nutzer hat
den ersten Push selbst ausgeführt. Am 30.11.2026 um 12:09 CET bestätigte eine
lesende Abfrage mit `git ls-remote --symref origin`, dass GitHub-`master` und
der damalige lokale `master` auf `d3e6d6b` zeigten. GitHub-`HEAD` verwies
ebenfalls auf `master`; der lokale Branch hatte `origin/master` als Upstream.
Spätere lokale Commits müssen separat gepusht werden.

Die Remote-Konfiguration liegt in der lokalen Git-Konfiguration und wird nicht
mit Commits übertragen. Den Push führt der Nutzer selbst aus:

```powershell
git push
```

`git remote -v` und `git status -sb` zeigen die lokale Verbindung und den
Branchstatus. Für den aktuellen Serverstand kann
`git ls-remote --symref origin` verwendet werden. Bei abweichenden Verläufen
zuerst prüfen und nicht erzwingen.
