# Ομάδα 12 — Εργαλείο Ασφάλειας Προσωπικών Δεδομένων

Ομαδική εργασία στο μάθημα **Μηχανική Λογισμικού** (ΔΙΠΑΕ, 2026-27).

Desktop εφαρμογή σε Java για κρυπτογράφηση κειμένου, αρχείων και PDF, προστατευμένο χώρο αρχείων (Secure Vault),
ψηφιακές υπογραφές, στεγανογραφία και ένα εργαστήριο κρυπτογραφίας. Όλη η επεξεργασία γίνεται τοπικά, χωρίς
σύνδεση στο διαδίκτυο και χωρίς βάση δεδομένων.

## Ομάδα

| Μέλος | Ρόλος | GitHub |
|---|---|---|
| Νίκος Πετράκης | Project Manager & Ποιότητα | @petros137 |
| Απόστολος Δαγκλής | Αναλυτής Απαιτήσεων & Ελεγκτής | @Daglisapo |
| Λεωνίδας Δημητριάδης | Σχεδιαστής | @LeonidasDimitriadis |
| Ηλίας Γαβριηλίδης | Προγραμματιστής | @iliasgavr |

## Παραδοτέα

| Παραδοτέο | Τεκμήρια | Πού βρίσκονται |
|---|---|---|
| **Π1** | 1.1 Περιγραφή συστήματος · 1.2 Gantt · 1.3 Απαιτήσεις & UC · 1.4 Διάγραμμα UC · 1.5 Προδιαγραφές UC | [`docs/P1`](docs/P1), [`Paradoteo1.pdf`](docs/P1/Paradoteo1.pdf) |
| **Π2** | 2.1 Διάγραμμα κλάσεων · 2.2 Διαγράμματα ακολουθίας · 2.3 Υλοποίηση · 2.4 Έλεγχος · 2.5 Ποιότητα · 2.6 Screenshots · 2.7 Video | [`docs/P2`](docs/P2), [`app`](app), [`Paradoteo2.pdf`](docs/P2/Paradoteo2.pdf) |

Οι αποφάσεις της ομάδας καταγράφονται στο [`docs/decisions.md`](docs/decisions.md) και τα εβδομαδιαία
σημειώματα στο [`docs/meetings`](docs/meetings).

## Πώς τρέχει

Απαιτήσεις: JDK 17 ή νεότερο, Maven 3.8+ (ή IntelliJ IDEA).

```bash
cd app
mvn clean test      # 93 JUnit tests
mvn javafx:run      # εκκίνηση της εφαρμογής
```

Στα Windows ο φάκελος του project πρέπει να έχει μόνο λατινικούς χαρακτήρες (π.χ. `C:\dev\omada12-crypto`), αλλιώς το
`mvn javafx:run` μπορεί να μην ξεκινήσει.

## Πώς συνεργαζόμαστε

Κάθε αλλαγή γίνεται σε δικό της branch και μπαίνει στο `main` μόνο με Pull Request και έγκριση.
Λεπτομέρειες στο [CONTRIBUTING.md](CONTRIBUTING.md).

## Παραδοτέο 2

Το τελικό έγγραφο είναι το [`docs/P2/Paradoteo2.pdf`](docs/P2/Paradoteo2.pdf). Η πηγή του είναι το
[`docs/P2/Paradoteo2.html`](docs/P2/Paradoteo2.html) και ξαναφτιάχνεται με `node docs/P2/build-paradoteo2.js` (Microsoft Edge).

- **2.1, 2.2:** [`docs/P2/2.1-class-diagram`](docs/P2/2.1-class-diagram), [`docs/P2/2.2-sequence`](docs/P2/2.2-sequence)
- **2.3:** [`app`](app), 122 κλάσεις, και οι 58 λειτουργίες του 1.3
- **2.4:** [`docs/P2/2.4-test-cases.md`](docs/P2/2.4-test-cases.md): 93 JUnit πράσινα, 63 TC (61 Pass, 2 μερικά, 0 Fail)
- **2.5:** [`docs/P2/2.5-metrics/telikes-metrikes.md`](docs/P2/2.5-metrics/telikes-metrikes.md), με το MetricsCalculator του μαθήματος
- **2.6:** [`docs/P2/2.6-screenshots`](docs/P2/2.6-screenshots), 26 εικόνες από την εφαρμογή
- **2.7 Video:** https://youtu.be/0usKmNoNjis (3:18)
