# ⚠️ EIGENES, ANDERES PROJEKT – „CubeHub Mobile“ (Arbeitstitel, Android-Variante), NICHT Teil von OctaLedger

> **Dieses Dokument gehört NICHT zum Repository OctaLedger.**
> Es beschreibt ein **separates, künftiges Projekt**: eine **Android-App** (z. B. auf einem alten Samsung Galaxy S9 oder einem neueren Gerät), die
> Timeular-/ZEI-Würfel per Bluetooth LE liest und damit Licht (Philips Hue), Musik (Google Nest/Cast, lokal, Streaming) und ggf. Smart-Home-Dienste steuert.
> Es **kann teilweise von OctaLedger abgeleitet werden** (Konzepte, Protokollwissen, Zustandslogik), ist aber eine eigene Software mit eigenem Repository,
> eigener Technik (Kotlin/Android statt Python/Windows) und eigener Lizenzfrage.
>
> * **Schwesterdokument:** `..\_EIGENES-PROJEKT_CubeHub-Raspberry-Pi_NICHT-COMMITTEN\RECHERCHE_CubeHub-Raspberry-Pi.md` (Raspberry-Pi-Variante, inkl. Nachtrag 1).
>   Dieses Dokument **vergleicht** beide Wege; Begriffe (Würfel A/B, Seiten 1–8, Neutral, Hue v1/v2, Cast, MQTT) sind dort erklärt.
> * Speicherort: bewusst **ausserhalb** des Git-Repos `OctaLedger` (`...\GitHub\Timeular\_EIGENES-PROJEKT_CubeHub-Android-App_NICHT-COMMITTEN\`).
>   Der Ordner `Timeular` ist selbst kein Git-Repository. **Nie in OctaLedger kopieren, committen oder pushen.**
> * **Nachtrag 1 (2026-11-23, ganz am Ende, §16–§19):** Hue Bridge ist eine **v2 (BSB002, Firmware 6.5.1978688000)**, nicht v1 → Aussagen zu „Hue v1/Klartext-HTTP“ in §0, §5.1, §7, §9, §11, §13 sind **überholt**.
>   Ausserdem **Kotlin vs. Java (Empfehlung: Kotlin)**, **Entwicklungsumgebung und Deployment aufs Gerät**; die Python-Optionen (§6.2) entfallen, die App ist Kotlin/Java.
> * Stand: 2026-11-23. Reine Recherche/Beratung – **es wurde kein Code geschrieben oder geändert.**
> * Ehrlichkeitshinweis: Quellen sind Websuche (Android-Doku, Blogs, Foren, GitHub). **Nichts wurde an deinem Telefon oder deinen Würfeln getestet.**
>   Vertrauenslabels: **[belegt]** (offizielle Doku/Primärquelle), **[Community]** (Forum/Blog, Einzelbericht), **[Annahme]** (eigene Schlussfolgerung/Vorwissen, vor Nutzung prüfen).

---

## 0. Kurzfassung

**Ist es möglich? Ja.** Eine Android-App kann Würfel per BLE lesen, Hue schalten und Musik auf Nest/Cast steuern. Alle nötigen Bausteine sind offiziell dokumentiert
(BLE-API, Foreground Services, Cast-SDK/Media3, Companion-Device-API) [belegt].

**Ist es die *optimale* Lösung für dein Ziel „kleine Smart-Home- und Musikstation, die immer läuft“? Eher nein – ausser in einem Szenario.**

| Szenario | Beste Lösung | Warum |
|---|---|---|
| **A. Würfel bleiben **daheim**, System soll 24/7 zuverlässig laufen, PC darf aus** | **Raspberry Pi 3** (Schwesterdokument) | Android beendet/drosselt Hintergrunddienste (Doze, Samsung-„Sleeping apps“), ein altes S9 hat keine Sicherheitsupdates mehr und einen 7-jährigen Akku im Dauerbetrieb am Netz. Der Pi hat diese Probleme nicht. |
| **B. Würfel **reisen mit dir** (Handy + Würfel unterwegs)** | **Android-App** (neueres Gerät) | Dein Smartphone ist ohnehin dabei: BLE-Reichweite zum Würfel, Mobilfunk, Display, Lautsprecher. Ein Pi daheim wäre ausser BLE-Reichweite. |
| **C. Komfort/Einrichtung/Anzeige (Zuordnung Seite→Aktion, Status, Pairing)** | **Android-App als Fernbedienung/Konfigurator** für den Pi | Ein Telefon-UI ist angenehmer als ein Terminal. |
| **D. Schnell ausprobieren (Prototyp an einem Abend)** | Android-Prototyp **oder** Pi-Spike | Beides geht; Android braucht Android-Studio-Know-how. |

**Empfehlung (kurz):**
1. **Hauptsystem daheim = Raspberry Pi 3** (wie im Schwesterdokument).
2. **Android optional als Ergänzung**, nicht als Ersatz: (a) **Konfigurations-/Fernbedienungs-App** für den Pi (REST/MQTT), und/oder (b) **mobiler Hub** für unterwegs
   (App liest die Würfel direkt, steuert Hue/Cast per Tailscale/Cloud).
3. **Ein Galaxy S9 ist als Dauer-Hub nicht empfehlenswert** (siehe §2): Android 10 ist Endstand, Sicherheitsupdates endeten 2022, Akku alt, Samsung-Energiesparen aggressiv.
   Für Experimente/Prototyp aber brauchbar. Wenn Android, dann **ein neueres, noch gepflegtes Gerät mit Ladebegrenzung**.
4. **No-Code-Apps (Tasker/MacroDroid/Automate) taugen für die Würfel nicht** (§6.3).
5. **Der Python-Code aus OctaLedger lässt sich nicht einfach „mitnehmen“**: Bleak läuft auf Android nur über Kivy/python-for-android (teilgetestet) oder Chaquopy/BeeWare
   (Python ≥ 3.13, Toga-GUI nötig) (§6.2). Sauberer ist eine **native Kotlin-App** mit **portierten Konzepten** (Zustandsautomat, Entprellung, Protokoll).

---

## 1. Fragestellung und die entscheidende Vorfrage

Der ursprüngliche Anlass: „Wenn mein PC aus/abwesend ist, sind die Würfel unbrauchbar.“ Daraus folgen **zwei verschiedene Ziele**, die unterschiedliche Technik verlangen:

* **Ziel 1 – „Immer verfügbar daheim“:** Würfel stehen im Haus; ein Gerät, das **dauerhaft läuft**, liest sie und steuert Hue/Musik. → Dauerbetrieb, Netzteil, keine Bedienung nötig.
* **Ziel 2 – „Überall bedienbar“:** Würfel sind **bei dir**; das Gerät in deiner Tasche liest sie und steuert **Geräte zuhause aus der Ferne** (oder Geräte am jeweiligen Ort). → Mobilfunk, Fernzugriff, Akku.

Ein Pi daheim erfüllt Ziel 1. Eine Android-App erfüllt **beide** (Ziel 1 nur, wenn das Telefon fest daheim bleibt). Ein Telefon **kann nicht gleichzeitig** daheim bleiben **und** mit dir reisen –
und BLE reicht nur ca. 10 m [Annahme/Allgemeinwissen]. **Bitte Frage Q1 (§13) klären** – sie entscheidet die Architektur.

---

## 2. Das Samsung Galaxy S9 und „ein neueres Gerät“

### 2.1 Fakten zum S9
* **Letztes Android: Android 10** (One UI 2.5, Ende 2020) [belegt, Android Authority/XDA]. Ausgeliefert wurde es mit Android 8.
* **Sicherheitsupdates endeten 2022** (letztes Patch März/April 2022; Samsung entfernte das S9 von der Update-Liste) [belegt, XDA/Android Authority]. Einzelne Google-Play-System-Updates können weiterhin kommen [Community].
* **Bluetooth:** Das S9 hat Bluetooth 5.0 [Annahme/Vorwissen, in der Suche nicht belegt]. Für Würfel (BLE 4.x) ausreichend.
* **Leistung:** Für einen BLE-/HTTP-/Cast-Dienst um Größenordnungen mehr als nötig und deutlich stärker als ein Pi 3 [Annahme].
* **Akku:** Fest verbaut (nicht ohne Weiteres entnehmbar) und nach ~8 Jahren stark gealtert [Annahme/Vorwissen]. **Dauerbetrieb am Ladegerät** ist ein Risiko: Berichte sehen **Hitze** als Hauptgefahr für Aufblähung;
  empfohlen wird **Ladebegrenzung (~80 %)**, kühler Standort und regelmässige Kontrolle auf Wölbung [Community: iFixit, PhoneArena, openHAB-Forum zu aufgeblähten Tablet-Akkus].
  Ob das S9 eine **eingebaute Ladebegrenzung** hat, ist **nicht belegt** (neuere One-UI-Versionen haben „Akku schützen“; das S9 endet bei One UI 2.5 [Annahme: keine]).
* **Sicherheitsfolge:** Auf einem **ungepatchten Gerät** keine wertvollen Geheimnisse speichern (Hue-Schlüssel, HA-Token, Spotify-Token) und **nicht im offenen Netz/Gästenetz** betreiben; kein Browsen/Apps mit Fremdcode [Annahme].
* **Kompatibilität:** Android 10 = **API 29**. Aktuelle Bibliotheken (Cast, Home APIs, Media3) setzen teils höhere Android-Versionen oder Play-Dienste voraus – **für das S9 vor Entwicklung prüfen** (§5.3 Google Home APIs: Mindestversion nicht belegt).

### 2.2 Was ein „neueres Gerät“ ändert
* Gepflegte Sicherheits- und Systemupdates, ggf. **Akku-Ladebegrenzung**, besseres BLE (5.x), moderne Hintergrund-APIs (Companion-Device-Presence, Foreground-Service-Typen).
* **Aber:** Neuere Android-Versionen sind **strenger** bei Hintergrunddiensten (Android 12: Start von Foreground Services aus dem Hintergrund eingeschränkt; Android 14: Typ-Pflicht) (§3). Neuer heisst nicht automatisch zuverlässiger für Dauerbetrieb.
* **Empfehlung für Android-Betrieb:** ein **günstiges, aktuelles Gerät mit Ladebegrenzung**, das als „Appliance“ dauerhaft steckt (oder ein Tablet an der Wand). Ein altes S9 für **Prototypen und Tests**.

---

## 3. Dauerbetrieb im Hintergrund auf Android (der Knackpunkt)

### 3.1 Was Google offiziell sagt
* BLE-Verbindung im Hintergrund: Es gibt **keine Einschränkung, verbunden zu bleiben**, aber die Verbindung **endet, wenn der Prozess beendet wird**; das Starten von **Foreground Services aus dem Hintergrund
  ist ab Android 12 eingeschränkt**, Activities ab Android 10. Google nennt zwei Wege: **Foreground Service Typ `connectedDevice`** oder die **Companion-Device-Presence-API** [belegt, Android-Doku „Communicate in the background“].
* **Android 14:** Jede Foreground-Service-App muss einen **Typ deklarieren**; für Bluetooth ist das **`FOREGROUND_SERVICE_CONNECTED_DEVICE`**, sonst `SecurityException`; Play-Store-Apps müssen den Typ in der Play Console angeben [belegt].
  (Bei **Sideloading** auf dem eigenen Gerät entfällt die Play-Console-Deklaration [Annahme]; ein ältere `targetSdk` umgeht manche Regeln, ist aber nicht Zukunftssicher.)
* **Companion-Device-Presence:** Nach einmaligem Koppeln über den `CompanionDeviceManager` kann das System die App **beim Auftauchen/Verschwinden des Würfels wecken** (`startObservingDevicePresence`, `CompanionDeviceService`,
  Berechtigung `REQUEST_COMPANION_RUN_IN_BACKGROUND`); eine Foreground-Service-Start aus dem Hintergrund braucht zusätzlich `REQUEST_COMPANION_START_FOREGROUND_SERVICES_FROM_BACKGROUND`. Die String-Variante ist ab **API 36 veraltet**,
  neu: `startObservingDevicePresence(ObservingDevicePresenceRequest)`. Beim Koppeln müssen **Standortdienste** an sein [belegt].
  → Das ist der **robusteste Weg**, aber die **Zuverlässigkeit auf allen Geräten ist nicht belegt** (kein Test in den Quellen).
* **Doze/App-Standby:** Standard-Android erlaubt die Ausnahme per `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` [belegt, Doku]. Ein Foreground Service ist der vorgesehene Weg für laufende Arbeit.

### 3.2 Samsung-Besonderheiten (relevant für S9/Galaxy)
* One UI hat **zusätzliche Listen**: „Sleeping apps“, „Unused apps“, **„Deep sleeping apps“** (Dienste beendet, Alarme verschoben, Netzwerk gesperrt) und **„Never sleeping apps“** [Community, dontkillmyapp.com].
* Berichte: Auch ein Foreground Service **wird teils trotzdem beendet**; die Standard-Ausnahme reicht auf Samsung **nicht immer**; man muss die App zusätzlich in **„Apps, die nie in den Ruhezustand versetzt werden“** eintragen
  und **„Nicht verwendete Apps in den Ruhezustand versetzen“ ausschalten** (sonst nach ~3 Tagen) [Community, dontkillmyapp.com; Samsung-Dev-Forum].
* Samsung versprach (07/2024), unübliche Optimierungen zu entfernen; der **aktuelle Stand auf neuen Geräten ist unbestätigt** [Community].
* **Für das S9 gilt die ältere One-UI-Logik** (Android 10): „Sleeping apps“ als „App-Energiesparfunktion“ [Annahme: Detailnamen je Version prüfen].
* **Folge:** Der Nutzer muss die App **einmalig händisch** aus allen Sparlisten nehmen; nach einem Update oder Neustart kann das erneut nötig sein. Das ist **Wartungsaufwand**, den ein Pi nicht hat.

### 3.3 Berechtigungen (Auszug, nach Android-Version)
* **Ab Android 12:** `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT` (Laufzeit-Berechtigungen); **bis Android 11 (S9 = Android 10):** `ACCESS_FINE_LOCATION` zum BLE-Scannen nötig und Standortdienste an [Annahme/Vorwissen; Quelle „Bluetooth permissions explained“ nur oberflächlich geprüft].
* Benachrichtigungs-Berechtigung (ab Android 13), **dauerhafte Notification** für den Foreground Service (der Nutzer kann sie wegwischen und damit den Dienst beenden [Community]).
* Zwei Berechtigungswelten (≤ 11 und ≥ 12) müssen in der App **beide** unterstützt werden, wenn sie auf S9 **und** neuen Geräten laufen soll.

### 3.4 Praxis-Fazit Hintergrund
Android kann das **prinzipiell**, braucht aber: Foreground Service **oder** Companion-Presence, Batterie-Ausnahme, Samsung-Sonderlisten, Wiederverbindungslogik (§4), Notification dauerhaft, und **Tests über Tage** (Standby, Neustart, Update).
Ein **Pi mit systemd** erreicht dieselbe Zuverlässigkeit mit weniger Sonderfällen [Annahme].

---

## 4. BLE auf Android – Verhalten und Fallen

* **GATT-Status 133** ist ein generischer Fehler (`GATT_ERROR`, 0x85) für viele Ursachen: abgelehnter Verbindungsaufbau, Timeout (~30 s), Gerät ausser Reichweite [Community, Punch Through/Nordic].
  Bewährte Gegenmassnahmen: **`close()` nach Fehler**, ca. **1 s warten**, **Scan vor Connect stoppen**, mehrere Versuche, Wiederverbindung mit Backoff.
* **`autoConnect`:** Die Quellen widersprechen sich. `autoConnect=false` → schneller Versuch mit ~30 s Timeout (endet oft mit 133); `autoConnect=true` → **kein Timeout, wartet im Hintergrund**,
  ist für „Gerät kommt irgendwann wieder in Reichweite“ geeignet, aber **nicht für schnelle Wiederholung**. Praxis: **Mischstrategie** (erst kurz `false`, dann `true`) [Community].
* **Android 15:** Ein Blog berichtet **längere Wiederverbindungszeiten** [Community, Einzelquelle, ungeprüft].
* **Mehrere gleichzeitige Verbindungen (zwei Würfel):** Die **Geräte-/Chip-abhängige Obergrenze** habe ich **nicht belegt**; Android-Geräte schaffen typischerweise einige gleichzeitige GATT-Verbindungen [Annahme]. Zwei Würfel sollten gehen; **testen**.
  Verbindungsaufbau besser **nacheinander** (nicht parallel), wie auch auf dem Pi.
* **Würfel nur eine Verbindung?** BLE-Peripheriegeräte **können** mehrere Zentralen bedienen, viele tun es **nicht** [belegt: Bluetooth-SIG-Hinweis; Beispiel STWINK im ST-Forum]. **Ob der ZEI-/Timeular-Würfel zwei Clients gleichzeitig erlaubt, ist nicht belegt**
  (Timeular-Support nennt nur Neustart/Neuinstallation). OctaLedger hat das schon als Testpunkt im Protokolldokument. **Folge:** Läuft die **Timeular-App oder ein Pi gleichzeitig verbunden**, kann die Android-App ggf. nicht verbinden → **ein Besitzer pro Würfel**.
* **Bibliotheken:** Offizielle Android-BLE-API ist fehleranfällig; verbreitet sind Wrapper wie **Nordic Android-BLE-Library, Kable (Kotlin Multiplatform), RxAndroidBle** [Annahme: nicht im Detail recherchiert; Punch-Through-Guides empfehlen Disziplin: serielle Operationen, Queue].
* **Protokoll:** wie in OctaLedger/Schwesterdokument (Service `c7e70010-…`, Characteristic `c7e70012-…`, Wert 1–8, 0/10 neutral, **nur lesen/abonnieren**) [Community-Referenz, nur an einem Würfel unter Windows beobachtet, **nicht hardwarevalidiert**].

---

## 5. Anbindungen aus einer Android-App

### 5.1 Philips Hue
* **Bridge v1 (deine):** lokal per **HTTP (Klartext)**. **Android blockiert Klartext-HTTP ab Android 9 standardmässig** für Apps mit `targetSdk ≥ 28`; Abhilfe: `networkSecurityConfig` mit `cleartextTrafficPermitted`
  **nur für die Bridge-IP/-Domain** [belegt, Android/Flutter/Xamarin-Dokus]. Machbar, aber ein sichtbares Sicherheitszugeständnis.
* **Bridge v2:** **HTTPS (CLIP v2)** mit eigener Zertifikatskette der Bridge → in der App **Zertifikat pinnen/vertrauen** (OkHttp-`CertificatePinner`/Trust-Manager) [Annahme: Hue-spezifische Android-Quelle nicht gefunden; OctaLedger nutzt TOFU-Pinning].
* **Fernzugriff:** offiziell über die **Remote Hue API** (OAuth, ClientId/Secret via Signify-Entwicklerkonto, Access-/Refresh-Token speichern) [belegt, node-hue-api-Doku]; **mit der v1 funktioniert Cloud/Fernzugriff nicht mehr** (Support-Ende 2020, siehe Schwesterdokument §16.6).
  Alternative: **Tailscale auf dem Telefon** (VPN ins Heimnetz) und lokal schalten [Community].
* **Kein offizielles Android-SDK** für lokale Hue-Steuerung nötig – es sind einfache HTTP-Aufrufe (Retrofit/OkHttp) [Annahme].

### 5.2 Google Cast / Nest Hubs / Speaker
* **Offiziell unterstützt:** **Google Cast Android Sender SDK** (aktuell 23.0.0 laut Cast-Seite) und **Media3 `CastPlayer`** (wechselt automatisch zwischen lokaler Wiedergabe (ExoPlayer) und Cast; `MediaSessionService`) [belegt, Cast-/Media3-Doku].
* **Receiver:** für eine einfache Audio-URL genügt der **Default Media Receiver**, wenn das Format unterstützt wird [belegt, Cast-Doku]; eigene Kanäle/Receiver nur bei Sonderwünschen.
* **Quellenproblem:** Cast spielt **URLs**. Lokale Dateien des Telefons muss **die App selbst per HTTP bereitstellen** (z. B. eingebetteter Webserver wie NanoHTTPD/Ktor) – die Quellen enthalten nichts dazu [Annahme]; die Nest-Geräte müssen die **IP/den Hostnamen des Telefons** erreichen (gleiches WLAN, kein Client-Isolation-Modus).
* **Die bekannten Nest-Eigenheiten** (Schlafmodus, Quick-Play-Fehler, kein Fortsetzen nach Durchsage) stammen aus Home-Assistant-Berichten und gelten **auch hier** [Community] (Schwesterdokument §6.3, §16.5).
* **Telefon-Vorteil:** Die Android-Cast-UI (`MediaRouteButton`) bringt Geräteauswahl, Lautstärke, Wiedergabesteuerung gleich mit; **Bluetooth-Lautsprecher/Kopfhörer** und der **eigene Lautsprecher des Telefons** sind **kostenlose zusätzliche Ausgänge** (ein Pi braucht dafür Hardware).

### 5.3 Google Home APIs (neu – relevant für „Google Home Assistant“)
* Google bietet **Home APIs für Android** (öffentliche Developer-Beta): **Device- und Structure-API** (Geräte im Google-Home-Ökosystem und Matter-Geräte steuern), **Commissioning-API**, **Automation-API** (Automationen erstellen) [belegt, Google Home Developers/Android Central].
  Aktuell unterstützte Matter-Version laut Release Notes **1.4.1.0** (experimentell 1.5.0); bekannte Commissioning-Fehler [belegt].
* **Chance:** Eine Android-App könnte Geräte **direkt über das Google-Home-Konto** steuern (statt über Pi + Hue-API), also auch Dinge, die **nur Google Home** kennt – **ohne eigenen Server** und ohne Home Assistant.
* **Grenzen/Unklar:** Mindest-Android-Version und ob ein **Galaxy S9 (Android 10)** unterstützt wird: **nicht belegt**. Benötigt **Google-Home-Konto/-Struktur**, Entwicklerkonsole, Policy-Auflagen; **Beta-Status**. Ob damit **Nest-Hub-Musik** gesteuert wird (statt Cast), ist **nicht belegt**.
  Hue-Lampen erscheinen in Google Home **nur mit Bridge v2 (Matter)**, **nicht mit deiner v1** (Schwesterdokument §16.6–§16.7).
* **Fazit:** Spannende Option für später, **kein Ersatz** für Hue-/Cast-Direktsteuerung, weil Hue v1 nicht eingebunden werden kann.

### 5.4 Musik und Streaming
* **Spotify:** Das **Spotify Android SDK (App Remote)** steuert die **installierte Spotify-App** (Spotify muss auf dem Gerät installiert sein) [belegt]. Ob **Premium** nötig ist, ist in den Quellen **uneinheitlich** (Spotify-Blog 2018: nicht nur Premium; Foren: Fehler „Premium Required“) [belegt/Community].
  Die **Web API** (Playback-Steuerung auf Connect-/Cast-Geräten) ist der alternative Weg; **seit Juni 2026 soll der Entwicklermodus Premium-Konten verlangen** (nur Überschrift gefunden) [Community/ungeprüft].
* **YouTube Music/YouTube:** **keine offizielle Steuer-API** für Dritt-Apps [Annahme]; Extraktor-Bibliotheken (z. B. NewPipe-Extractor) sind rechtlich/technisch fragil [Annahme].
* **Lokale Dateien:** problemlos mit **Media3/ExoPlayer** auf dem Telefon oder Cast per eigener HTTP-URL.
* **Hintergrundwiedergabe:** `MediaSessionService` mit Foreground Service ist der vorgesehene Weg [belegt, Media3-Doku].

### 5.5 Matter, MQTT, Home Assistant
* **Matter:** Android kann Matter-Geräte **koppeln** (Home Mobile SDK, `CommissioningRequest`) und die **Home APIs** nutzen; **Matter-Gerät/Brücke zu sein** (Würfel als Generic Switch) ist **nicht der Android-App-Weg** [Annahme; keine Quelle]. Siehe Schwesterdokument §16.7 (Matter ist spätere Option).
* **MQTT:** Android-Clients (z. B. Eclipse Paho/HiveMQ-Client) funktionieren, im Hintergrund aber wieder dem Doze-/Standby-Problem unterworfen [Annahme].
* **Home Assistant:** Die offizielle **Companion-App** bietet Sensor-Meldungen; **BLE-GATT-Notifications eines Fremdgeräts** gehören laut Suche **nicht** zum Standardumfang (kein Beleg gefunden) [Annahme].

---

## 6. Technologieoptionen für die App

### 6.1 Native Android (Kotlin, Jetpack Compose) – **empfohlen, falls Android**
* Voller Zugriff auf BLE-, Foreground-Service-, Companion-, Cast- und Media3-APIs; beste Zuverlässigkeit [Annahme].
* Aufwand: höher als ein Python-Skript; Android-Studio-Know-how nötig; zwei Berechtigungsmodelle (≤ 11 / ≥ 12).
* UI mit **Jetpack Compose**: Würfelstatus, Zuordnung Seite→Aktion, Batterie, Logs.
* Tests: JUnit für Zustandslogik (Entprellung, Neutralwert) – 1:1 **aus OctaLedger portierbar** (Python → Kotlin); BLE per **Fake-Transport** wie in OctaLedger.

### 6.2 Python weiterverwenden (Wiederverwendung von OctaLedger-Code)
| Weg | Stand laut Bleak-Doku | Bewertung |
|---|---|---|
| **Kivy + python-for-android/Buildozer** | Bleak-Backend „nur mit Kivy getestet“, **nicht vollständig getestet** [belegt] | möglich, aber riskant für Dauerbetrieb |
| **BeeWare/Chaquopy** | Neuer Bleak-Android-Backend nutzt Chaquopy, **Python ≥ 3.13**, **Toga-GUI erforderlich** zum Anfordern der Bluetooth-Berechtigungen [belegt]; eigenes Projekt **bleekWare** als „begrenzte“ Alternative [Community] | zukunftsfähiger, aber **Foreground-Service/Hintergrund** und Doze bleiben ungelöst |
| **Termux** (Python in einer Linux-Umgebung) | **keine Belege** für Bluetooth-LE-Zugriff aus Termux gefunden | nicht empfohlen [unverifiziert] |

* **Fazit:** Python auf Android taugt für **Prototypen**, nicht für einen **24/7-Dienst**. Der wiederverwendbare Teil ist die **Logik/das Wissen**, nicht der Python-Code. **Direkte Übernahme von `src/octaledger/`: nein**
  (Windows-/Streamlit-/FastAPI-Anteile, Pfade, SQLite-Anbindung).

### 6.3 No-Code/Low-Code (Tasker, MacroDroid, Automate) – **nicht geeignet**
* **Tasker:** alte Forenberichte (2013–2015) bezeichnen BLE als unzuverlässig; **kein aktueller Auslöser für GATT-Benachrichtigungen** gefunden [Community].
* **MacroDroid:** Bluetooth-Trigger nur **Gerät verbunden/getrennt**, **keine GATT-Daten** [Community].
* **Automate:** hat GATT-Read-Blöcke, aber **keine Notification-Abos** gefunden; Nutzer berichten „Read not permitted“ und flüchtiges Verhalten (Oktober 2025) [Community].
* → Die **Würfelseite** (Notification-Wert) kann damit **nicht zuverlässig** ausgelesen werden. Als **Ziel-Baukasten** (Aktion auslösen, wenn die eigene App einen Intent sendet) kann Tasker/MacroDroid aber sinnvoll sein [Annahme].

### 6.4 Cross-Plattform (Flutter, React Native, Kotlin Multiplatform) [Annahme/nicht recherchiert]
* Wären nur sinnvoll, wenn **auch iOS** gewünscht ist. Plugins für BLE/Foreground Services sind oft die **Schwachstelle**; für Dauerbetrieb ist **native** meist zuverlässiger.
* **Kable (KMP)** wurde in den Suchen nicht belegt (nur genannt).

### 6.5 Distribution
* **Sideloading** (APK) reicht für den Eigenbedarf. **Play-Store-Veröffentlichung** brächte Auflagen (Foreground-Service-Deklaration, Datenschutzerklärung, ggf. Google-Home-Developer-Policy) [belegt: Play-Console-Hilfe zu FGS-Typen].

---

## 7. Architekturvarianten (Android im Zusammenspiel mit dem Pi)

| Variante | Beschreibung | Eignung |
|---|---|---|
| **P** Nur Pi (Schwesterdokument) | Pi liest Würfel, steuert alles, headless | **Ziel 1** sehr gut |
| **M1** Nur Android | App liest Würfel, steuert Hue/Cast direkt, UI auf dem Telefon | **Ziel 2** gut; **Ziel 1** nur mit festem, gepflegtem Gerät |
| **M2** Android als **BLE-Brücke** | App liest Würfel, sendet Ereignisse (MQTT/HTTP) an den **Pi**, der steuert | Erweitert BLE-Reichweite; **nutzt Telefon als „Dongle“** – Doze-Problem bleibt |
| **M3** Android als **Fernbedienung/Konfigurator** für den Pi | Pi-Dienst hat REST/MQTT; die App ist reine UI (kein BLE) | **Sehr gute Ergänzung** zu P; keine Hintergrundprobleme |
| **H** Hybrid: Pi daheim + mobiler Android-Hub unterwegs | zwei Besitzer-Geräte; Würfel hat nur **einen** gleichzeitigen Client [Annahme] → Umschalt-Logik | **Ziel 1 + 2**, aufwendig |

**Wichtige Randbedingung (Würfel nur ein Client):** Bei **H** kann der Würfel nur mit **einem** Gerät verbunden sein; Wechsel (Pi ↔ Telefon) braucht ein Protokoll (z. B. MQTT „Besitzer“).

---

## 8. Vergleich Raspberry Pi 3 vs. Android-App (nach Kriterien)

| Kriterium | Pi 3 (headless) | Android (S9) | Android (neues Gerät) |
|---|---|---|---|
| **Dauerbetrieb 24/7** | sehr gut (systemd, Watchdog) | schwach: Doze, Samsung-Listen, Akku | mittel: bessere Doku/Updates, aber strenge FGS-Regeln |
| **BLE-Stabilität** | gut bei serialisierter Nutzung (BlueZ-Eigenheiten) | mittel (GATT 133, Hersteller-Stack) | mittel–gut |
| **Reichweite** | fix (Pi-Standort) | fix, aber **mitnehmbar** | **mitnehmbar** |
| **Mobil/unterwegs** | nur mit Zusatzaufwand | **ja** (Mobilfunk) | **ja** |
| **Display/UI** | nein (Web/CLI/Matrix) | **ja** (Touch) | **ja** |
| **Audio-Ausgabe lokal** | Zusatzhardware (USB-DAC/Pulse) | **ja** (Lautsprecher + BT-Boxen) | **ja** |
| **Rechenleistung** | knapp (Pi 3) | reichlich | reichlich |
| **Sicherheitsupdates** | ja (Raspberry Pi OS) | **nein (seit 2022)** | ja, begrenzt |
| **Strom/Betriebskosten** | sehr niedrig | niedrig, aber Akku-Alterung | niedrig |
| **Wartung** | gering (OS-Updates) | höher (Berechtigungen, Sparlisten, Updates) | mittel |
| **Hue v1** | HTTP-Adapter | HTTP-Adapter + Klartext-Freigabe | wie S9 |
| **Hue v2/Matter/Google Home APIs** | Backend wählbar | Home APIs **direkt** möglich (Beta) | Home APIs möglich (Beta) |
| **Anschaffung** | vorhanden | vorhanden | zusätzliche Kosten |
| **Entwicklungsaufwand** | niedrig (Python, aus OctaLedger) | **höher** (Kotlin/Android) | **höher** |
| **Wiederverwendung OctaLedger** | **hoch** (Python-Code) | nur **Konzepte** | nur **Konzepte** |

**Ergebnis:** Für **Ziel 1** gewinnt der **Pi**; für **Ziel 2** und für **UI** gewinnt **Android**. Eine **Kombination (M3 oder H)** nutzt die Stärken beider.

---

## 9. Was aus OctaLedger ableitbar ist (für die Android-App)

| OctaLedger-Baustein | Nutzbar für Android | Wie |
|---|---|---|
| `domain/orientation.py`, `state_machine.py` (Entprellung, Neutralwerte, Verbindungsautomat) | **Konzept 1:1** | In Kotlin neu schreiben; Testfälle aus den Python-Tests **übernehmen** |
| `infrastructure/ble/protocol.py` (Service-/Characteristic-IDs, Decoder) | **Wissen 1:1** | Konstanten + Decoder portieren; Rohwert-Logging (0x09/0x0B/0x0D-Beobachtung) beibehalten |
| `ble/fake.py` (FakeTransport) | **Muster** | Fake-BLE-Schnittstelle für JVM-Tests |
| `domain/battery.py` | Konzept | Batterie-Service der Würfel → Anzeige/Benachrichtigung |
| `integrations/hue.py` (CLIP v2, TOFU-Pinning), `homeassistant.py`, `mqtt.py` | **Konzept, nicht Code** | Hue **v2**-Teil nützt dir mit v1 nichts; v1-Adapter neu |
| `outbox.py`, `steps.py`, `conditions.py` (Warteschlange, Aktionsschritte) | Konzept | Sinnvoll auch auf Android (Wiederholungen, wenn Netz weg) |
| `domain/music*.py`, `playlist.py` | Konzept | Playlist-/Shuffle-Logik portierbar |
| `core/errors.py` (stabile Fehlercodes), Log-Redaktion | Konzept | Fehlercodes + Redaktion von Tokens/Adressen beibehalten |
| Streamlit-Dashboard, Windows-Tray/Toast/Autostart, FastAPI-Server | **entfällt** | Ersatz: Compose-UI, Foreground-Service-Notification |
| Arbeitsweise (`CLAUDE.md`: Tests, Linter, Doku, Ehrlichkeit) | **übernehmen** | Android: ktlint/detekt, Unit-Tests, Doku; Hardwaretests ehrlich kennzeichnen |

**Rechtliches:** OctaLedger hat **noch keine Lizenz** (offener Punkt). Vor Übernahme von Code in ein neues (evtl. öffentliches) Repo **Lizenz klären**. Nicht von Timeular/EARLY abgeleitet; Markennamen nicht im Projektnamen verwenden.
Beim Google-Home-APIs-Weg gelten **Google-Home-Developer-Policies** [belegt].

---

## 10. Empfohlener Weg und Spikes

### 10.1 Empfehlung
1. **Pi-Hub wie im Schwesterdokument** als Hauptsystem (Ziel 1).
2. **Optional ein kleiner Android-Prototyp** (Variante M3), der den Pi **fernsteuert/konfiguriert** (REST/MQTT) – geringes Risiko, hoher Nutzen.
3. **Nur wenn Ziel 2 (unterwegs) wirklich gebraucht wird:** mobiler Hub auf einem **neueren Android-Gerät** (Variante M1/H), mit Tailscale für Heimzugriff. Dann zuerst Spike 10.2.
4. **Auf dem S9 experimentieren** (Prototyp), aber **nicht als Dauer-Hub** betreiben.

### 10.2 Android-Spike (ca. 1 Tag, mit dem S9)
| Schritt | Test | Erfolg |
|---|---|---|
| 1 | Android-Studio-Projekt (Kotlin), `minSdk 29`; BLE-Scan nach Würfel, Berechtigungen (Standort ≤ 11) | Würfel erscheint in der Liste |
| 2 | Verbinden + Notification abonnieren, Rohwerte loggen | Seitenwechsel in der App sichtbar |
| 3 | **Foreground Service** (`connectedDevice`) + Batterie-Ausnahme + Samsung-„Never sleeping“ | Verbindung hält **Stunden** bei ausgeschaltetem Display |
| 4 | **Companion-Presence-Test** (Koppeln, Wecken nach Weggehen/Wiederkommen) | App erwacht nach >1 h Inaktivität |
| 5 | **Reconnect-Test** (Würfel aus/an, Reichweite, Flugmodus, Neustart des Telefons) | Selbstheilung ohne Eingriff |
| 6 | **Zweiter Würfel gleichzeitig**; **Timeular-App aus/an** (Mehrfach-Client?) | Verhalten notieren |
| 7 | Hue v1: Klartext-HTTP an Bridge-IP (networkSecurityConfig) | Szene wird ausgelöst |
| 8 | Cast: Media3 `CastPlayer` + eigene HTTP-URL an Nest | Ton auf Hub/Speaker; Schlafzustand testen |
| 9 | 24–72 h Dauertest am Ladegerät mit **Ladebegrenzung/Temperatur-Notiz** | Protokoll, Fehlerrate |

### 10.3 Wenn die Spikes gut laufen: Phasen
P0 Spike → P1 BLE-Kern (Service, Zustandsautomat, Fehlercodes) → P2 Hue (v1/v2) → P3 Musik lokal (Media3) → P4 Cast → P5 UI/Zuordnung → P6 Fernzugriff (Tailscale/Remote-API) → P7 Optional: Home APIs, MQTT zum Pi, Matter-Kopplung.

---

## 11. Risiken

| Risiko | Wirkung | Gegenmassnahme |
|---|---|---|
| Hintergrunddienst wird beendet (Doze/Samsung) | Würfel ohne Wirkung | FGS + Companion-Presence, Sparlisten, Watchdog/Notification, **Dauertests** |
| **Android 10 ohne Sicherheitsupdates** (S9) | Angriffsfläche im Heimnetz | Nur im eigenen Netz, keine wertvollen Tokens, oder neueres Gerät |
| **Akku im Dauerbetrieb** | Aufblähung/Brandrisiko | Ladebegrenzung, kühler Ort, Kontrolle, Gerät ohne Wölbung, besser kein 8-Jahre-Akku |
| GATT-133/Wiederverbindung | Aussetzer | Backoff, `close()`+Pause, Scan stoppen, serielle Operationen |
| Würfel nur **ein** Client | Telefon und Pi/Timeular-App stören sich | Besitzer-Konzept, ein Gerät pro Würfel |
| **Klartext-HTTP** zur Hue v1 | Mitlesbar im LAN | Nur Heim-LAN, Netzwerk-Sicherheitskonfiguration pro Host, mittelfristig Bridge v2 |
| Home APIs: Beta, Policies, Mindestversion unklar | Funktion fehlt/ändert sich | Als Option behandeln, nicht als Basis |
| Streaming-Dienste (Spotify-Dev-Regeln, YouTube-Extraktoren) | Musik fällt aus | Lokale Dateien als Basis; Streaming optional |
| Entwicklungsaufwand/Wissen (Kotlin) | Verzögerung | Spike zuerst, kleiner Funktionsumfang |
| Lizenz/Markenfragen | rechtlich | vor Veröffentlichung klären |

---

## 12. Direkte Antwort auf deine Frage

> „Sollte man einfach alles über eine Smartphone-App machen? Ein Handy hat Bluetooth, WLAN, Display, Lautsprecher, Rechenleistung …“

* **Technisch ja – es ist möglich**, auch mit einem alten S9 als Prototyp (Android 10, Bluetooth 5.0 [Annahme]).
* **Praktisch ist ein Smartphone als 24/7-Hub schwächer als ein Pi**, weil Android **Hintergrundprozesse aktiv einschränkt**, Samsung **zusätzlich**, das S9 **keine Sicherheitsupdates** mehr bekommt und der **Dauerbetrieb am Ladegerät** den alten Akku belastet.
  Die vielen „Hardware-Vorteile“ des Telefons (Display, Lautsprecher, Mobilfunk) sind für einen **festen Heim-Hub** **nicht entscheidend**, für einen **mobilen** Hub aber **sehr**.
* **Beste Strategie:** **Pi als Heim-Hub** + **Android als Fernbedienung/Konfigurator** (und bei Bedarf **mobiler Hub** auf neuerem Gerät). Das S9 für **Entwicklung/Tests**.

---

## 13. Offene Fragen an dich

* **Q1 (entscheidend):** Bleiben die Würfel **daheim** (Ziel 1) oder sollen sie **mit dir reisen** (Ziel 2)? Oder beides?
* **Q2:** Welches Android-Gerät genau (Modell, Android-Version, Akkuzustand)? Gibt es ein **neueres Zweitgerät** für den Dauerbetrieb?
* **Q3:** Soll die App **nur Fernbedienung/Konfigurator** für den Pi sein (M3) oder **selbst die Würfel lesen** (M1/M2/H)?
* **Q4:** Hast du **Kotlin/Android-Erfahrung**, oder soll die Wahl auf einen **Pi-Prototyp mit Python** fallen (schneller)?
* **Q5:** Hue: **bei v1 bleiben** oder **Bridge v2** (Matter, Google Home APIs, Remote API)?
* **Q6:** Wie wichtig ist **Streaming** (Spotify/YouTube) gegenüber **lokalen Dateien**? Welche Dienste?
* **Q7:** Soll das Projekt **öffentlich** werden (Lizenz, Play-Store-Auflagen)?
* **Q8:** Ist es dir recht, dass das Telefon dauerhaft **am Ladegerät** läuft (Akku-/Sicherheitsrisiko), oder lieber ein festes Gerät (Pi)?

---

## 14. Nicht verifiziert (Transparenz)

* **Zuverlässigkeit** von Foreground Service/Companion-Presence auf **deinem** S9 und auf neuen Samsung-Geräten (keine Tests, nur Doku/Berichte).
* **Samsung-Energiesparverhalten auf Android 10/One UI 2.x** im Detail und Stand 2026 auf neuen Geräten.
* **Bluetooth-5.0-Angabe des S9** und **maximale gleichzeitige BLE-Verbindungen** auf dem S9.
* **Ob der Timeular-/ZEI-Würfel zwei gleichzeitige Verbindungen zulässt.**
* **Home APIs:** Mindest-Android-Version, S9-Kompatibilität, Steuerung von Nest-Hub-Musik, Beta-Stabilität, Preis/Policy.
* **Hue v2 auf Android:** Zertifikats-Handling (nur Annahme); **Remote-API** mit Bridge v1 (vermutlich nicht).
* **Spotify:** Premium-Pflicht von App Remote, Auswirkungen der Entwicklermodus-Änderung (Juni 2026).
* **Ladebegrenzung** im S9 (vermutlich nicht vorhanden).
* **Termux/BLE**, Flutter/React-Native-BLE-Plugins, Kable, Android-BLE-Bibliotheken im Detail (nicht recherchiert).
* **Home-Assistant-Companion-App und BLE-Notifications** (kein Beleg).

---

## 15. Quellen (Websuche vom 2026-11-23)

Android: Hintergrund, Dienste, Energiesparen
* Android Developers – BLE im Hintergrund: https://developer.android.com/develop/connectivity/bluetooth/ble/background
* Android Developers – Foreground-Service-Typen Pflicht (Android 14): https://developer.android.com/about/versions/14/changes/fgs-types-required
* Play Console – Foreground-Service-Anforderungen: https://support.google.com/googleplay/android-developer/answer/13392821?hl=en
* Android Developers – Doze und App-Standby: https://developer.android.com/training/monitoring-device-state/doze-standby
* Android Developers – Companion-Device-Pairing: https://developer.android.com/develop/connectivity/bluetooth/companion-device-pairing
* Android Developers – `CompanionDeviceManager`: https://developer.android.com/reference/android/companion/CompanionDeviceManager
* Beyond the Foreground Service (BLE ab Android 12, Blog): https://dev.to/ble_advertiser/beyond-the-foreground-service-reliable-background-ble-connection-management-on-android-12-2n78
* Android BLE Scanning 2026 (Blog): https://bleadvertiserapp.medium.com/android-ble-scanning-in-2026-why-your-app-stops-finding-devices-in-the-background-and-how-to-fix-ba5ae06c17c3
* Bluetooth-Berechtigungen auf Android erklärt: https://www.offlineprotocol.com/learning/bluetooth-le/bluetooth-permissions-on-android-explained
* dontkillmyapp.com – Samsung: https://dontkillmyapp.com/samsung
* Samsung-Dev-Forum – „optimize battery usage“ vs. „never sleeping apps“: https://forum.developer.samsung.com/t/optimize-battery-usage-vs-never-sleeping-apps/16047

BLE auf Android
* Punch Through – Android BLE Guide: https://punchthrough.com/android-ble-guide/
* Punch Through – Android BLE Connect Flow: https://punchthrough.com/how-to-android-ble-connect/
* Punch Through – 4 Tips: https://punchthrough.com/android-ble-development-tips/
* Making Android BLE work – part 2 (autoConnect): https://medium.com/@martijn.van.welie/making-android-ble-work-part-2-47a3cdaade07
* GATT-Status 133: https://dev.to/ble_advertiser/demystifying-android-ble-gatt-status-133-common-causes-and-robust-solutions-for-connection-32la
  und https://github.com/android/connectivity-samples/issues/18
* Android 15 und BLE-Wiederverbindung (Blog, Einzelquelle): https://bleadvertiserapp.medium.com/android-15-broke-ble-reconnection-speed-heres-the-fix-2525bda500e7
* Bluetooth SIG – ein Peripheriegerät mit mehreren Zentralen: https://www.bluetooth.com/blog/how-one-wearable-can-connect-with-multiple-smartphones-or-tablets-simultaneously/
* Timeular-Support – Troubleshooting der Mobile-App: https://support.timeular.com/en/articles/5845230-troubleshooting-the-mobile-app

Samsung Galaxy S9
* Android Authority – Ende des Software-Supports: https://www.androidauthority.com/samsung-galaxy-s9-end-of-software-support-3149055/
* XDA – Samsung beendet Support für S9/S9+: https://www.xda-developers.com/samsung-ends-software-support-galaxy-s9-galaxy-s9-plus/
* GSMArena: https://www.gsmarena.com/samsung_drops_software_support_for_galaxy_s9-news-53842.php

Netzwerk/Hue
* Flutter – Klartext-HTTP standardmässig deaktiviert: https://docs.flutter.dev/release/breaking-changes/network-policy-ios-android.html
* Xamarin/Microsoft – Cleartext & Network Security Config: https://devblogs.microsoft.com/xamarin/cleartext-http-android-network-security/
* HTTP-Requests auf Android Pie: https://dev.to/varunbarad/http-network-requests-on-android-pie-58ci
* Hue Remote API (OAuth, node-hue-api-Doku): https://www.github.com/peter-murray/node-hue-api/blob/typescript/docs/remoteApi.md
* Hue-Entwicklerbedingungen: https://developers.meethue.com/?p=820
* (Hue v1/v2, Matter, Google Home siehe Quellenliste im Schwesterdokument §16.13)

Cast / Media
* Google Cast SDK: https://developers.google.com/cast/
* Cast in die Android-App integrieren: https://developers.google.com/cast/docs/android_sender/integrate
* Media3 – CastPlayer: https://developer.android.com/media/media3/cast/create-castplayer
* Media3 1.9.0 Neuerungen: https://android-developers.googleblog.com/2025/12/media3-190-whats-new.html

Google Home APIs / Matter
* Home APIs Android – Release Notes: https://developers.home.google.com/apis/android/release-notes
* Home Mobile SDK / Commissioning: https://developers.home.google.com/matter/apis/home/commissioning
* Google Developers Blog – Home APIs: https://developers.googleblog.com/build-the-future-of-home-with-google-home-apis/
* Home APIs öffentliche Developer-Beta (Android Central): https://www.androidcentral.com/apps-software/google-home-apis-and-runtime-are-now-entering-public-developer-beta
* Google Home Developer Policies: https://developers.home.google.com/policies

Spotify
* Spotify Android SDK / App Remote: https://developer.spotify.com/documentation/android
* App Remote Library: https://spotify.github.io/android-sdk/app-remote-lib
* Hinweise zu Premium-Pflicht (Community): https://community.spotify.com/t5/Spotify-for-Developers/Spotify-Premium-Required/td-p/5425199

Python auf Android
* Bleak – Android-Backend (BeeWare/Chaquopy): https://bleak.readthedocs.io/en/latest/backends/android.html
* Bleak – Android-Backend (stabile Doku, python-for-android): https://bleak.readthedocs.io/en/stable/backends/android.html
* Toga-Issue zur Bleak-Portierung: https://github.com/beeware/toga/issues/740
* bleekWare (BeeWare-BLE-Ergänzung): https://git.histb.com/MarkusPiotrowski/bleekWare

No-Code-Automation
* Automate – GATT-Notification nicht möglich: https://groups.google.com/g/automate-user/c/20RMQ5Sb8hc
* Automate – GATT-Read-Fehler (2025): https://groups.google.com/g/automate-user/c/dVoRjJNG2S8
* Tasker – BLE-Unterstützung (Forum): https://groups.google.com/g/tasker/c/TNVjOnr_vWc/m/adlkRmj_Y6cJ
* MacroDroid (Überblick): https://en.wikipedia.org/wiki/MacroDroid

Akku/Dauerbetrieb
* iFixit – aufgeblähter Akku: https://www.ifixit.com/News/97030/why-is-your-old-phone-battery-swollen
* PhoneArena – Gründe: https://phonearena.com/news/phone-battery-swollen-reasons_id161078
* openHAB-Forum – aufgeblähter Tablet-Akku (Brandgefahr): https://community.openhab.org/t/bloated-battery-in-tablet-fire-hazard/145821
* Chargie – Aufblähung/Ladebegrenzung (Herstellerblog, mit Eigeninteresse): https://chargie.org/battery-swelling-causes-and-prevention/

OctaLedger (intern, nur zur Ableitung gelesen)
* `docs/BLE_PROTOCOL.md`, `docs/ARCHITEKTUR.md`; Schwesterdokument `RECHERCHE_CubeHub-Raspberry-Pi.md`


---
---

# NACHTRAG 1 (2026-11-23) – Hue Bridge v2 (BSB002), Kotlin vs. Java, Entwicklungsumgebung

**Dieser Nachtrag korrigiert §0, §5.1, §6.2, §6.4, §7 (Hue-Zeilen), §9 (Hue-Zeile) und §13 Q5.** Wo diese Abschnitte „Hue v1“, „Klartext-HTTP“ oder „Python auf Android“ voraussetzen, **gilt dieser Nachtrag**.
Labels wie oben: **[belegt]**, **[Community]**, **[Annahme]**.

## 16. Deine Hue Bridge ist eine v2 (BSB002) – Folgen für die Android-App

Die **vollständige Recherche** zur Bridge (Modell-ID, Firmware **6.5.1978688000**, Release-Notes, Limits, Matter, API, Zertifikate) steht im **Schwesterdokument, Nachtrag 2 (§17)**. Kurzfassung:

* **BSB002 = „Bridge v2“ (quadratisch, abgerundete Ecken)** [belegt]; „2.1“ habe ich nicht belegt gefunden (unkritisch). Die neueste Bridge ist die **Bridge Pro (BSB003)**, nicht „v3“.
* **Firmware 6.5.1978688000 ist die aktuelle Bridge-v2-Version (12.11.2026)** [belegt, Philips-Release-Notes]: neue Wired-Module, Fix für Sommerzeit-Zeitpläne; 24.09.2026: Umbenennung der Versionsanzeige auf „6.x“. **Support-Ende für BSB002 nicht angekündigt**, ≥ 36 Monate Support zugesagt [belegt/Community].
* **Android-spezifische Folgen:**
  1. **Kein Klartext-HTTP nötig.** Die v2-API ist **nur HTTPS** (die v1-API nutzt HTTP) [Community/Signify-Entwicklerseite]. Die **Ausnahme `cleartextTrafficPermitted`** (§5.1) **entfällt** – das ist ein Sicherheitsgewinn. Gestrichen werden auch die Hinweise zu „Hue v1 Adapter“ und „Klartext-HTTP-Risiko“ in §7/§11.
  2. **Zertifikat:** Seit **22.05.2025** nutzt die Bridge **ein Signify-signiertes HTTPS-Zertifikat** statt selbstsigniert [belegt, Release-Notes]. **Ob Android dieses Zertifikat im System-Truststore akzeptiert, habe ich nicht belegt** [Annahme: Signify-Root-CA ggf. nicht enthalten; IP-Zugriff passt eventuell nicht zum Zertifikatsnamen]. **Spike-Punkt:** `OkHttp`-Request auf `https://<bridge-ip>/clip/v2/resource/bridge` testen; bei Fehler **eigene Trust-Konfiguration** (Signify-CA im `network_security_config` oder `CertificatePinner`) – **keine** pauschale „alles vertrauen“-Lösung.
  3. **Application Key:** Taste an der Bridge drücken → `POST /api` (`generateclientkey`) → Key im Header **`hue-application-key`** [Community]. Key **in Android Keystore/EncryptedSharedPreferences** speichern; **nicht** im Quelltext.
  4. **Event-Stream (SSE)** `GET /eventstream/clip/v2` [Community] → in der App z. B. mit OkHttp-SSE/Ktor – hält jedoch eine **dauerhafte HTTPS-Verbindung** offen; im Hintergrund unterliegt sie den Doze-/Samsung-Regeln (§3). Für reines „Szene auslösen“ **nicht nötig**.
  5. **Szenen-Recall** (Vorwissen, in P0 prüfen): `PUT /clip/v2/resource/scene/<id>` mit `{"recall":{"action":"active"}}` [Annahme].
  6. **Fernzugriff:** mit der v2 **funktioniert die Hue-Remote-API (OAuth, Cloud)** [belegt] – ein **mobiler Hub unterwegs** (Variante M1/H) kann Licht **ohne VPN** schalten; Alternative bleibt **Tailscale**. Voraussetzung: Hue-Konto und Entwickler-Registrierung für die Remote-API (Signify-Developer-Konto, ClientId/Secret) [belegt].
  7. **Google Home APIs (§5.3):** Mit der v2 erscheinen die Lampen **per Matter in Google Home** (lokale Matter-Steuerung seit Okt. 2026) [belegt] → die **Home APIs** wären ein **zweiter, ernstzunehmender Weg** (Android-App → Google-Home-Konto → Hue), **Beta/Mindest-Android-Version weiter ungeklärt**.
* **Ratenlimit:** Richtwerte ~10 Befehle/s an Lampen, ≤ 1/s an Gruppen (alte Empfehlung), für v2 wird ~20 Anfragen/s genannt [Community, widersprüchlich] → in der App **Warteschlange/Drossel** vorsehen (OctaLedger-Outbox als Vorbild).
* **Korrigierte Empfehlung Hue (Android):** **CLIP v2 direkt**, kein v1-Adapter, kein Bridge-Kauf; Matter/Home APIs sind optionale Zusätze.

---

## 17. Kotlin oder Java? (Antwort: **Kotlin**)

### 17.1 Entscheidungsgrundlage
| Kriterium | **Kotlin** | **Java** |
|---|---|---|
| Offizielle Linie von Google | seit **2019 bevorzugte Sprache** für Android [Community-Quellen; nicht gegen Google-Doku geprüft] | weiterhin unterstützt, nicht mehr bevorzugt |
| **Jetpack Compose** (moderne UI) | **nur Kotlin** – beim Anlegen eines Compose-Projekts ist „Kotlin“ die **einzige** Sprachoption [belegt, Google-Compose-Setup] | nicht für Compose nutzbar (klassische XML-Views möglich) [Annahme] |
| BLE-Bibliotheken | **Nordic Kotlin-BLE-Library** (nutzt Coroutines statt Callbacks) – laut Nordic **löst sie die ältere Java-Library ab**; **Kable** ist Kotlin-first [belegt, GitHub-Seiten] | ältere **Nordic Android-BLE-Library** (Java, in Ablösung; verlangt für neue Versionen Java 17) [belegt] |
| Asynchronität (BLE, HTTP, SSE, Cast) | **Coroutines/Flow** – passt zu „Ereignisse (Würfelseite) → Aktion“ | Callbacks/Threads/RxJava – fehleranfälliger |
| Verbreitung | über 95 % der Top-1000-Apps nutzen Kotlin (Zahl **Sekundärquelle**, nicht geprüft) | viel Altcode, weniger Neues |
| Laufzeit | praktisch gleich (beide nach ART/Bytecode) [Community] | gleich |
| Interop | Java-Bibliotheken nutzbar [Annahme] | Kotlin-Code aufrufbar [Annahme] |
| Lernaufwand für dich | Syntax modern und kompakt; **Coroutines/Flow muss man lernen** (auch mit Java-Libraries, Nordic/Kable setzen es voraus) | bekannter, falls du Java kannst – aber mehr Boilerplate und Callback-Hölle bei BLE |

**Empfehlung: Kotlin + Jetpack Compose + Coroutines/Flow.** Begründung in einem Satz: *Alle modernen BLE-/UI-/Android-Bausteine sind Kotlin-first, und Java bringt hier nur Altlasten.*
**Wann Java trotzdem sinnvoll wäre:** nur, wenn du **bereits fließend Java** kannst und **keine** Compose-UI/neuen Libraries brauchst – dann spare ich dir aber keine Arbeit, weil BLE-Code in Java deutlich umständlicher ist [Annahme].
**Für dich als Python-Entwickler (OctaLedger):** Kotlin ist **statisch typisiert** (wie dein `mypy --strict`-Stil), kennt `data class` (≈ `@dataclass(frozen=True)`), `sealed class/interface` (≈ deine Zustandsautomaten/Enums) und **Null-Sicherheit** [Annahme aus Vorwissen]. Das erleichtert das **Portieren der Domänenlogik**.

### 17.2 Empfohlener Tech-Stack (für dein Vorhaben)
| Zweck | Wahl | Status |
|---|---|---|
| Sprache/UI | **Kotlin**, **Jetpack Compose** | belegt (Compose = Kotlin) |
| BLE | **Nordic Kotlin-BLE-Library** (oder **Kable**) | belegt (Existenz), Eignung für **ZEI-Würfel ungetestet** |
| HTTP/Hue | OkHttp oder Ktor + kotlinx.serialization | Annahme (nicht recherchiert) |
| Wiedergabe/Cast | **Media3** (`ExoPlayer`, `CastPlayer`, `MediaSessionService`) | belegt (siehe §5.2) |
| Hintergrund | **Foreground Service `connectedDevice`** / **Companion-Presence** | belegt (siehe §3) |
| Speicherung | DataStore/Room, Geheimnisse im **Keystore** | Annahme |
| Tests | JUnit + **Fake-BLE-Schnittstelle** (Muster aus OctaLedger) | Annahme |
| Qualitätswerkzeuge | ktlint + detekt (≈ ruff/mypy) | Annahme (nicht recherchiert) |

---

## 18. Entwicklungsumgebung: wie umständlich ist es?

### 18.1 Was man braucht
* **Android Studio** (offizielle IDE, enthält Editor, Build-System Gradle-Integration, SDK-Manager, Emulator, Geräteverwaltung) [belegt: Android-Doku].
* **Systemvoraussetzungen (Windows):** **64-Bit-Windows 10 oder neuer**; **RAM: 8 GB (nur Studio)**, **16 GB (Studio + Emulator)**, **32 GB empfohlen**; für den **Emulator** muss **Hardware-Virtualisierung (VT-x/AMD-V)** im BIOS aktiv sein [belegt, Android-Doku „Install Android Studio“].
  Installationsgrösse laut Wikipedia **~8–9,5 GB** inkl. Komponenten [Community]; zusätzliche SDK-Plattformen und Gradle-Caches kommen hinzu [Annahme: mehrere GB].
* **JDK:** Android Studio bringt in der Regel ein eigenes JDK mit [Annahme: in der Suche nicht bestätigt] → **kein separates Java-Setup nötig**.
* **Versionsstand:** Die offizielle Seite nennt „Narwhal“ als aktuell stabil, Wikipedia nennt „2025.3.4 (21.04.2026)“, Releases „Panda“ (Feb./Apr. 2026) existieren – die **aktuelle Version selbst prüfen** (developer.android.com/studio) [Community/widersprüchlich].
* **Emulator:** Für **BLE-Tests nützlich ist er nicht** (der Emulator hat **kein echtes Bluetooth**) [Annahme] → **echtes Gerät nötig**; dein S9 ist dafür gut geeignet. Der Emulator ist für dich **verzichtbar** (spart RAM, Virtualisierung).

### 18.2 Einrichtung Schritt für Schritt (Ablauf)
| Schritt | Tätigkeit | Aufwand (Schätzung, Annahme) |
|---|---|---|
| 1 | Android Studio herunterladen und installieren; beim ersten Start **SDK-Komponenten** herunterladen lassen | 30–60 min (Downloadgrösse) |
| 2 | **Neues Projekt „Empty Activity“**, Sprache **Kotlin**, **minSdk 29** (für S9; Compose verlangt mindestens API 21 [belegt]) | 10 min |
| 3 | **Erster Gradle-Build** (lädt Abhängigkeiten, erzeugt Caches); Google schreibt, Projektanlage und erster Build **können lange dauern** [belegt, Codelab] | 5–20 min |
| 4 | **Telefon vorbereiten:** Entwickleroptionen freischalten, **USB-Debugging** einschalten [belegt] | 5 min |
| 5 | **USB-Treiber (Windows):** für ein physisches Gerät **musst du unter Windows einen USB-Gerätetreiber installieren** (bei Samsung der **Samsung-USB-Treiber**) [belegt: Codelab; Samsung-Treiber-Detail **nicht belegt**] | 10 min |
| 6 | Kabel anschliessen, **Autorisierungsdialog am Telefon** bestätigen („Immer von diesem Computer zulassen“) [belegt] | 2 min |
| 7 | **Run** drücken → App wird gebaut und auf dem Telefon gestartet („Hello Android“) [belegt] | 5 min |
| **Summe** | **Erste lauffähige App auf dem S9** | **~1,5–3 Stunden** (Annahme) |

* **Drahtlos debuggen („Wireless debugging“, QR-/Pairing-Code)** verlangt **Android 11 oder neuer** [belegt] → **dein S9 (Android 10) braucht ein USB-Kabel**; ein neueres Gerät kann kabellos.
* **Fehlersuche (häufig):** Gerät nicht erkannt → Kabel neu stecken/Studio neu starten; Autorisierungsprobleme → „USB-Debugging-Autorisierungen widerrufen“ und neu verbinden [belegt].
* **Lernaufwand:** Eigentlich kein „Installationsproblem“, sondern der **Lernaufwand** (Kotlin, Compose, Coroutines, Android-Lebenszyklus, Berechtigungen). Google bietet **Codelabs** wie „Android Basics with Compose“ [belegt: Codelab-Seiten existieren]. Schätzung bis zum **ersten BLE-Prototyp**, wenn du Programmierer bist, aber neu in Android: **mehrere Tage bis 1–2 Wochen** [Annahme]. Bis zu einer **stabilen Dauerlösung** (Hintergrund, Wiederverbindung, Cast, Hue): **Wochen** [Annahme].

### 18.3 App auf das Gerät bringen (Deployment)
* **Entwicklung:** Run-Button in Android Studio → Build + Installation + Start [belegt].
* **Als Datei (APK) installieren:** `./gradlew assembleDebug` erzeugt eine **Debug-APK** (`…/build/outputs/apk/…-debug.apk`), die **bereits mit dem Debug-Schlüssel signiert** ist und direkt installiert werden kann; Installation per **`adb install -r app-debug.apk`** (`-r` = aktualisieren) oder Gradle-Install-Tasks [belegt, Android-Doku „Build from the command line“].
  Bei mehreren Geräten gezielt mit `adb -s <Seriennummer> install -r …` [belegt/Community].
* **Release-Build für den Dauerbetrieb:** braucht einen **eigenen Keystore (Signaturschlüssel)** (`assembleRelease`); **Schlüssel sicher aufbewahren**. Wechselst du zwischen Debug- und Release-Signatur, meldet Android `INSTALL_FAILED_UPDATE_INCOMPATIBLE` → vorher **deinstallieren** [Community].
  **Für den Eigenbedarf reicht die Debug-APK**; sie hat einen anderen Schlüssel als ein späterer Release [Annahme: für privaten Dauerbetrieb dennoch Release-Build mit eigenem Schlüssel sauberer].
* **Auf dem Gerät:** Beim Installieren einer APK ausserhalb des Play Store kann Android/Samsung **„Installation aus unbekannten Quellen“** bzw. **Play-Protect-Hinweise** verlangen [Annahme].
* **Play Store ist nicht nötig.** Veröffentlichung brächte Auflagen (Foreground-Service-Deklaration, Datenschutz) [belegt, siehe §6.5].
* **Updates:** Neue APK über dieselbe Signatur drüberinstallieren (kein Datenverlust, `-r`) [Annahme: übliches Verhalten].

### 18.4 Alternative Arbeitsweise (passt zu deiner OctaLedger-Praxis)
* **Android Studio** für SDK/Geräteverwaltung/Debugger **und** **Build per Kommandozeile** (`gradlew`), weil Google das ausdrücklich dokumentiert [belegt]. So könnten **Agenten wie Claude Code** Code schreiben und `gradlew test/assembleDebug` ausführen; das **Flashen aufs Gerät** (USB, Autorisierung) und **BLE-Tests am echten Würfel** bleiben **manuell** bei dir [Annahme].
* **Qualitäts-Gate analog zu OctaLedger:** Unit-Tests (JUnit), Lint (Android Lint, detekt, ktlint) vor jedem Commit [Annahme].
* **Hardware-Ehrlichkeit:** Gerätetests am S9 und an den Würfeln werden wie in OctaLedger **ausdrücklich als „gemessen“ oder „nur simuliert“** dokumentiert.

### 18.5 Vergleich mit der Pi-Variante
| Aspekt | Pi + Python | Android + Kotlin |
|---|---|---|
| Einrichtung | Pi OS flashen, SSH, `pip` | Android Studio (~8–10 GB), SDK, USB-Treiber |
| Erste Hello-World-Wirkung | Minuten | 1,5–3 h (Schätzung) |
| Code-Wiederverwendung aus OctaLedger | hoch (Python) | nur Konzepte/Tests |
| Lernaufwand | gering (du kennst Python) | **hoch** (Kotlin, Compose, Android-Lebenszyklus) |
| Debuggen am Gerät | SSH/Logs | Android Studio Debugger/Logcat (komfortabel) |
| Dauerbetriebsrisiken | gering | siehe §3 (Doze/Samsung) |

---

## 19. Aktualisierte Gesamtempfehlung (ersetzt §0/§10.1 bei Widersprüchen)

1. **Heim-Hub weiter Pi 3** (Dauerbetrieb), **Hue v2 (CLIP v2) direkt**.
2. **Android-App in Kotlin/Compose** als **Fernbedienung/Konfigurator** (M3) – geringes Risiko; **mobiler Hub** (M1/H) nur bei Bedarf auf **neuerem Gerät**.
3. **S9 für Entwicklung/Tests** (USB-Debugging, BLE-Spike), **nicht als Dauer-Hub**.
4. **Kein Python auf Android** (entfällt als Option, wie du sagst); **kein No-Code** (§6.3).
5. **Hue-Spike auf Android:** TLS-Vertrauen zur Bridge prüfen (§16 Punkt 2), Key im Keystore, Szenen-Recall testen.

### 19.1 Angepasster Android-Spike (ersetzt §10.2 Schritt 7)
| Schritt | Test | Erfolg |
|---|---|---|
| 7 (neu) | **Hue v2:** HTTPS-Request an die Bridge-IP (Systemtruststore oder Signify-CA), Application Key erzeugen (Taste), Szene aktivieren | Szene schaltet; **kein** Klartext-HTTP |
| 7b (neu) | SSE-Stream 10 min im Vordergrund-Service, dann Display aus | Ereignisse kommen weiter? (Doze-Verhalten notieren) |

### 19.2 Neue offene Fragen
* **Q9:** Hast du **Java- oder Kotlin-Erfahrung**? (entscheidet über den Lernaufwand; Empfehlung bleibt Kotlin)
* **Q10:** Reicht dir **USB-Debugging am S9**, oder willst du ein **neueres Gerät** (kabelloses Debuggen ab Android 11)?
* **Q11:** Soll die App den **Hue-Key über die Cloud (Remote-API)** nutzen, oder reicht **Tailscale/lokal**?

### 19.3 Zusätzliche Quellen (Nachtrag 1, Abruf 2026-11-23)
* Compose-Setup (Kotlin einzige Option, minSdk ≥ 21): https://developer.android.com/develop/ui/compose/setup
* Erste Android-App (Codelab): https://developer.android.com/training/basics/firstapp
* Gerät verbinden (Codelab): https://developer.android.com/codelabs/basic-android-kotlin-compose-connect-device
* Auf Hardware-Gerät ausführen (USB-Debugging, Wireless ab Android 11): https://developer.android.com/studio/run/device
* Android Studio installieren/Systemanforderungen: https://developer.android.com/studio/install
* Android-Studio-Releases: https://developer.android.com/studio/releases
* App per Kommandozeile bauen (`assembleDebug`, `adb install`): https://developer.android.com/build/building-cmdline
* `adb install`-Praxis: https://capgo.app/blog/adb-install-apk/
* Nordic Kotlin-BLE-Library: https://github.com/NordicSemiconductor/Kotlin-BLE-Library
* Nordic Android-BLE-Library (Java, in Ablösung): https://github.com/NordicSemiconductor/Android-BLE-Library
* Kable (Kotlin-BLE, Coroutines): https://github.com/juullabs/kable
* Kotlin vs. Java 2026: https://commandlinux.com/blog/kotlin-vs-java-in-2026-why-theres-no-longer-a-real-debate/ ,
  https://securityboulevard.com/2026/03/kotlin-vs-java-in-2026-what-smart-businesses-are-choosing-for-android-development/ ,
  https://blog.logrocket.com/kotlin-vs-java-android-development
* Hue-Bridge-Details: siehe Schwesterdokument, Nachtrag 2 §17.8 (u. a. Philips-Release-Notes: https://www.philips-hue.com/en-us/support/release-notes/bridge )

### 19.4 Nicht verifiziert (Ergänzung zu §14)
* Ob das **Signify-Zertifikat der Bridge** von Android-Standard-Truststore akzeptiert wird (und mit IP-Zugriff funktioniert).
* Ob Android Studio das **JDK mitbringt** und der **Samsung-USB-Treiber** zwingend nötig ist; **aktuelle Studio-Version**.
* Zeitschätzungen (Einrichtung 1,5–3 h; Lernaufwand Tage/Wochen) sind **Annahmen**, nicht gemessen.
* ktlint/detekt-Eignung, Ktor/OkHttp-SSE-Details, **Eignung der Nordic-/Kable-Bibliothek für den ZEI-Würfel** (nicht getestet).
* Dass der **Emulator kein echtes BLE** bietet (Annahme aus Vorwissen).
