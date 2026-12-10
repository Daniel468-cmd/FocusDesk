# FocusDesk — Aplicație Android pentru Monitorizarea Sesiunilor de Concentrare

**FocusDesk** este o aplicație mobilă Android dezvoltată pentru gestionarea timpului de lucru și eliminarea distragerilor, combinând senzorii hardware ai dispozitivului cu persistența locală a datelor în SQLite.

---

## Funcționalități Principale

1. **Autentificare și Acces Rapid cu Cod PIN (`AuthActivity`)**
    * Înregistrare și autentificare locală cu nume de utilizator, parolă și cod PIN din 4 cifre.
    * Deblocare rapidă pe bază de PIN la redeschiderea aplicației (stare salvată local prin `SharedPreferences` și SQLite).
2. **Sesiuni Inteligente de Focus cu Senzori Hardware (`MainActivity`)**
    * **Senzor de proximitate (`Sensor.TYPE_PROXIMITY`):** Detectează automat momentul în care telefonul este așezat cu ecranul în jos pe birou pentru a porni/menține sesiunea de concentrare fără distrageri vizuale.
    * **Senzor de lumină ambientală (`Sensor.TYPE_LIGHT`):** Monitorizează în timp real nivelul de iluminare din încăpere (măsurat în lucși — $\text{lx}$) și avertizează utilizatorul în condiții de iluminare scăzută pentru a preveni oboseala oculară.
    * **Actuatoare și Notificări:** Feedback haptic prin vibrații (`Vibrator`) și notificări de sistem la finalizarea sau întreruperea sesiunilor.
3. **Statistici și Istoric Sesiuni — Operații CRUD (`StatsActivity`)**
    * Vizualizarea istoricului complet al sesiunilor salvate în baza de date SQLite.
    * Filtrarea, actualizarea și ștergerea sesiunilor individuale, alături de calculul timpului total de concentrare.

---

## Arhitectură și Tehnologii Utilizate

* **Limbaj & Platformă:** Kotlin / Java, Android SDK
* **Arhitectură UI (3 Ecrane):**
    * `AuthActivity` — Punctul de intrare (`LAUNCHER`), gestionare cont și autentificare rapidă cu PIN.
    * `MainActivity` — Cronometru de focus, citire senzori în timp real (`SensorManager` / `SensorEventListener`) și salvare sesiuni.
    * `StatsActivity` — Afișare statistici agregate și administrare istoric (CRUD).
* **Persistență Date:**
    * **SQLite (`SQLiteOpenHelper`):** Două tabele relaționale (`users` și `sessions`) stocate local pe dispozitiv.
    * **SharedPreferences:** Reținerea sesiunii active și a preferințelor utilizatorului.
* **Dispozitiv de Testare:** Testat și validat atât pe Android Virtual Device (Emulator), cât și pe dispozitiv fizic **Samsung Galaxy A22 5G** (One UI).

---

## Structura Proiectului

```text
FocusDesk/
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── java/com/example/focusdesk/
│   │       │   ├── AuthActivity.kt          # Autentificare, înregistrare și verificare PIN
│   │       │   ├── MainActivity.kt          # Logica sesiunilor de focus și gestionarea senzorilor
│   │       │   ├── StatsActivity.kt         # Statistici și operații CRUD pe istoricul sesiunilor
│   │       │   └── DatabaseHelper.kt        # Gestionarea bazei de date SQLite (users & sessions)
│   │       ├── res/
│   │       │   ├── layout/                  # Interfețele XML ale celor 3 activități
│   │       │   └── values/                  # Culori, stiluri și resurse text
│   │       └── AndroidManifest.xml          # Permisiuni (VIBRATE, POST_NOTIFICATIONS) și declarare activități
│   └── build.gradle.kts                     # Configurare dependențe și versiuni SDK
└── README.md                                # Documentația proiectului