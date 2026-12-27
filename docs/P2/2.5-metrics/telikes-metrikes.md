# 2.5 — Τελική μέτρηση με το MetricsCalculator (26/12/2026)

**Ομάδα 12 · Μηχανική Λογισμικού 2026–27**

## Πώς έγινε η μέτρηση

| Στοιχείο | Τιμή |
|---|---|
| Ημερομηνία | 26/12/2026 |
| Κώδικας | `main` + PR #26 (στεγανογραφία) + `feat/lab-general`, commit `6119141` (branch `test/stego-lab-tc05`) |
| Εργαλείο | `MetricsCalculator.jar` του μαθήματος, SHA-256 `731717a72313984392a446351a90c1032bdb9217993a87f2135ffcfeb4fd268b` |
| Java | JDK 17 |
| Είσοδος | `app/src/main` χωρίς τα tests και χωρίς το πακέτο `tools` (βλ. παρακάτω), αντιγραμμένο σε `C:\ml-tools\omada12-crypto\src\main` (διαδρομή ASCII) |
| Εντολή | `java -jar MetricsCalculator.jar C:/ml-tools/omada12-crypto C:/ml-tools/omada12-final.csv` |
| Αποτέλεσμα | [`telikes-metrikes.csv`](telikes-metrikes.csv): 122 κλάσεις, διαχωριστικό `;` |

Το εργαλείο τυπώνει στην κονσόλα ένα stack trace στον υπολογισμό του MFA (`ClassVisitor.calculateMFA`), αλλά
ολοκληρώνει και γράφει γραμμή για κάθε κλάση. Δύο διαδοχικές εκτελέσεις έδωσαν πανομοιότυπο CSV.

**Γιατί χωρίς το `tools`.** Το πακέτο `tools` (ScreenshotTool, UiRobot, DemoData, ManualTestRunner) είναι εργαλεία
ανάπτυξης για τα screenshots του 2.6 και την εκτέλεση των χειροκίνητων TC του 2.4, όχι λειτουργίες της εφαρμογής.
Η μέτρηση με αυτά είναι στο [`telikes-metrikes-me-tools.csv`](telikes-metrikes-me-tools.csv) (126 κλάσεις). Εκεί ο
`ManualTestRunner` έχει WMC 42 και CBO 22 και ο `UiRobot` WMC 18. Είναι αναμενόμενο για ένα σενάριο ελέγχου που
αγγίζει όλη τη διεπαφή, και δεν αφορά τον κώδικα που παραδίδεται στον χρήστη.

## Σύνοψη (κώδικας εφαρμογής, 122 κλάσεις)

| Μετρική | Μέσος όρος | Μέγιστο | Κλάση με το μέγιστο |
|---|---|---|---|
| WMC | 4,51 | 19 | `model/vault/Vault` |
| DIT | 0,11 | 2 | |
| NOCC | 0,04 | 3 | |
| CBO | 3,75 | 14 | `controller/vault/VaultController` |
| RFC | 21,98 | 90 | `model/vault/Vault` |
| LCOM | 12,72 | 171 | `model/vault/Vault` |
| SIZE1 (γραμμές κώδικα) | 27,13 | 114 | `controller/stego/StegoHideController`· σύνολο 3.310 |
| SIZE2 (ιδιότητες + μέθοδοι) | 9,03 | 34 | |
| FanIn | 3,75 | 42 | `model/cipher/CryptoException` |

Ανά πακέτο: `model` 77 κλάσεις (ΣWMC 347), `view` 23 (85), `controller` 19 (114), ρίζα 3 (4).

## Ερμηνεία

- **Πολυπλοκότητα (WMC).** Μόνο μία κλάση ξεπερνά το προτεινόμενο όριο `WMC ≤ 15`: η `Vault` (19). Συγκεντρώνει
  προσθήκη, αφαίρεση, μετονομασία, ετικέτες, εξαγωγή και αλλαγή κύριου κωδικού του θησαυροφυλακίου. Είναι το πρώτο
  σημείο για αναδιάρθρωση, για παράδειγμα με μεταφορά της διαχείρισης ετικετών σε δική της κλάση.
- **Σύζευξη (CBO).** Καμία κλάση δεν ξεπερνά το `CBO ≤ 14`. Τη μεγαλύτερη σύζευξη έχουν οι controllers
  (`VaultController` 14, `VaultEntryActions` και `VerifyController` 13). Είναι αναμενόμενο σε MVC, αφού ο controller
  συνδέει view και model. Το model μένει χαμηλά.
- **Συνοχή (LCOM).** Υψηλό LCOM έχουν η `Vault` (171) και κλάσεις που συγκεντρώνουν ρυθμίσεις ή υπηρεσίες
  (`AppContext` 78, `Settings` και `StegoService` 66). Στις `Settings` και `AppContext` είναι σχεδιαστική επιλογή (πολλά
  ανεξάρτητα getters/setters), ενώ στη `Vault` συμφωνεί με το εύρημα του WMC.
- **Κληρονομικότητα (DIT, NOCC).** Σχεδόν μηδενική: η σχεδίαση στηρίζεται σε σύνθεση και interfaces
  (`TextCipher`, `BenchmarkAlgorithm`), όχι σε βαθιές ιεραρχίες.
- **FanIn.** Η `CryptoException` (42) και οι `AppContext`, `I18n`, `Feedback` χρησιμοποιούνται παντού, όπως αναμένεται
  για κοινή υποδομή μηνυμάτων και σφαλμάτων.

## Κλάσεις με μηδενικές τιμές (περιορισμός εργαλείου)

Οι `App` (κληρονομεί από `javafx.application.Application`), `Screen`, `AppModule`, `PayloadKind` και `PreviewKind`
(enums) βγαίνουν με μηδενικές τιμές. Το εργαλείο δεν μετρά enums ούτε κλάσεις που επεκτείνουν κλάση της JavaFX.
Γι' αυτό η εκκίνηση έχει μεταφερθεί από την `App` στην `AppStartup`, που μετριέται κανονικά.

## Οι 11 μετρικές του μαθήματος

Το εργαλείο δεν βγάζει απευθείας CC, CF και FO. Το CF υπολογίστηκε από το CBO με τον τύπο του ορισμού. Το FO είναι
εκτίμηση από τον πηγαίο κώδικα: για κάθε κλάση, πόσες άλλες κλάσεις του έργου αναφέρει, χωρίς imports και σχόλια.

| Μετρική μαθήματος | Από πού | Τιμή | Μέγιστο |
|---|---|---|---|
| LoC | ΣSIZE1 | 3.310 (27,1 ανά κλάση) | 114 `StegoHideController` |
| NOC | γραμμές CSV | 122 | — |
| CC | WMC* (μέση πολυπλοκότητα μεθόδων) | 1,40 (διάμεσος 1,2) | 3,67 `AppStartup` |
| WMPC1 | WMC | 4,51 | 19 `Vault` |
| DIT | DIT | 0,11 | 2 |
| NOCC | NOCC | 0,04 | 3 `JceBenchmarkAlgorithm` |
| CF | ΣCBO / (n·(n−1)) | 0,031 | — |
| CBO | CBO | 3,75 | 14 `VaultController` |
| FO | εκτίμηση από τον κώδικα | 3,20 | 15 `AppContext` |
| FI | FanIn | 3,75 | 42 `CryptoException` |
| LOCOM1 | LCOM | 12,72 | 171 `Vault` |
