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

## Verbindung und erster Push

Am 30.11.2026 wurde lokal der Remote `origin` mit
`https://github.com/trunifom/OctaMobile.git` eingerichtet. Eine lesende
Abfrage mit `git ls-remote --symref origin` war erfolgreich und lieferte keine
Referenzen. Der Schreibzugriff wurde nicht geprüft; es wurde nichts gepusht.
Die Remote-Konfiguration liegt in der lokalen Git-Konfiguration und wird nicht
mit Commits übertragen.

Der lokale Branch heißt `master` und hat noch keinen Upstream. Wenn der Nutzer
den ersten Push selbst ausführen möchte, kann er nach Prüfung des Repositorys
und seiner Zugangsdaten folgenden Befehl verwenden:

```powershell
git push -u origin master
```

Dieser Befehl erstellt bei leerem Remote den Branch `master` und richtet
dessen Upstream ein. Falls auf GitHub inzwischen Inhalte angelegt wurden,
zuerst deren Verlauf prüfen und nicht erzwingen. `git remote -v` und
`git status -sb` zeigen die lokale Verbindung und den Branchstatus.
