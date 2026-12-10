# 📱 FocusDesk — Smart Office & Study Companion

**FocusDesk** este o aplicație mobilă Android concepută pentru optimizarea sesiunilor de lucru și studiu prin monitorizarea stării dispozitivului utilizând senzori hardware nativi (Proximitate și Lumină ambientală). Aplicația include autentificare securizată cu cod PIN, automatizează modul *Do Not Disturb* (DND), gestionează inteligent întreruperile și persistă istoricul activității într-o bază de date locală **SQLite** cu operații CRUD complete.

Proiect realizat pentru disciplina **Sisteme de Calcul Mobil / Sistem de Aplicații Mobile (SMA)**.

---

## ✨ Funcționalități Principale

- 🔐 **Autentificare Locală & Acces Rapid cu Cod PIN (`AuthActivity`):**
    - Creare cont local (nume utilizator, parolă și cod PIN din 4 cifre) salvat în baza de date SQLite.
    - Deblocare rapidă pe bază de cod PIN la redeschiderea aplicației, fără reintroducerea completă a credențialelor.
- ⏱️ **Mod Focus Face-Down (Senzor Proximitate — `MainActivity`):**
    - Sesizarea automată a așezării telefonului cu ecranul în jos pe birou.
    - Pornirea și gestionarea numărătorii inverse configurabile (implicit `00:10`, ajustabilă în minute și secunde).
    - Activarea automată a modului *Do Not Disturb* pe durata sesiunii active.
- ⚠️ **Pauză Inteligentă & Avertisment la Ridicare Prematură:**
    - Dacă utilizatorul ridică telefonul înainte ca timpul să se scurgă, cronometrul îngheață la secunda exactă.
    - Dispozitivul emite un pattern dublu de vibrație și o notificare de avertisment (*Warning*).
    - Sesiunea se reia exact de unde a rămas imediat ce telefonul este așezat din nou cu fața în jos.
- 💡 **Asistent Lumină Ambientală (Senzor Luxmetru):**
    - Monitorizarea continuă a intensității luminoase în spațiul de lucru (prag de `50 lux`).
    - Alertă tactilă și notificare de sistem în caz de lumină insuficientă pentru protejarea sănătății ochilor.
- 🔔 **Notificări & Alarme Personalizate:**
    - Selector nativ de tonuri (*Ringtone Picker*) pentru sunetul de finalizare.
    - Buton dedicat de oprire rapidă a alarmei la finalul sesiunii.
- 📊 **Statistici & Istoric Activitate — Operații CRUD (`StatsActivity`):**
    - **3 Indicatori Agregați:** Sesiuni finalizate, Timp total de focus acumulat și Numărul de ridicări/întreruperi.
    - **Jurnal de Activitate:** Lista cronologică a tuturor sesiunilor salvate în SQLite (`✅ Finalizată` sau `⚠️ Întreruptă`), marcate cu ora exactă și durata efectivă.
    - **Operații CRUD:** Inserare automată la finalizarea sesiunii, citire/filtrare în jurnal, actualizare și ștergere individuală sau resetare completă a istoricului.

---

## 🏗️ Arhitectură și Componente Software

Aplicația este structată pe **3 ecrane (`Activities`)** și utilizează o bază de date locală **SQLite** alături de **`SharedPreferences`** pentru starea sesiunii curente:

| Componentă | Tip | Descriere |
| :--- | :--- | :--- |
| **`AuthActivity`** | `AppCompatActivity` | Ecranul 1 (`LAUNCHER`): Gestionează crearea contului local, autentificarea și deblocarea rapidă cu cod PIN. |
| **`MainActivity`** | `AppCompatActivity` | Ecranul 2 (Principal): Gestionează senzorii hardware (`TYPE_PROXIMITY`, `TYPE_LIGHT`), cronometrul cu pauză, alertele sonore/tactile și starea DND. |
| **`StatsActivity`** | `AppCompatActivity` | Ecranul 3 (Statistici): Afișează indicatorii agregați și jurnalul cronologic al sesiunilor din SQLite (CRUD). |
| **`DatabaseHelper`** | `SQLiteOpenHelper` | Administrează baza de date SQLite (`users` și `sessions`) și metodele CRUD pentru utilizatori și sesiuni. |
| **`activity_auth.xml`** | Layout XML | Interfața ecranului de înregistrare, autentificare și tastatură/câmp PIN. |
| **`activity_main.xml`** | Layout XML | Interfața ecranului principal cu carduri pentru cronometru, asistent de lumină și navigare. |
| **`activity_stats.xml`** | Layout XML | Interfața ecranului de statistici cu 3 carduri de metrici și lista derulabilă de istoric. |

---

## 🛠️ Senzori Hardware & Servicii Sistem Utilizate

1. **`Sensor.TYPE_PROXIMITY`:**
    - Detectează prezența suprafeței biroului atunci când telefonul este întors cu ecranul în jos.
2. **`Sensor.TYPE_LIGHT`:**
    - Măsoară nivelul de iluminare ambientală în lucși (lx).
3. **`NotificationManager` & `NotificationChannel`:**
    - Gestionează notificările de tip `IMPORTANCE_HIGH` și comutarea filtrului de întreruperi (`INTERRUPTION_FILTER_PRIORITY`).
4. **`Vibrator` / `VibratorManager`:**
    - Feedback haptic diferențiat (vibrație simplă pentru finalizare/lumină slabă, vibrație dublă scurtă pentru avertisment ridicare).
5. **`RingtoneManager`:**
    - Permite selectarea și redarea tonurilor de sistem preferate de utilizator.

---

## 🔐 Permisiuni Android Declarate

```xml
<!-- Permisiune pentru gestionarea modului Do Not Disturb -->
<uses-permission android:name="android.permission.ACCESS_NOTIFICATION_POLICY" />
<!-- Permisiune pentru vibrații haptice -->
<uses-permission android:name="android.permission.VIBRATE" />
<!-- Permisiune pentru trimiterea notificărilor pe Android 13+ (API 33+) -->
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

---

## 🚀 Instalare și Rulare (Emulator & Telefon Fizic)

### Cerințe de Sistem
- **Android Studio:** Ladybug / Jellyfish (sau orice versiune recentă cu Android Gradle Plugin 8.0+).
- **Min SDK:** 24 (Android 7.0 Nougat).
- **Target SDK:** 34 / 35 (Android 14/15).
- **Limbaj:** Kotlin (JDK 17).

### Pași pentru Compilare și Instalare
1. Clonează repository-ul:
   ```bash
   git clone [https://github.com/UTILIZATORUL_TAU/FocusDesk.git](https://github.com/UTILIZATORUL_TAU/FocusDesk.git)
   ```
2. Deschide proiectul în **Android Studio** și așteaptă finalizarea sincronizării **Gradle** (*Gradle Sync*).
3. **Rulare pe Telefon Fizic (ex. Samsung Galaxy A22 5G):**
    - Activează **Opțiuni dezvoltator** (*Setări -> Despre telefon -> Informații software -> apasă de 7 ori pe Număr versiune*).
    - Activează **Remediere erori prin USB** (pentru cablu) sau **Remediere erori wireless** (pentru conectare prin Wi-Fi / `adb pair`).
    - Selectează telefonul în bara de sus din Android Studio și apasă **Run (`▶`)**.
    - *(Alternativ)* Generează fișierul instalabil din **`Build -> Build Bundle(s) / APK(s) -> Build APK(s)`** și transferă fișierul `app-debug.apk` pe telefon.

---

## 📸 Ghid de Testare (Emulator Virtual vs. Samsung Galaxy A22 5G)

1. **Testare Autentificare & Cod PIN (`AuthActivity`):**
    - La prima deschidere pe un dispozitiv nou, creează un cont local (ex. utilizator `student.focus`, parolă `Focus2026!`, PIN `2580`).
    - Închide complet aplicația din lista de aplicații recente și redeschide-o → aplicația detectează contul local și cere direct codul **PIN** din 4 cifre.
2. **Testare Mod Face-Down & Pauză (`Sensor.TYPE_PROXIMITY`):**
    - **Pe telefon fizic:** Așază telefonul cu ecranul în jos pe birou (sau acoperă partea superioară a ecranului cu palma) → cronometrul pornește și modul DND se activează. Ridică telefonul înainte de expirarea timpului → cronometrul îngheață, telefonul vibrează dublu și afișează notificarea de avertisment; la reașezarea cu fața în jos, numărătoarea continuă din același punct.
    - **Pe emulator:** În panoul *Extended Controls -> Virtual Sensors*, modifică glisorul **Proximity** de la `5.0` la `0.0` pentru a porni sesiunea și înapoi la `5.0` pentru a declanșa pauza.
3. **Testare Senzor Lumină (`Sensor.TYPE_LIGHT`):**
    - **Pe telefon fizic (Samsung Galaxy A22 5G):** Acest model utilizează un senzor virtual de lumină bazat pe camera frontală și compensarea luminozității ecranului. Acoperirea zonei superioare a ecranului (camera frontală) sau reducerea iluminării ambientale coboară valoarea sub `50 lux` și declanșează alerta de iluminare scăzută.
    - **Pe emulator:** Glisează **Light** sub `50 lux` în *Virtual Sensors*.
4. **Testare Statistici & Inspectare Bază de Date SQLite (`StatsActivity`):**
    - Apasă butonul **„📊 Statistici & Istoric”** din ecranul principal pentru a vizualiza indicatorii agregați și pentru a testa ștergerea sau resetarea înregistrărilor.
    - Pentru inspectarea live a tabelelor SQLite (`users`, `sessions`) de pe laptop, deschide în Android Studio tab-ul **`App Inspection -> Database Inspector`** în timp ce aplicația rulează pe dispozitiv.

---

## 🔮 Posibile Extinderi Viitoare

- **Ecran de Setări și Calibrare (`SettingsActivity`):** Configurarea personalizată a pragului în lucși (`lux`), a duratelor implicite Pomodoro și a preferințelor de vibrație.
- **Profil Utilizator și Obiective Zilnice (`ProfileActivity`):** Schimbarea codului PIN, actualizarea parolei, ștergerea contului și urmărirea unui obiectiv zilnic de minute de focus.
- **Ghid Interactiv la Prima Utilizare (`OnboardingActivity`):** Carusel explicativ (`ViewPager2`) pentru calibrarea senzorilor și acordarea rapidă a permisiunilor de sistem.