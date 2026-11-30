# Pflichtenheft – OctaMobile

**Stand:** 29.11.2026 · **Status:** Arbeitsgrundlage für die Entwicklung, offene Punkte siehe § 19
**Projekt:** eigenständige Android-App · **Sprache der Oberfläche:** Deutsch

> **Wichtig:** OctaMobile enthält experimentellen, nicht gebauten P1-Code. Die
> Anforderungen in diesem Dokument beschreiben **Soll-Zustände**, keine bereits
> vorhandenen Funktionen. Weder Android-Build noch Würfel, Hintergrundbetrieb,
> Musik, Cast oder Hue wurden in OctaMobile getestet.
>
> Priorität hat die Unterstützung des Arbeitsalltags: **Zeiterfassung mit und
> ohne Würfel, alltagstaugliche Bedienung und Musik**. Hue und andere
> Smart-Home-Anbindungen sind spätere Erweiterungen. OctaMobile muss **ohne
> Raspberry Pi, OctaPiHub, OctaLedger und Timeular-Cloud** funktionieren.

## 1. Zweck, Herkunft und Geltung

Dieses Pflichtenheft soll KI-Agenten und menschlichen Entwicklern ermöglichen,
in kleinen, überprüfbaren Schritten eine eigenständige native Android-App zu
entwickeln. Es basiert auf:

1. der Nutzerentscheidung vom 29.11.2026: eigenständige Android-App, mobil und
   optional als Dauer-Hub; Zeiterfassung und Musik zuerst; Hue/Smart Home später;
   lokale Musik, Webradio und zunächst YouTube Music als Streamingwunsch;
2. der vollständig übernommenen historischen
   [Recherche zur Android-App](RECHERCHE_CubeHub-Android-App.md);
3. Konzepten und Protokollwissen der separaten Projekte OctaLedger und
   OctaPiHub, ohne deren Code ungeprüft zu übernehmen;
4. den in § 20 angegebenen, am 29.11.2026 recherchierten Quellen.

**Rangfolge bei Widersprüchen:** ausdrückliche neuere Nutzerentscheidung >
dieses Pflichtenheft > historische Recherche. Die Recherche bleibt als
historische Quelle unverändert: Ihre Pi-Empfehlung, die ursprüngliche
Hue-v1-Annahme und die alte Priorisierung gelten hier **nicht** als aktuelle
Produktentscheidung. Die Bridge wurde in deren Nachtrag als v2 (BSB002)
korrigiert. Versionsangaben und Quellen dort können veraltet sein.

**Kennzeichnung:**

- **M**: verbindliches Ziel der jeweils angegebenen Phase.
- **S**: soll in dieser Phase umgesetzt werden, sofern machbar; Abweichung
  sichtbar dokumentieren.
- **K**: optionale spätere Erweiterung, nicht ungefragt in den MVP aufnehmen.
- **Prüfen**: technische, rechtliche oder gerätespezifische Machbarkeit ist
  offen. Ein Rechercheergebnis ist kein Hardwaretest.

Die Phasen definieren die Reihenfolge; eine M-Anforderung einer späteren Phase
gehört **nicht** automatisch zum ersten lauffähigen Produkt. Konkrete
Voreinstellungen unten sind Umsetzungsvorschläge und dürfen bei nachgewiesenen
technischen Problemen mit Begründung angepasst werden. Entscheidungen in § 19
sind nicht stillschweigend als vom Nutzer bestätigt auszugeben.

## 2. Ziele und Grenzen

### 2.1 Ziele

- **G1:** Arbeitszeit lokal und nachvollziehbar nach Tätigkeiten und Projekten
  erfassen, manuell und über einen unterstützten BLE-Würfel.
- **G2:** Erfassung im Arbeitsalltag auch bei ausgeschaltetem Display
  ermöglichen, soweit Android und das Gerät es zulassen; Unterbrechungen
  erkennen und ehrlich behandeln, nicht lückenlose Erfassung versprechen.
- **G3:** Lokale Musik und Webradio über das Android-Gerät und geeignete
  Audioausgänge bedienen; später Cast und eine **zulässige** Lösung für
  YouTube Music untersuchen.
- **G4:** Pro Würfelseite verständlich und sicher eine Tätigkeit oder Aktion
  konfigurieren; Reaktionen auf falsche oder unsichere BLE-Daten vermeiden.
- **G5:** Verständliche deutsche Oberfläche, Fehler, Diagnosen, Export und
  Wiederherstellung; kein Konto und kein Server für Kernfunktionen.
- **G6:** Später lokale Hue- und andere Smart-Home-Aktionen ergänzen, ohne die
  Zeiterfassung von Netzwerk oder Raspberry Pi abhängig zu machen.

### 2.2 Nicht-Ziele

- Keine Kopplung an OctaPiHub und keine Steuerung des Raspberry Pi als
  Voraussetzung. Ein Austauschformat oder eine Anbindung kann separat
  beschlossen werden, gehört aber nicht zu diesem Auftrag.
- Kein Cloud-Backend, kein verpflichtendes Konto, keine Telemetrie und kein
  Versand von Zeitdaten ohne ausdrückliche Nutzerentscheidung.
- Keine heimliche Überwachung, Standort- oder Anwesenheitskontrolle.
- Keine Zusage, Android-Hintergrundrestriktionen oder einen expliziten
  Nutzerstopp zu umgehen; keine garantierte 24/7-Verfügbarkeit.
- Kein Nachbau fremder Apps und keine Umgehung technischer Schutzmaßnahmen,
  Zugriffsbeschränkungen, Werbung oder Anbieterbedingungen.
- Keine direkte Matter-Controller-, Sense-HAT- oder Raspberry-Pi-Funktion im MVP.

## 3. Einsatzumgebung und Randbedingungen

| ID | Randbedingung / Abnahme |
|---|---|
| RB-01 | Kotlin und Jetpack Compose; Coroutines/Flow für asynchrone Arbeit. |
| RB-02 | Mindestversion Android 10/API 29, sofern spätere Abhängigkeiten dies erlauben; Galaxy S9 mit Android 10 ist ein **Testgerät**, kein bereits validiertes Ziel. |
| RB-03 | Das vorhandene Grundgerüst verwendet compile/target SDK 35, JDK 17, AGP 8.7.3 und Gradle 8.9. Diese Kombination ist noch nicht gebaut. Vor Veröffentlichung aktuelle API-, Studio-, Plugin- und Store-Anforderungen prüfen; Updates getrennt testen. |
| RB-04 | Entwicklung unter Windows mit Android Studio, Android SDK und echtem Android-Gerät; BLE nicht allein im Emulator abnehmen. |
| RB-05 | Keine Onlineverbindung für manuelle Zeiterfassung und lokale Datenhaltung erforderlich. Netzwerk wird nur für tatsächlich gewählte Onlinefunktionen benötigt. |
| RB-06 | BLE-Verbindungen können konkurrieren; ob ein bestimmter Würfel gleichzeitig mehrere Clients unterstützt, ist **nicht belegt**. Keine Exklusivität als Hardwarefakt behaupten. |
| RB-07 | Dauerbetrieb auf altem S9 ist wegen fehlender Sicherheitsupdates und möglicherweise gealtertem Akku risikobehaftet. Kein unbeaufsichtigter Dauerbetrieb mit beschädigtem oder aufgeblähtem Akku; für längeren Betrieb ein geeignetes, gepflegtes Gerät bevorzugen. |
| RB-08 | Bestehende Projekte und deren Daten nicht verändern. Eigener Projektordner und eigenes Git-Repository; nicht ohne ausdrückliche Freigabe pushen. Lizenzfragen vor Veröffentlichung oder Codeübernahme klären. |
| RB-09 | Nutzertexte Deutsch; Code und technische Bezeichner vorzugsweise Englisch. Keine Zugangsdaten, personenbezogenen Arbeitszeitdaten oder kompletten Geräteadressen in Repository oder Diagnoseprotokollen. |

### 3.1 Einordnung der Forschung

Ein einzelner Windows-Test in OctaLedger beobachtete Orientierungswerte und
`0` sowie die ungeklärten Zwischenwerte `0x09`, `0x0B`, `0x0D`. Ob `0` dabei
tatsächlich die Halterung bedeutete, war nicht ausdrücklich bestätigt. `10`
stammt aus einer Community-Referenz und wurde dort nicht beobachtet. Weder
Android-Kompatibilität noch alle Würfelgenerationen sind damit bewiesen.

## 4. Architektur und technische Leitplanken

### 4.1 Schichten

```text
Compose-Oberfläche / Benachrichtigungen
              ↓
Anwendungsfälle: Zeiterfassung · Würfel · Aktionen · Musik · Einstellungen
              ↓
Domäne: Zeitintervalle · Zustände · Orientierung · Regeln
              ↑
Ports: Uhr · BLE · Daten · Audio · Netzwerk · sichere Schlüssel
              ↑
Android-Adapter: Bluetooth GATT · Room/DataStore · Media3 · HTTP · Keystore
```

- **AR-01 M:** Domänenregeln ohne Android-UI und ohne echte Hardware testbar
  halten. Schnittstellen an echten Grenzen verwenden, keine umfangreiche
  Plugin-Infrastruktur vor dem ersten Bedarf aufbauen.
- **AR-02 M:** Ein zentraler Erfassungsdienst besitzt den BLE-Lebenszyklus;
  die UI beobachtet Zustand und sendet Befehle, verbindet nicht parallel.
- **AR-03 M:** Ein gemeinsamer Zeiterfassungs-Anwendungsfall serialisiert
  manuelle und Würfelbefehle; Datenbanktransaktionen bewahren Invarianten.
- **AR-04 M:** Zeit, BLE und spätere Netzwerk-/Audioadapter durch Fakes
  ersetzbar; Einheiten-, Integrationstests und Hardwareprüfung unterscheiden.
- **AR-05 S:** Room für strukturierte, versionierte Daten; DataStore für
  einfache Einstellungen. Konkrete Bibliotheksversionen bei Umsetzung anhand
  der Mindestversion und Kompatibilität prüfen.
- **AR-06 M:** Lokale Uhr/Zeitzone und monotone Zeit hinter einer prüfbaren
  Uhr-Abstraktion kapseln; UI zeigt keine vertraulichen internen Ausnahmen.
- **AR-07 M:** Jede neue Funktion hat klare Fehlerpfade, Tests und Dokumentation;
  keine stillen Fallbacks oder erfolgreich aussehenden Fehlzustände.

### 4.2 Konzeptionelle Daten

| Objekt | Mindestinhalt / Regel |
|---|---|
| Würfel | stabile interne ID, frei wählbarer Name, zum Wiederverbinden benötigte Gerätekennung, letzter bekannter Status; keine Kennung als Zugangskontrolle ansehen |
| Belegung | Würfel-ID, Seite 1–8 bzw. separat neutral, Tätigkeit/Aktion, Name/Farbe optional, validierte Parameter |
| Tätigkeit/Projekt | stabile ID, Name, optional Farbe, Archivstatus; Archivieren zerstört keine Historie |
| Zeiteintrag | ID, Tätigkeit, optional Projekt, Start/Ende als UTC-Instant, Quelle, Status und Änderungsinformationen |
| Unsicherer Zeitraum | Grenzen und Ursache der Unterbrechung, expliziter Bearbeitungsstatus; keine erfundene Tätigkeit |
| Änderungsjournal | Zeitpunkt, Art, Vorher/Nachher und bei manueller Korrektur Begründung; keine Geheimnisse |
| Musikliste | Name, Quellenart, freigegebene URIs/URLs, Reihenfolge und Wiederholung; ein nicht mehr zugänglicher Eintrag bleibt als Fehler erkennbar |

Das konkrete Schema ist in jeder Implementierungsphase zu versionieren und
durch Migrationstests abzusichern. Personenbezogene Daten sind sparsam zu
speichern und auch bei Export, Logs und Tests zu schützen.

## 5. Android-Lebenszyklus, Berechtigungen und Hintergrund

| ID | Prio | Anforderung und Abnahme |
|---|---|---|
| AN-01 | M | BLE-Suche und Verbindung erst nach verständlicher Erklärung und Nutzeraktion; nur tatsächlich benötigte Berechtigungen anfordern. Ablehnung, dauerhafte Ablehnung und Entzug führen zu sichtbarer Anleitung statt Absturz. |
| AN-02 | M | Für API 29–30 die gültigen Bluetooth-/Standortregeln prüfen und implementieren; Standortdienste für den jeweiligen Scanweg prüfen. Für Hintergrund-Scans unter Android 10/11 kann zusätzlich Hintergrundstandort nötig sein. Keine Standortberechtigung anfordern, wenn der gewählte erlaubte Weg sie nicht benötigt. |
| AN-03 | M | Ab API 31 die jeweils benötigten Laufzeitberechtigungen `BLUETOOTH_SCAN` und `BLUETOOTH_CONNECT` sowie passende Legacy-`maxSdkVersion` verwenden. `neverForLocation` nur setzen, wenn die Zusicherung stimmt; mögliche Filterung von BLE-Beacons beachten und am Würfel testen. |
| AN-04 | M | Lang laufende BLE-Verbindung als bewusst vom Nutzer gestarteter Foreground Service vom Typ `connectedDevice`, mit versionsgerechten Manifest- und Laufzeitvoraussetzungen; System-Notification zeigt Zustand und bietet sicheren Stopp. Kein stiller Dienststart im Hintergrund. |
| AN-05 | M | Android-12+-Startbeschränkungen und Android-14+-FGS-Typ-/Berechtigungsprüfung einhalten. Fehlgeschlagener Start wird im UI erklärt; keine generelle Hintergrundstart-Zusage. |
| AN-06 | M | Notification-Berechtigung ab Android 13 behandeln. Verweigern darf nicht als Erfolg ausgegeben werden; Verhalten der Systemanzeige und des Task-Managers geräteabhängig testen. Ein FGS benötigt seine Notification auch ohne erteilte Notification-Laufzeitberechtigung. |
| AN-07 | M | Vom Nutzer über App oder Android-Task-Manager explizit gestoppten Betrieb respektieren; keine heimliche Wiederaufnahme. Force-Stop, Neustart, Update und Prozessende als unterschiedliche Szenarien dokumentieren. |
| AN-08 | S | Companion-Device-Association/Presence als optionalen Wiederanlaufweg pro API-Level untersuchen. Nicht als garantiert zuverlässig behandeln: Filter und rotierende, nicht gebondete Adressen können Probleme verursachen. Keine unnötige Bluetooth-Systemkopplung erzwingen. |
| AN-09 | S | Einrichtungsseite erklärt Doze, Samsung-Schlaflisten und optional Batterieoptimierungs-Ausnahme; nur wenn fachlich nötig mit Einwilligung öffnen, keine automatische Umgehung. Anforderungen von Google Play bei Veröffentlichung gesondert prüfen. |
| AN-10 | M | Boot-Wiederaufnahme **nicht voraussetzen**: erst nach Nutzerentscheidung, API-/FGS-Prüfung und Hardwaretest implementieren. Scheitert ein erlaubter Start, beim nächsten App-Öffnen verständlich informieren. |
| AN-11 | S | Für zukünftige LAN-Integrationen API-/target-abhängige Rechte berücksichtigen: laut Android-Dokumentation erfordert Android 17/API 37 bei target 37 `ACCESS_LOCAL_NETWORK` zur direkten LAN-Nutzung. Bei target ≤ 36 aktuell kein entsprechender Laufzeitdialog; Regeln bei Upgrade erneut prüfen. |

**Abnahme:** Tests für API 29/30, 31/32, 33, 34+ und später API 37,
soweit physische Geräte oder geeignete Instrumentierung verfügbar sind.
Versionsbedingte Ausnahmen ausdrücklich protokollieren; ein Emulator ersetzt
keinen BLE-/Samsung-Dauertest.

## 6. Bluetooth-Würfel

### 6.1 Finden und verbinden

| ID | Prio | Anforderung / Abnahme |
|---|---|---|
| BL-01 | M | Nutzer startet und beendet einen zeitlich begrenzten BLE-Scan; Anzeige für Suche, Abbruch, keine Treffer, deaktiviertes Bluetooth und fehlende Rechte. Kein dauernder, unbegründeter Scan. |
| BL-02 | M | Treffer nach Möglichkeit mit Name und erkennbarer ID anzeigen; ein Name oder fehlender Service in der Werbung allein darf kein unterstütztes Gerät ausschließen. Definitive Eignung erst nach Service-Ermittlung feststellen. |
| BL-03 | M | Nutzer wählt und benennt einen Würfel. Anleitungen nennen ggf. Kopplungsmodus und Konflikte mit anderen Clients, ohne deren Ursache als sicher zu behaupten. |
| BL-04 | M | Unterstützten Orientierungsservice `c7e70010-c847-11e6-8175-8c89a55d403c` und Characteristic `c7e70012-c847-11e6-8175-8c89a55d403c` nach Verbindung prüfen; nicht kompatible Geräte mit nachvollziehbarer Meldung ablehnen. |
| BL-05 | M | Notification oder Indication anhand tatsächlicher Eigenschaften abonnieren. Android-seitige Registrierung **und** notwendige standardisierte CCCD-Descriptor-Schreiboperation sind zulässig; deren Erfolg abwarten. Keine unbekannten oder gerätespezifischen schreibenden Befehle und keine Firmware-Funktionen. |
| BL-06 | M | GATT-Operationen pro Verbindung serialisieren, Timeouts und Fehler behandeln, Ressourcen nach Verbindungsende schließen. Keine blockierende Arbeit im Callback oder UI-Thread. |
| BL-07 | M | Ein Würfel im ersten vertikalen Durchstich; zwei Würfel als Folgephase. Anzahl nur nach Tests erhöhen. Verbindungsaufbau koordinieren; tatsächliche Grenzen sind geräteabhängig. |
| BL-08 | M | Bei Verlust und Rückkehr wiederverbinden mit begrenztem exponentiellem Backoff, z. B. 1 bis 60 Sekunden plus Jitter, solange Betrieb gewünscht und rechtlich/systemseitig zulässig ist. Manueller Stopp beendet Wiederholungen. Status 133 ist generisch, keine erfundene Ursache. |
| BL-09 | M | Zustand sichtbar: getrennt, suchen, verbinden, Dienste prüfen, bereit, Wiederverbindung, Fehler. Keine Aktionen aus verspäteten Callbacks einer bereits geschlossenen Verbindung. |
| BL-10 | S | Batteriedienst `180f/2a19` nur lesen, falls tatsächlich vorhanden und lesbar; andernfalls „nicht verfügbar“, nie einen Wert erfinden. Abfrageintervall und Warnschwelle konfigurierbar. |
| BL-11 | S | Modell/Firmware nur bei verfügbaren standardisierten Read-Characteristics anzeigen. Tastenfunktion und weitere Merkmale erst nach expliziter Hardwareprüfung ergänzen. |

### 6.2 Orientierung und Regeln

| ID | Prio | Anforderung / Abnahme |
|---|---|---|
| OR-01 | M | Genau ein Byte `1`–`8` als technische Seiten interpretieren. Die Neutralwerte `0` und `10` zunächst als **Kandidaten** behandeln; Bedeutung auf dem eigenen Gerät prüfen und Abweichungen dokumentieren. |
| OR-02 | M | Andere Werte, fehlende oder mehrbyteige Daten erzeugen keine Seitenaktion. Diagnose mit Rohwert/Länge, Häufigkeitsbegrenzung und ohne persönliche Gerätekennung. Keine Zwischenlagen als gültige Seiten interpretieren. |
| OR-03 | M | Erste gültige Orientierung nach jedem Verbindungsaufbau ist Baseline und löst **keine** Aktion und keinen automatischen Zeitstart aus; Read und gleichartige erste Notification dürfen keine doppelte Aktion auslösen. |
| OR-04 | M | Entprellung: nur die letzte über eine einstellbare Zeit stabile Seite wirkt; Vorschlag 1000 ms, Testgrenzen einschließlich gleicher Seite, Neutral und schneller Wechsel. Monotone Zeit statt veränderlicher Wanduhr verwenden. |
| OR-05 | M | Nur Zustandswechsel auslösen; identische Wiederholungen dürfen keine doppelten Zeiteinträge oder Mehrfachaktionen erzeugen. Ungültige Werte verändern den letzten bestätigten Zustand nicht. |
| OR-06 | M | Neutralverhalten pro Würfel ausdrücklich einstellbar: ignorieren oder aktive Erfassung beenden; Standard **ignorieren**, bis Hardwareverhalten und gewünschte Semantik geklärt sind. Eine Bestätigung ist vor destruktiver Änderung erforderlich. |
| OR-07 | S | Geführte Kalibrierung zeigt technische Nummer und frei wählbaren Namen/Farbe. Kein Versprechen, technische Nummerierung sei ohne Test identisch mit Aufdruck. |

**BLE-Tests:** Decoder mit 0, 1, 8, 10, 9, 255, leer und Mehrbyte;
Baseline, Dubletten, Entprellungsgrenzen, Abbruch, Neuverbindung,
Rechteentzug, Konkurrenz und zwei simulierte Geräte. Zusätzlich die
Hardwarematrix in § 17 ausfüllen.

## 7. Zeiterfassung und Arbeitsalltag

### 7.1 Arbeitsfluss

| ID | Prio | Anforderung / Abnahme |
|---|---|---|
| ZE-01 | M | Tätigkeiten und optionale Projekte anlegen, bearbeiten und archivieren. Namen validieren; historisch referenzierte Einträge bleiben lesbar. |
| ZE-02 | M | Eine Tätigkeit manuell starten, wechseln und beenden; Status, Beginn und laufende Dauer auf Startseite und während aktivem Dienst in der Benachrichtigung anzeigen. Manuelle Bedienung funktioniert ohne Würfel. |
| ZE-03 | M | Eine bestätigte Würfelseite kann einer Tätigkeit/einem Projekt zugeordnet werden. Nach gültigem entprelltem Wechsel startet die konfigurierte Tätigkeit; eine nicht zugeordnete Seite löst keinen Zeitstart aus und wird sichtbar erklärt. |
| ZE-04 | M | **Höchstens eine aktive persönliche Zeiterfassung** appweit, auch bei mehreren Würfeln. Wechsel schließt und öffnet Einträge mit demselben Übergangszeitpunkt in einer Transaktion. Keine Überlappung durch parallele UI-/BLE-Befehle. |
| ZE-05 | M | Ein erneuter Start derselben Tätigkeit mit denselben Parametern ist idempotent; wiederholte BLE-Meldungen erzeugen weder Nullzeit-Einträge noch neue Sitzungen. |
| ZE-06 | M | Beim allerersten Verbinden oder Wiederverbinden startet Baseline keine Erfassung. Manuelle Starts sind davon unabhängig. |
| ZE-07 | M | Nutzer kann Erfassung auch ohne aktive BLE-Verbindung manuell stoppen und korrigieren; ein BLE-Ausfall darf den Zugriff auf bereits gespeicherte Daten nicht blockieren. |
| ZE-08 | S | Ein Tages-/Wochenüberblick zeigt laufende und abgeschlossene Tätigkeiten, Summen, Filter und sichtbar markierte Unsicherheiten. Pausen nicht als Arbeitssumme ausgeben. |
| ZE-09 | S | Zeitjournal mit Suche/Filter nach Zeitraum, Tätigkeit und Projekt; mehrere Geräte dürfen Zeiten nicht doppelt in einer persönlichen Gesamtsumme zählen. |
| ZE-10 | S | Manuellen Eintrag erstellen, Start/Ende/Tätigkeit korrigieren und Eintrag löschen: vor Übernahme Validierung, Vorschau, Bestätigung und nachvollziehbare Änderungsaufzeichnung mit Grund. Ungültige oder überlappende Intervalle ablehnen und erklären. |
| ZE-11 | M | Für alle Zeitstempel UTC-Instant speichern, mit Gerätezeitzone anzeigen; Berichte teilen Intervalle an lokalen Tagesgrenzen korrekt auf, einschließlich Sommerzeitwechsel. Zeitzonenwechsel ändern nicht nachträglich gespeicherte Instants. |
| ZE-12 | M | Dauer während derselben Boot-Sitzung mit monotoner Uhr messen; Änderung der Wanduhr erkennen. Nach Neustart oder widersprüchlichen Uhren keine monotone Dauer über Boot hinweg erfinden: Zeitraum als unsicher markieren und Nutzerentscheidung ermöglichen. |
| ZE-13 | M | Bei BLE-Unterbrechung keine Würfelbewegungen erfinden. Standardvorschlag: aktiven Würfeleintrag am letzten **verlässlichen Kontakt-/Prüfzeitpunkt** beenden bzw. als unsicher markieren; nachfolgende Lücke nicht automatisch als Arbeit zählen. Genaue Grenzsemantik vor Implementierung gemäß Q-01 bestätigen. |
| ZE-14 | M | Prozessende, unerwarteter Neustart und Zeitänderung führen nach Wiederöffnung zu einer sichtbaren Wiederherstellungs-/Prüfansicht. Nicht automatisch aus unbekanntem Zustand eine neue Tätigkeit starten. |
| ZE-15 | S | Nutzer kann unsicheren Zeitraum ausdrücklich zuweisen, begrenzen oder verwerfen; Ursprungsgrenzen und Korrektur bleiben nachvollziehbar. Kein automatisches nachträgliches Auffüllen. |
| ZE-16 | S | Manuelle Pause/Stopp und konfigurierbare Erinnerungen unterstützen den Alltag. Arbeitsrechtliche Berechnungen oder verbindliche Überstundenbewertung sind ohne gesonderte Anforderungen nicht Bestandteil. |

**Wichtige Präzisierung zu ZE-13:** Ein fehlendes BLE-Paket ist nicht bereits
ein Beweis für einen Verbindungsverlust. Ein belastbarer „letzter Kontakt“
setzt eine tatsächlich verfügbare, getestete Verbindungsmessung voraus.
Wird nur ein späterer Disconnect gemeldet, muss die unsichere Spanne
konservativ anhand verfügbarer Evidenz ausgewiesen werden. Ein Watchdog darf
einen ruhenden Würfel nicht allein wegen fehlender Seitenwechsel als defekt
einstufen.

### 7.2 Export, Sicherung und Wiederherstellung

| ID | Prio | Anforderung / Abnahme |
|---|---|---|
| EX-01 | M | Nutzer kann Zeiteinträge über den Android-Dateidialog als UTF-8-CSV exportieren; Spalten, Zeitzone, Zeitraum und unsichere Daten sind erklärt. Formelinjektion in für Tabellenprogramme geöffneten Textfeldern verhindern. |
| EX-02 | S | Versionierte JSON-Sicherung der Konfiguration und Zeitdaten ohne Geheimnisse erstellen. Auswahl und Umfang vor Export anzeigen; auch eine große Datenmenge darf die UI nicht blockieren. |
| EX-03 | S | Import vollständig validieren und Vorschau zeigen; vor Anwenden bestätigen und vorhandene Daten sichern. Alles atomar übernehmen oder nichts verändern; keine stillen Datenverluste oder doppelte aktiven Sitzungen. |
| EX-04 | M | Keine Android-Keystore-Schlüssel, Zugangstoken oder für Reconnect unnötigen Gerätekennungen in Exporte/Diagnosen. Export ist nicht automatisch verschlüsselt: Nutzer vor sensiblen Arbeitszeitdaten warnen. |
| EX-05 | M | Daten bleiben bei App-Update mit gleicher Signatur erhalten; Deinstallation kann App-Daten löschen. Android-Backup-Verhalten und unabhängige Nutzersicherung explizit dokumentieren. |

## 8. Musik und Alltag

### 8.1 Lokale Wiedergabe und Radio

| ID | Prio | Anforderung / Abnahme |
|---|---|---|
| MU-01 | M | Lokale Audiodateien über Android-Systemauswahl wählen; bevorzugt Storage Access Framework mit nur notwendiger Leseberechtigung und ggf. persistierbarem URI-Grant. Kein pauschaler Dateisystemzugriff. |
| MU-02 | M | Lokale Datei abspielen, pausieren, fortsetzen, stoppen, Titel vor/zurück und angemessene Lautstärke steuern. Fehlende/verschobene Datei oder entzogene URI-Berechtigung sichtbar melden; erneute Auswahl anbieten. |
| MU-03 | M | Musik läuft bei aktiver Wiedergabe im geeigneten Media3-`MediaSessionService` mit `mediaPlayback`-FGS-Typ und versionsgerechten Rechten/Notification. Kein unnötiger dauerhaft laufender Playback-Service bei nicht aktiver Wiedergabe. |
| MU-04 | M | Audiofokus, Unterbrechung durch Telefonie und Abziehen/Verlust eines Audioausgangs korrekt behandeln; keine überraschende laute Wiedergabe auf dem Geräte-Lautsprecher nach Trennung. Android-15+-Audiofokus-Voraussetzungen beachten. |
| MU-05 | S | Nutzer kann Playlist aus ausgewählten Dateien erstellen, Reihenfolge ändern, Zufall und Wiederholen aus/alle/einzelner Titel wählen. Dateiformate und nicht lesbare Titel ehrlich anzeigen. |
| MU-06 | S | Webradio als vom Nutzer eingegebene `https`-URL mit Validierung und Fehler-/Timeoutanzeige. `http` nur nach separater Sicherheitsentscheidung und expliziter, eng begrenzter Freigabe; keine globale Klartext-Ausnahme. |
| MU-07 | S | Eine Würfelseite kann eine explizit gewählte Musikaktion auslösen. Aktionen und Zeitbelegung pro Seite dürfen sich nicht still überschreiben; Kombination von Zeit und Musik erst nach eindeutiger UI-Festlegung. |
| MU-08 | M | Fehler der Musikkomponente dürfen die Zeiterfassung nicht stoppen. Verlust des Netzes betrifft keine lokale Erfassung. Keine automatischen Wiederholungen, die unerwartet Musik oder hohe Lautstärke starten. |
| MU-09 | S | Bluetooth-Lautsprecher sind ein Android-Audioausgang, kein eigener BLE-Würfel. Auswahl/Wechsel und Auswirkungen anderer Audio-Apps über Systemfunktionen testen. |

### 8.2 Google Cast / Nest

| ID | Prio | Anforderung / Abnahme |
|---|---|---|
| CA-01 | S | Cast erst nach lokaler Wiedergabe implementieren: unterstützte Geräte finden, gezielt auswählen, Zustand und Fehler anzeigen; Media3/Cast SDK und geeignete `MediaSession` verwenden. |
| CA-02 | S | URL muss vom Empfänger erreichbar und dessen Format unterstützt sein; Handy und Empfänger brauchen geeignetes Netz. Keine Zusage, dass Android-`content://`-URIs am Cast-Gerät direkt funktionieren. |
| CA-03 | S | Wenn lokale Dateien an Cast bereitgestellt werden, vorher begrenztes Sicherheitskonzept und Hardware-Spike: nur explizit ausgewählte Medien, kurzlebige schwer erratbare URLs, erlaubte Netzwerkbindung, saubere Freigabe/Beendigung, Range-/Formatverhalten und keine Verzeichnisfreigabe. Ohne sichere Lösung Funktion sichtbar nicht verfügbar lassen. |
| CA-04 | S | Übergang lokal ↔ Cast, Audiofokus, WLAN-Wechsel, Offline-Empfänger und laufende Medien prüfen; kein Stoppen fremder Sitzungen ohne Nutzeraktion. Gruppen nur falls ausdrücklich beauftragt. |

### 8.3 YouTube Music – Machbarkeitsprüfung, keine Zusage

**Nutzerwunsch:** YouTube Music ist die zunächst relevante Streamingquelle.
Es ist nicht belegt, dass eine öffentliche offizielle Schnittstelle alle
gewünschten YouTube-Music-Steuerungen für Drittanbieter-Apps bereitstellt.
Die YouTube Data API für Metadaten/Playlists ist **nicht** gleichbedeutend mit
einer Music-Playback-API. Auch Cast-Support eines Fremdanbieters bedeutet
nicht, dass OctaMobile dessen Wiedergabe übernehmen darf.

| ID | Prio | Anforderung / Abnahme |
|---|---|---|
| YM-01 | M | Vor Implementierung offiziellen, aktuellen Integrationsweg, API- und Nutzungsbedingungen, Konten-/Premiumvoraussetzungen und gewünschte Bedienung recherchieren; Ergebnis, Quellen, Gerätetest und Grenzen dokumentieren. |
| YM-02 | M | Eine fremde App nur über dokumentierte Android-/Anbietermechanismen und nach Nutzeraktion öffnen bzw. steuern, soweit tatsächlich erlaubt und verfügbar. Öffnen eines Links ist nicht mit voller Wiedergabesteuerung gleichzusetzen. |
| YM-03 | M | Keine inoffiziellen Extraktoren, Umgehung von DRM, Werbung oder Plattformbeschränkungen als stiller Ersatz. Keine fremden Zugangsdaten, Cookies oder Tokens abfragen. |
| YM-04 | M | Wenn gewünschte Steuerung nicht zulässig oder nicht möglich ist, klar als nicht verfügbar kennzeichnen; lokale Musik/Radio und Zeiterfassung bleiben nutzbar. Alternative nur nach Nutzerentscheidung. |
| YM-05 | S | Falls ein erlaubter Weg existiert: Play/Pause, nächster Titel, ausgewählte Playlist, Hintergrund und Wechsel zum Cast-Gerät auf echtem Gerät einzeln prüfen; nur nachgewiesene Funktionen anbieten. |

Spotify und andere Streaminganbieter sind nicht Teil des ersten Umfangs;
spätere Integration nur nach separater Entscheidung und Prüfung.

## 9. Spätere Aktionen und Smart Home

| ID | Prio | Anforderung / Abnahme |
|---|---|---|
| AC-01 | S | Einheitlicher Aktionsvertrag für explizit freigegebene lokale Musik- und spätere Netzwerkaktionen; Validierung und aussagekräftige Fehler unabhängig von der UI. |
| AC-02 | S | Pro bestätigtem Seitenwechsel höchstens einmal eine Aktion einreihen; Reihenfolge je Würfel erhalten, Ablaufzeit und Abbruch sichtbar. Aktionen erst nach Baseline auslösen. |
| AC-03 | M | Nicht-idempotente Aktionen wie „Umschalten“ bei unbekanntem Zustellungserfolg **nicht automatisch wiederholen**. Unterschied zwischen sicher nicht gesendet, bestätigt und unklarem Ausgang darstellen. |
| AC-04 | S | Spätere dauerhafte Outbox nur implementieren, wenn die jeweilige Aktion persistente Wiederholung benötigt; sensible Parameter schützen, Ablauf verhindern, Reihenfolge und Crash-Verhalten testen. Keine allgemeine Exactly-once-Garantie gegenüber fremden Diensten behaupten. |
| HU-01 | S | Später Hue Bridge v2/BSB002 lokal über CLIP v2 mit HTTPS: Bridge finden oder manuell eingeben, Kopplung durch Tastendruck erklären, Key sicher speichern, Räume/Szenen lesen und gezielt schalten. API-Verhalten und Limits gegen Gerät prüfen. |
| HU-02 | M | TLS-Zertifikat und Bridge-Identität prüfen; kein globaler Trust-all-Manager, kein deaktiviertes Hostname-Checking. Android-Systemvertrauen, Signify-CA und Namensprüfung sind zu untersuchen; TOFU nur mit ausdrücklicher Nutzerbestätigung und klarer Warnung nach Bedrohungsanalyse. Zertifikatswechsel sichtbar prüfen. |
| HU-03 | S | Raten begrenzen, Zeitüberschreitung und HTTP-429 behandeln; keine pauschalen, unbelegten Hue-Limits als Tatsachen festlegen. SSE nur bei tatsächlichem Bedarf. |
| SH-01 | K | Später Home Assistant, MQTT und Webhooks über klar definierte, einzeln freigegebene Adapter. Geräte, URLs, TLS und Credentials validieren; sichere Standardeinstellungen und explizite Zielauswahl. |
| SH-02 | K | Matter/Google Home APIs nur nach gesonderter Nutzerentscheidung und aktueller API-/Policy-/Kompatibilitätsprüfung. Keine direkte Matter-Steuerung aus bloßer Geräteanzeige ableiten. |
| SH-03 | K | Fernzugriff nur über eine bewusst gewählte, abgesicherte Lösung wie VPN oder offiziell unterstützte Remote-API; kein Router-Port automatisch öffnen. Keine Cloud-Abhängigkeit für lokale Kernfunktionen. |

## 10. Oberfläche und Bedienung

| ID | Prio | Anforderung / Abnahme |
|---|---|---|
| UI-01 | M | Startseite zeigt aktuelle Tätigkeit, Dauer, Würfel-/Dienststatus sowie manuelle Start-/Stopp-Möglichkeit. Keine simulierten Werte als echte Daten darstellen. |
| UI-02 | M | Einrichtung erklärt App-Zweck, lokale Daten, benötigte Rechte und Einschränkungen; manuelle Zeiterfassung bleibt ohne Bluetooth-Einrichtung nutzbar. |
| UI-03 | M | Würfelseiten: Suche, Verbindung, technische Seite, Zuordnung und Status klar darstellen; bestehende Zuordnung vor Überschreiben bestätigen. |
| UI-04 | S | Eigene Bereiche für Zeitjournal, Tätigkeiten/Projekte, Musik, Sicherung, Einstellungen und Hilfe; spätere Hue-/Smart-Home-Seiten nicht als funktionsfähig präsentieren. |
| UI-05 | M | Leere, wartende und Fehlerzustände nennen Ursache soweit bekannt und nächsten Schritt. Keine Stacktraces, Schlüssel oder vollständigen BLE-Adressen anzeigen. |
| UI-06 | S | System-Hell-/Dunkelmodus, Android-Schriftgrößen, Screenreader-Beschriftungen und ausreichende Kontraste unterstützen; essentielle Bedeutung nicht ausschließlich über Farben vermitteln. |
| UI-07 | M | Veränderliche Daten speichern/abbrechen klar unterscheidbar; keine versteckte Berechtigung, Verbindung oder Aktion durch bloßes Öffnen einer Seite. |
| UI-08 | S | Hilfe direkt bei komplexen Feldern und eine verständliche Fehlercode-Liste. Zugänglichkeit auf mindestens einem kleinen Display und mit vergrößerter Schrift prüfen. |

## 11. Sicherheit und Datenschutz

| ID | Prio | Anforderung / Abnahme |
|---|---|---|
| SI-01 | M | Daten lokal und app-privat speichern; keine Analyse-SDKs, fremden Dienste oder Internetberechtigung ohne Funktion und transparente Begründung. |
| SI-02 | M | Arbeitszeiten als sensible personenbezogene Daten behandeln. Kein personenbezogener Inhalt in Beispiel-Commits, Testfixtures, Absturzberichten oder automatischem Diagnoseexport. |
| SI-03 | M | Spätere Zugangsdaten verschlüsselt speichern; der Android Keystore schützt den kryptografischen Schlüssel, nicht beliebige Strings direkt. Schlüsselverlust und Migration explizit behandeln, niemals auf Klartext zurückfallen. |
| SI-04 | M | Keine Secrets in Quelltext, Build-Konfiguration, Backup, Logs oder Fehlermeldungen. `local.properties`, Signaturschlüssel und lokale Buildausgaben nicht versionieren. |
| SI-05 | M | Android-Backup zunächst deaktiviert wie im Grundgerüst; vor späterer Aktivierung Backup-Regeln für Daten und Schlüssel separat entwerfen und testen. |
| SI-06 | M | Berechtigungen minimal halten und widerrufbar behandeln; keine Standortaufzeichnung zur Zeiterfassung und keine Aufforderung zu Akku-Ausnahmen ohne erklärten Nutzen. |
| SI-07 | M | Netzwerkadapter: TLS prüfen, explizite Timeouts, keine unkontrollierten Weiterleitungen oder versehentliche Secret-Weitergabe. Lokale HTTP-Ausnahme nur nach bewusstem Sicherheitsentwurf. |
| SI-08 | M | Löschen/Zurücksetzen zeigt Umfang und verlangt Bestätigung; Sicherung anbieten. Keine andere App, externe Musikdatei oder System-Bluetooth-Kopplung ungefragt löschen. |
| SI-09 | S | Diagnosepaket nutzerinitiiert, Inhalt vorab erklären und auf Geheimnisse/Personendaten prüfen; keine automatische Übertragung. |

## 12. Fehlermodell, Stabilität und Leistung

- **FE-01 M:** Stabile Fehlercodes je Bereich, z. B. `OM-BLE-001`,
  `OM-TIME-001`, `OM-MUS-001`, mit deutscher Bedeutung und nächstem Schritt.
  Codes erst bei tatsächlicher Implementierung im Katalog registrieren.
- **FE-02 M:** Fehlergrenzen für BLE, Datenbank, Medien und Netzwerk getrennt;
  ein Fehler darf laufende Zeitdaten nicht stillschweigend verfälschen.
- **FE-03 M:** Logs sparsam, begrenzt und redigiert; keine Tokens, Titel mit
  persönlichen Daten, vollständigen Adressen oder unkontrollierten
  Fremd-Ausnahmetexte. Debug-Logging ausdrücklich aktivierbar.
- **FE-04 M:** Kein busy loop. Scans, Reconnects, Hintergrunddienste und Logs
  haben Grenzen; Hintergrundarbeiten enden bei Nutzerstopp.
- **FE-05 S:** Als **Messziele**, nicht Versprechen: bei stabiler
  BLE-Verbindung wird eine Seitenaktion nach Ablauf der eingestellten
  Entprellung im Regelfall innerhalb weiterer 1000 ms verarbeitet; UI-Bedienung
  blockiert nicht durch Netzwerk oder Dateizugriff. Gerät, Anzahl Messungen,
  P50/P95 und Ausreißer dokumentieren; Hardwarebedingungen nennen.
- **FE-06 S:** Dauer- und Batterieverbrauch auf dem konkreten Telefon messen;
  keine pauschale Akku-, Reichweiten- oder 24/7-Zusage.

## 13. Reihenfolge der Umsetzung

| Phase | Ergebnis und konkrete Austrittskriterien |
|---|---|
| **P0 Werkzeugkette** | Android Studio/JDK/SDK eingerichtet; vorhandenes Grundgerüst synchronisiert, `assembleDebug`, `lintDebug` und Unit-Tests erfolgreich; Debug-APK auf Testgerät gestartet. Der derzeitige Stand erfüllt dies **noch nicht**. |
| **P1 Zeitbasis** | Tätigkeiten/Projekte, manuelles Starten/Stoppen/Wechseln, persistente Einträge, Anzeige und UTC-/Uhr-Invarianten; Tests für Transaktionen und Fehler. Keine BLE-Abhängigkeit. |
| **P2 Würfel-Spike** | Expliziter Scan, Verbindung, Diensteigenschaften und Rohwerte auf **einem echten** Würfel beobachten; Rechte, Disconnect und CCCD dokumentieren. Spike darf noch keine echten Zeiteinträge erzeugen. |
| **P3 Würfel-Zeiterfassung** | Seitenzuordnung, Baseline, Entprellung, eine aktive Zeit, Wiederverbindung, sichtbare Lückenbehandlung und FGS; Fake- und Hardwaretests gemäß § 17. Q-01 vorher klären. |
| **P4 Journal und Sicherung** | Korrekturen, Unsicherheitsprüfung, Auswertung, CSV und validierte Sicherung/Wiederherstellung mit Datenschutz. |
| **P5 Musik lokal / Radio** | Auswahl lokaler Dateien, Media3, Audiofokus, Playlists/Radio, Medien-Notification und sichere Zuordnung von Aktionen. Funktioniert unabhängig von Hue. |
| **P6 YouTube-Music-Spike** | Offizielle Möglichkeiten, Bedingungen und realistische Tests nach § 8.3 dokumentiert; nur belegte, erlaubte Integration nach Nutzerfreigabe umsetzen. Kann parallel zu P5 recherchiert werden. |
| **P7 Cast** | Cast-Gerätewahl, geeignete Medien und Sicherheits-/Hardwareprüfung lokaler Medienbereitstellung. |
| **P8 Erweiterung** | Zweiter Würfel, bessere Diagnose, optional weitere Komfortfunktionen; tatsächliche Gerätegrenzen prüfen. |
| **P9 Hue** | Sichere lokale Kopplung, TLS-Identität, Szenen/Räume und Aktionen nach Gerätetest. |
| **P10 Smart Home** | Nur nach Nutzerentscheidung: weitere Adapter, Fernzugriff oder optionale Dienste. |

Phasen sind keine Termin- oder Aufwandszusagen. Ein Teil gilt erst als fertig,
wenn seine Tests und Dokumentation vorliegen und offene Hardwaregrenzen
ausgewiesen sind. Frühere Phasen dürfen nicht durch spätere blockiert werden.

## 14. Arbeitsanweisung für KI-Agenten

1. Dieses Dokument, den aktuellen Projektzustand, die relevante Recherche und
   vorhandene Tests lesen; Änderungen anderer nicht überschreiben.
2. Vor der ersten Implementierung P0 prüfen. Keine Aussagen „gebaut“ oder
   „funktioniert“, solange Build bzw. Gerätetest nicht tatsächlich ausgeführt
   wurden. Fehlende SDK-/Lizenzvoraussetzungen transparent melden.
3. Eine Phase bzw. einen kleinen zusammenhängenden Teil implementieren;
   bestehende Architektur und Werkzeuge bevorzugen, keine Platzhalter als
   fertige Funktion ausgeben und keine überflüssigen Abhängigkeiten hinzufügen.
4. Neue Versionen und Android-API-Verhalten anhand offizieller Dokumentation
   und konkreter Geräte-/target-SDK-Kombination prüfen. Die historische
   Recherche nicht ungeprüft als aktuelle Spezifikation behandeln.
5. Für jede Änderung passende Unit-/Integrationstests, Fehlerbehandlung und
   direkte Dokumentation ergänzen; Android Lint und betroffene Gradle-Tasks
   ausführen. Hardwaretests separat erfassen.
6. Keine echten Arbeitszeitdaten, Geräte-IDs oder Geheimnisse in Tests,
   Ausgaben, externe Dienste oder Git übernehmen. Bei unklarer Sicherheit
   stoppen und nachfragen.
7. Vollständig implementierte und verifizierte Funktionen einzeln mit
   ausführlicher Commit-Nachricht lokal committen; niemals ohne ausdrückliche
   Anweisung pushen. Ungeprüfte Änderungen nicht als fertig ausgeben.
8. Untenstehenden Fortschritt bei tatsächlichen Ergebnissen aktualisieren;
   Testergebnis, Datum, Grenzen und ggf. Commit angeben, nichts erfinden.
9. Bei offenen Produktfragen oder Dienstbedingungen in § 19 keine Zusagen
   erfinden. Für eine verbindliche Entscheidung den Nutzer fragen.

## 15. Qualitäts- und Build-Gates

Für jede relevante Phase, soweit Werkzeuge und Gerät vorhanden sind:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:testDebugUnitTest
```

Bei UI-/Android-Integrationsänderungen zusätzlich passende Instrumentation-
oder Geräte-Tests ausführen. Für einen Release-Build Signatur, Updates,
Abhängigkeiten, Lizenz und Sicherheitsprüfung separat nachweisen. Commands
und Versionen an tatsächliche Projektstruktur anpassen, nicht einen grünen
Build aus fehlenden Tests ableiten.

**Pflichtfälle der automatisierten Tests:**

- Zeitwechsel atomar, gleiche Tätigkeit idempotent, gleichzeitige Eingaben,
  Neustart und fehlerhafte Datenbanktransaktion.
- UTC-/lokale Tagesgrenzen, Sommerzeit vor/zurück, Zeitzonenwechsel,
  rückwärts/vorwärts veränderte Wanduhr und Neustart.
- BLE-Decoder, Baseline, Doppelnachricht, stabile/instabile Seiten, Neutral,
  fehlerhafte Daten, Timeout, Wiederverbindung und alter Callback.
- Rechte verweigert/entzogen, Bluetooth deaktiviert, FGS-Startfehler und
  ausdrücklicher Nutzerstopp.
- CSV-Formelinjektion, ungültiger Import, atomare Wiederherstellung,
  Migration, fehlende Musikdatei und entzogene URI-Freigabe.
- Keine doppelten unsicheren Netzwerkaktionen; keine Secrets in Exporten und
  Diagnoseausgaben, sobald entsprechende Funktionen existieren.

## 16. Messbare Abnahme des ersten Produkts

Der erste arbeitsfähige Kern umfasst **P0 bis P4**; P5–P10 sind getrennte
Erweiterungen. Er gilt nur dann als abgenommen, wenn:

1. Build, Lint und relevante Tests auf dokumentierter Toolchain bestehen;
2. ein Nutzer ohne Netzwerk eine Tätigkeit anlegen und manuell starten,
   wechseln, stoppen, nach App-Neustart ansehen und exportieren kann;
3. nach Erlaubnis ein echter Würfel gefunden und verbunden wird; die erste
   gültige Meldung keine Aktion auslöst und zugeordnete stabile Seiten eine
   Tätigkeit wechseln, ohne doppelte oder überlappende Einträge;
4. Verbindungsverlust und unerwartetes Prozessende keine erfundene Historie
   erzeugen; unsichere Abschnitte sichtbar korrigiert werden können;
5. bei gesperrtem Display ein vorher festgelegter Testzeitraum auf dem
   konkreten Gerät mit Ergebnisprotokoll abgeschlossen wird; Ausfälle und
   Betriebssystemgrenzen bleiben sichtbar;
6. Sicherung/Import gegen defekte Dateien und CSV gegen Formelinjektion
   geprüft sind; kein Zugangstoken/Secret im Export enthalten ist;
7. alle nicht getesteten Kombinationen und bekannten Grenzen dokumentiert sind.

Messdauer und Mindestziel für den Dauertest müssen vor der eigentlichen
Hardwareabnahme vom Nutzer bestätigt werden; für einen ersten Spike sind
1 Stunde und anschließend 24 Stunden sinnvolle **Testvorschläge**, keine
Garantie oder bereits erfülltes Ziel.

## 17. Hardware- und Kompatibilitätsmatrix

Für jeden Lauf Modell, Android-Version, target SDK, Akkuoptimierung,
App-/Build-Version, Würfelgeneration/Firmware soweit bekannt, Datum, Setup,
erwartetes/erhaltenes Ergebnis und Logs ohne Geheimnisse notieren.

| Szenario | Sollprüfung | Stand |
|---|---|---|
| S9 / Android 10 | Scan, Standortdienste/Rechte, Verbindung, Notifications, Hintergrund | offen |
| Neueres Android-Gerät | Nearby-Devices-Rechte, FGS, Notification, Sperrbildschirm | offen |
| Würfel 1, Seiten 1–8 | technische Nummern, stabile Wechsel, Zwischenlagen, Baseline | offen |
| Neutral/Halterung | `0`/`10` gegen tatsächliche physische Lage vergleichen | offen |
| Funk aus/an, Reichweite, Würfel aus/an | Verlust, Lücke, Wiederverbindung, keine Doppelaktion | offen |
| App geschlossen, Prozess beendet, Nutzerstopp, Telefon-Neustart | Unterschiede und erlaubte Wiederaufnahme dokumentieren | offen |
| Zwei Würfel/andere App | Parallelität und Konkurrenz empirisch prüfen | offen |
| Akku/Display aus | 1 h und später vereinbarter Dauertest, Temperatur/Batterieverbrauch | offen |
| Musik / Bluetooth-Ausgang | Audiofokus, Anruf, Trennung, Hintergrund und Lautstärke | offen |
| Cast / Nest | Gerät finden, verfügbare Medien, Wechsel, Netzverlust | offen |
| YouTube Music | nur dokumentierter/erlaubter Integrationsweg und dessen tatsächliche Funktionen | offen |
| Hue v2 | Identität/Zertifikat, Kopplung, Szenen und Fehlerverhalten | offen |

Ein Fake-Test, ein Erfolg auf Windows oder ein einmaliger Test an einem Gerät
belegt keine allgemeine Android-, Firmware- oder Dauerlauf-Kompatibilität.

## 18. Dokumentation und aktueller Fortschritt

- [README](README.md): Einrichtung und ehrlicher Projektstatus.
- [Historische Recherche](RECHERCHE_CubeHub-Android-App.md): vollständige
  unveränderte Ausgangsrecherche einschließlich Quellen und Nachtrag.
- Dieses Pflichtenheft: Zielzustand, Phasen, Abnahme und offene Entscheidungen.
- Bei Umsetzung ergänzen: Benutzerhandbuch, Datenschutz-/Sicherheitskonzept,
  Architektur, Fehlerkatalog, Migrations- und Hardwaretestprotokoll. Nur
  Dokumente anlegen, sobald ihr Inhalt tatsächlich erarbeitet wird.

| Datum | Ergebnis | Prüfung / Einschränkung |
|---|---|---|
| 29.11.2026 | Android-Grundgerüst und lokales Git-Repository angelegt. | Buildversuch scheiterte: Java/JDK nicht gefunden; Android SDK ebenfalls nicht gefunden. Kein Gerätetest. |
| 29.11.2026 | Pflichtenheft erstellt und ursprüngliche Android-Recherche vollständig kopiert. | Recherchequellen ausgewertet; keine neuen Hardware- oder App-Tests. |
| 29.11.2026 | Erste P1-Implementierung für manuelle Zeiterfassung angefangen. | Tätigkeiten/Projekte, SQLite-Persistenz, atomare Wechsel/Stops, Compose-Oberfläche und Domain-Tests ergänzt. Noch nicht gebaut oder auf einem Gerät ausgeführt; JDK 17/Android SDK fehlen. |
| 29.11.2026 21:55 CET | P1-Fehler- und Änderungshärtung angefangen. | Stabile Fehlercodes, Recovery-Anzeige, manuelle Einträge, Überlappungs-/Eingabevalidierung, Archivierung und Änderungsjournal ergänzt. Neue Dokumente für KI-Agenten, Nutzer, Architektur, Fehler und GitHub-Vorbereitung angelegt. Kein Commit und kein Build/Test; JDK 17/Android SDK fehlen. |
| 29.11.2026 22:03 CET | Android-Projektbasis für P1 ergänzt. | Material-3-/Dark-/Dynamic-Theme, deutsche Ressourcen, App-Symbol, Manifest- und Backup-Regeln sowie Archivierungsaktionen ergänzt. P1 fordert weiterhin keine Laufzeitberechtigungen an. Kein Build oder Gerätetest. |
| 29.11.2026 22:10 CET | Android-CSV-Export begonnen. | Storage Access Framework, UTF-8/BOM-Ausgabe, Nutzerwarnung und sichtbare Exportfehler ergänzt. Kein Build, kein Unit-Testlauf oder Gerätetest. |
| 30.11.2026 07:42 CET | P1-Datenbankinvarianten nachträglich gehärtet. | Neuer eindeutiger Index und Migration 1→2, transaktionale Behandlung von Start/Stopp, gezielte Tests ergänzt; Index und Rollback isoliert mit SQLite geprüft. Android-Build und Tests weiterhin ausstehend; reale Daten noch nicht verwenden. |
| 30.11.2026 07:49 CET (`7d64753`) | Überlappungen und Archivierung transaktional gehärtet. | Testquellen ergänzt; Android-Ausführung ausstehend. |
| 30.11.2026 07:52 CET (`9d9194e`) | Uhrvertrauen und Wiederherstellung konservativer behandelt. | Testquellen ergänzt; Android-Ausführung ausstehend. |
| 30.11.2026 07:56 CET (`bd830d1`) | CSV-Snapshot, archivierte Namen und Dateischreiben gehärtet. | SQL isoliert mit Node/SQLite geprüft; Android-Export und Tests ausstehend. |
| 30.11.2026 09:13 CET (`a44f761`) | Manuelle Erstellung protokolliert und Store-Validierung verstärkt. | CREATE mit Begründung transaktional; Korrektur und Nachtrag prüfen Referenzen und Intervalle. Testquellen ungestartet; vollständiges Vorher-/Nachher-Journal und Oberfläche fehlen. |
| 30.11.2026 09:15 CET (`f0324aa`) | ViewModel-Aktionen und UI-Lesestand gehärtet. | Serialisierte Operationen, gemeinsamer Datenbank-Snapshot und Erhalt von Meldungen; Coroutine-Testquellen ergänzt, nicht ausgeführt. |
| 30.11.2026 09:27 CET (`539127b`) | Journal-Snapshots und Datenbankmigration 1/2→3 ergänzt. | Neue manuelle Änderungen mit Vorher-/Nachher-Daten; ältere Vermerke nicht nachträglich erfunden. Schema-/Rollback-Prüfung isoliert mit Node/SQLite; Kotlin/Android-Tests und Journal-Oberfläche ausstehend. |
| 30.11.2026 09:29 CET (`29b7e36`) | Seitenweiser Journalzugriff ergänzt. | Cursor nach Journal-ID berücksichtigt auch gelöschte Einträge. Seitenabfragen isoliert mit Node/SQLite geprüft; Android-Tests und Oberfläche ausstehend. |
| 30.11.2026 09:36 CET (`5bf44b9`) | Startoberfläche und Projektwahl überarbeitet. | Durchgehend scrollbares Layout, semantische Beschriftungen und stabile Auswahl nach Projekt-ID; feste Primärkontraste rechnerisch geprüft. Compose-Testquellen vorhanden, Android-Build und visuelle Prüfung ausstehend. |
| 30.11.2026 10:18:37 CET (`4a1566e`) | Lokale Darstellungseinstellung vorbereitet. | System/Hell/Dunkel mit DataStore und GUI, sichtbaren Lese-/Schreibfehlern sowie Testquellen. Die neue Abhängigkeit, Tests und Android-Ausführung sind mangels Java/SDK ungeprüft. |
| 30.11.2026 12:07 CET (HEAD bei Einrichtung: `6de1398`) | GitHub-Remote lokal eingerichtet. | `origin` zeigt auf das vom Nutzer angegebene Repository; lesender Zugriff erfolgreich, keine Referenzen gefunden. Kein Push, Schreibzugriff ungeprüft. |
| 30.11.2026 12:09 CET (`d3e6d6b`) | Erster GitHub-Push überprüft. | GitHub-`master` und der damalige lokale `master` zeigen auf denselben Commit; `origin/master` ist als Upstream eingerichtet. Spätere lokale Commits benötigen einen erneuten Push durch den Nutzer. |

Der eigene Hash eines Dokumentationscommits kann nicht Bestandteil dieses
Commits sein; er wird im nächsten Statusupdate nachgetragen oder ist mit
`git log` anhand von Zeit und Commit-Nachricht nachvollziehbar.

## 19. Offene Entscheidungen vor betroffenen Phasen

| ID | Frage und Auswirkung | Benötigt vor |
|---|---|---|
| Q-01 | Bei BLE-Verlust: Soll eine würfelgestartete Tätigkeit sofort enden oder bis zu welchem belegbaren Zeitpunkt als sicher gelten? Wie soll eine unsichere Lücke vorgeschlagen werden? Manuelle Erfassung ist davon getrennt. | P3 |
| Q-02 | Soll Neutral/Halterung Erfassung beenden oder nichts tun? Vorschlag bis zur Entscheidung: ignorieren. | P3 |
| Q-03 | Soll eine Seite neben einer Tätigkeit zusätzlich Musik steuern oder nur genau eine Art Belegung haben? Welche Konflikt-/Reihenfolgeregel gilt? | P5 |
| Q-04 | Welche YouTube-Music-Aktionen genau sind wichtig: App öffnen, Playlist starten, Play/Pause, Titelwechsel oder Cast? Was ist nach offizieller Prüfung technisch und rechtlich möglich? | P6 |
| Q-05 | Welche genauen Telefonmodelle, Android-Versionen und Würfelgenerationen dienen der Abnahme? | P0/P2 |
| Q-06 | Wie lange soll die verbindliche Dauerlaufabnahme dauern und was ist die tolerierbare Fehlerrate? | P3-Abnahme |
| Q-07 | Sind mehrere Würfel gleichzeitig und ein Wechsel zwischen persönlicher und gerätebezogener Zeit nötig? Bis zur Entscheidung nur eine persönliche aktive Erfassung. | P8 |
| Q-08 | Welche Sicherungs-/Wiederherstellungs- und Aufbewahrungsregeln sind für Arbeitszeitdaten gewünscht? | P4 |
| Q-09 | Sideloading allein oder spätere Veröffentlichung? Application-ID, eigene Signatur, Lizenz, Marken und Play-Richtlinien sind vorher zu klären. | Release |
| Q-10 | Welche Hue-/Smart-Home-Aktionen und welche Fernzugriffswege werden später wirklich benötigt? | P9/P10 |
| Q-11 | Darf der Dienst nach erlaubtem System-Neustart automatisch wieder beginnen, oder nur nach sichtbarer Bestätigung? Ein expliziter Nutzerstopp bleibt in jedem Fall maßgeblich. | vor Boot-Funktion |

## 20. Quellen und Verifizierung

Die vollständige ältere Quellenliste bleibt in der kopierten Recherche
erhalten. Ergänzende/relevant überprüfte Quellen, Abruf 29.11.2026:

1. [Android: Bluetooth-Berechtigungen](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions) – API-Unterschiede, Standort und `neverForLocation`.
2. [Android: BLE im Hintergrund](https://developer.android.com/develop/connectivity/bluetooth/ble/background) – Prozesslebensdauer, Companion-Grenzen, Foreground Service.
3. [Android: Änderungen an Foreground Services](https://developer.android.com/develop/background-work/services/fgs/changes) und [Startbeschränkungen](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start).
4. [Android: vom Nutzer gestoppte Apps](https://developer.android.com/develop/background-work/services/fgs/handle-user-stopping) – Task-Manager-Verhalten ab Android 13.
5. [Android: Zugriff auf lokale Netze](https://developer.android.com/privacy-and-security/local-network-permission) – target/API-37-Regeln; bei Implementierung erneut prüfen.
6. [Android: Storage Access Framework](https://developer.android.com/training/data-storage/shared/documents-files) – URI-Freigaben und ihre Grenzen.
7. [Android: Keystore](https://developer.android.com/privacy-and-security/keystore) – Schutz kryptografischer Schlüssel.
8. [Android: Audiofokus](https://developer.android.com/media/optimize/audio-focus), [Media3-Wiedergabe](https://developer.android.com/media/implement/playback-app) und [CastPlayer](https://developer.android.com/media/media3/cast/create-castplayer).
9. [Philips Hue: Einstieg](https://developers.meethue.com/develop/get-started-2/) – HTTPS und REST; aktuelle CLIP-v2-/Zertifikatsdetails zusätzlich am Gerät prüfen.
10. [YouTube API Services Terms](https://developers.google.com/youtube/terms/api-services-terms-of-service) und [YouTube Data API: PlaylistItems](https://developers.google.com/youtube/data/reference/rest/v3/playlistItems) – keine Aussage, dass YouTube-Music-Playback steuerbar ist.
11. [Android Studio: Releases](https://developer.android.com/studio/releases/) und [AGP 8.7: Kompatibilität](https://developer.android.com/build/releases/agp-8-7-0-release-notes) – Toolchain vor P0 erneut prüfen.

**Offen und ausdrücklich nicht verifiziert:** Würfelverhalten auf Android,
Samsung-Hintergrundzuverlässigkeit, Hue-Zertifikatsvertrauen und Szenen-API am
konkreten Gerät, Cast mit lokalen Dateien, YouTube-Music-Integration sowie
S9-Kompatibilität künftiger Bibliotheksversionen.
