# OctaMobile - Benutzerhandbuch

## Aktueller Stand

OctaMobile befindet sich in der P1-Entwicklung. Die manuelle Zeiterfassung
existiert als Quellcode, wurde aber noch nicht auf einem Android-Gerät gebaut
oder ausgeführt. Bluetooth, Würfel, Musik und Smart Home sind nicht implementiert.

## Geplanter P1-Arbeitsablauf

1. Projekt optional anlegen.
2. Tätigkeit anlegen.
3. Tätigkeit starten.
4. Bei Wechsel beendet die App den bisherigen Eintrag und beginnt den neuen
   Eintrag am selben Übergangszeitpunkt.
5. Einen laufenden Eintrag kann der Nutzer stoppen.
6. Nach einem Neustart wird ein aktiver Eintrag sichtbar geprüft, aber nicht
   still neu gestartet.

## Datenspeicherung

Die Arbeitszeitdaten werden lokal in der app-privaten SQLite-Datenbank
gespeichert. Das Android-Backup ist im Grundgerüst deaktiviert. Eine eigene
Sicherung und ein Import werden in einer späteren P1/P4-Erweiterung umgesetzt.

## Uhrzeit und Unsicherheit

Start- und Endpunkte werden als UTC-Zeitstempel gespeichert. Die Anzeige erfolgt
in der lokalen Gerätesynchronisation. Wird eine starke Abweichung zwischen
Wanduhr und monotoner Gerätedauer erkannt, wird der Eintrag als unsicher
gekennzeichnet. Die App erfindet dabei keine fehlende Dauer.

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
- Kein Export
- Keine Benachrichtigungsdokumentation als laufender Dienst
- Keine Musik-, Cast-, Hue- oder YouTube-Music-Funktion

## Voraussetzungen

Für den nächsten Build sind JDK 17, Android Studio/SDK und optional ein
physisches Android-Gerät erforderlich. Diese wurden vom Nutzer noch nicht
installiert bzw. waren zum bisherigen Prüfzeitpunkt nicht verfügbar.
