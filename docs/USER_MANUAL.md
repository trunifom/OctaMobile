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
6. Aktive Einträge werden derzeit allgemein mit einer Prüfmeldung angezeigt;
   eine vollständige Wiederherstellung und Entscheidungsmöglichkeit fehlen.

## Datenspeicherung

Die Arbeitszeitdaten werden lokal in der app-privaten SQLite-Datenbank
gespeichert. Das Android-Backup ist im Grundgerüst deaktiviert. Eine eigene
Sicherung und ein Import werden in einer späteren P1/P4-Erweiterung umgesetzt.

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

## Fehler

Fehler werden in der Oberfläche verständlich angezeigt. Die App zeigt keine
Technologiestacktrace oder vollständige Geräte-/Gerätekennungen. Ein
Datenbankfehler kann etwa durch einen stabilen Fehlercode gekennzeichnet sein.

## Noch nicht verfügbar

- Keine BLE-Würfelverbindung
- Keine Hardwareakzeptanz
- Keine CSV- oder JSON-Sicherung
- Keine Korrektur-/Löschoberfläche
- CSV-Export ist als ungeprüfter Entwurf vorhanden; er ist nicht als Sicherung
  geeignet und kann bei archivierten Tätigkeiten oder Projekten Namen verlieren.
- Keine Benachrichtigungsdokumentation als laufender Dienst
- Keine Musik-, Cast-, Hue- oder YouTube-Music-Funktion

## Voraussetzungen

Für den nächsten Build sind JDK 17, Android Studio/SDK und optional ein
physisches Android-Gerät erforderlich. Diese wurden vom Nutzer noch nicht
installiert bzw. waren zum bisherigen Prüfzeitpunkt nicht verfügbar.
