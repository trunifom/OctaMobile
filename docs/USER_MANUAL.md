# OctaMobile - Benutzerhandbuch

## Aktueller Stand

OctaMobile befindet sich in der P1-Entwicklung. Die manuelle Zeiterfassung
existiert als Quellcode, wurde aber noch nicht auf einem Android-Gerät gebaut
oder ausgeführt. Bluetooth, Würfel, Musik und Smart Home sind nicht implementiert.
**Bitte noch keine echten Arbeitszeitdaten eingeben oder ihr vertrauen.**

## Geplanter P1-Arbeitsablauf

1. Projekt optional anlegen.
2. Tätigkeit anlegen.
3. Tätigkeit starten.
4. Bei Wechsel beendet die App den bisherigen Eintrag und beginnt den neuen
   Eintrag am selben Übergangszeitpunkt.
5. Einen laufenden Eintrag kann der Nutzer stoppen.
6. Nach einem Prozessneustart oder bei einer erkannten Uhrabweichung erhält der
   aktive Eintrag eine Prüfmeldung; eine vollständige Wiederherstellung und
   Entscheidungsmöglichkeit fehlen.

Die experimentelle Startseite ist als zusammenhängende Übersicht geplant:
Sie kann nach unten zu Tätigkeiten, Projekten und den letzten Zeiteinträgen
gescrollt werden. Bei mehr als 20 Zeiteinträgen wird auf die Begrenzung der
Anzeige hingewiesen; die Daten werden dadurch nicht gelöscht. Beim Anlegen
einer Tätigkeit kann ein Projekt oder ausdrücklich „Ohne Projekt“ gewählt
werden. Ist ein ausgewähltes Projekt zwischenzeitlich nicht mehr verfügbar,
ist vor dem Speichern eine neue Auswahl nötig.

## Einstellungen (experimentell)

Über **Einstellungen → Darstellung** lässt sich „Wie Android“, „Hell“ oder
„Dunkel“ wählen. „Wie Android“ folgt dem Hell-/Dunkelmodus des Geräts; auf
unterstützten Geräten bleiben dynamische Android-Farben aktiviert. Die Auswahl
wird lokal gespeichert und erst nach erfolgreichem Speichern übernommen.

Falls Einstellungen nicht gelesen werden können, erscheint eine Fehlermeldung
auf der Startseite und im Einstellungsdialog; bis zum erfolgreichen Laden wird
vorübergehend die Systemdarstellung verwendet. „Erneut laden“ versucht das
Lesen erneut. Bei einem Speicherfehler bleibt die vorherige angezeigte Auswahl
bestehen; die gewünschte Auswahl kann erneut versucht werden. Die Einstellung
und ihr Verhalten nach einem Neustart sind noch nicht auf Android geprüft.

## Datenspeicherung

Die Arbeitszeitdaten werden lokal in der app-privaten SQLite-Datenbank
gespeichert. Das Android-Backup ist im Grundgerüst deaktiviert. Eine eigene
Sicherung und ein Import werden in einer späteren P1/P4-Erweiterung umgesetzt.

Die experimentelle interne Funktion speichert für neue manuelle Nachträge,
Korrekturen und Löschungen eine Begründung und den jeweiligen Vorher-/Nachher-
Stand. Bei älteren Vermerken fehlen diese Angaben teilweise und werden nicht
erfunden. Eine Oberfläche für Nachträge und eine vollständige Änderungshistorie
sind noch nicht verfügbar oder geprüft. Die erforderliche Datenbankmigration
wurde noch nicht auf Android getestet.
Der technische Journalzugriff berücksichtigt auch gelöschte Einträge; eine
Anzeige dafür steht noch nicht zur Verfügung.

## Uhrzeit und Unsicherheit

Start- und Endpunkte werden als UTC-Zeitstempel gespeichert. Die Anzeige erfolgt
in der lokalen Gerätezeitzone. Wird beim Stoppen oder Wechseln eine starke Abweichung zwischen
Wanduhr und monotoner Gerätedauer erkannt, wird der Eintrag als unsicher
gekennzeichnet. Die laufende Dauer wird bei einem im aktuellen Prozess
gestarteten Eintrag mit der monotonen Uhr angezeigt. Bei widersprüchlicher
Uhr oder nach Prozessneustart wird keine verlässliche Dauer angezeigt.
Eine zwischen zwei Prüfungen zurückgenommene Uhränderung kann unentdeckt bleiben.

Nach einem Prozess- oder Geräte-Neustart kann ein laufender Eintrag eine
Wiederherstellungsprüfung erfordern. Bis dahin kann die App ihn nicht als
vollständig sicher bestätigen.

Die experimentelle Oberfläche verarbeitet ihre Aktionen nacheinander und
aktualisiert die angezeigten Daten aus einem gemeinsamen Datenbankstand.
Fehler- und Exportmeldungen sollen bei einer Aktualisierung sichtbar bleiben.
Dieses Verhalten ist noch nicht auf Android geprüft.

## Fehler

Fehler werden in der Oberfläche verständlich angezeigt. Die App zeigt keine
Technologiestacktrace oder vollständige Geräte-/Gerätekennungen. Ein
Datenbankfehler kann etwa durch einen stabilen Fehlercode gekennzeichnet sein.

## CSV-Export (experimentell)

Nach der Warnung kann ein Speicherziel über die Android-Dateiauswahl gewählt
werden; Abbrechen speichert nichts. Der Export enthält den Datenstand nach der
Dateiauswahl und berücksichtigt auch archivierte Tätigkeiten und Projekte.
Er enthält persönliche Zeitdaten und ist **keine Sicherung**. Die Datei enthält
UTC-Zeitpunkte und lokale Zeiten mit UTC-Offset. Bei als unsicher erkannten
Einträgen steht in der Spalte `unsicher` „ja“.

Zum Schutz vor Tabellenformeln kann ein Apostroph am Anfang betroffener Werte
ergänzt werden. Der Schutz hängt vom verwendeten Tabellenprogramm ab; Dateien
nicht unbedacht öffnen oder weitergeben. Bei Schreibfehlern kann eine leere
oder unvollständige Datei zurückbleiben; auch Fehler vor dem Schreiben können
eine bereits angelegte leere Datei hinterlassen. Datei prüfen und gegebenenfalls selbst
löschen. Wird die App beim Schreiben beendet, kann dies ohne Abschlussmeldung
passieren. Export und Wiederherstellung nach Activity-/Prozessneustart sind
noch nicht auf Android geprüft.

## Noch nicht verfügbar

- Keine BLE-Würfelverbindung
- Keine Hardwareakzeptanz
- Keine CSV- oder JSON-Sicherung
- Keine Korrektur-/Löschoberfläche
- CSV-Export ist nur ein ungeprüfter Entwurf und nicht als Sicherung geeignet.
- Keine Benachrichtigungsdokumentation als laufender Dienst
- Keine Musik-, Cast-, Hue- oder YouTube-Music-Funktion

## Voraussetzungen

Für den nächsten Build sind JDK 17, Android Studio/SDK und optional ein
physisches Android-Gerät erforderlich. Diese wurden vom Nutzer noch nicht
installiert bzw. waren zum bisherigen Prüfzeitpunkt nicht verfügbar.
