# Ιχνηλασιμότητα: απαίτηση → UC → οθόνη → κλάση → test

Ομάδα 12 · Υπεύθυνος: Απόστολος Δαγκλής (Αναλυτής & Ελεγκτής) · ενημέρωση 26/12/2026

Κάθε λειτουργική απαίτηση του [1.3](P1/1.3-apaitiseis.md) φαίνεται εδώ μέχρι το test που την ελέγχει.
Η στήλη «Οθόνη» ακολουθεί το [`othones-UI.md`](P1/othones-UI.md) (UI-xx και καρτέλα).

**Κατάσταση στήλης «Κλάση» και «Test».** Στις 2/11 το `app/` δεν έχει ακόμη κώδικα (ούτε `pom.xml`). Γι' αυτό
όλες οι κλάσεις και τα tests είναι **προγραμματίζεται**· σε παρένθεση η κλάση/το test της βάσης (reference-app,
README §8) που είναι η πρόταση. Όταν ο Ηλίας ανεβάσει μια κλάση, το «προγραμματίζεται» αντικαθίσταται με το
πραγματικό όνομα, και το ίδιο όταν μπει το test στο `app/src/test/`.

**Ενημέρωση 16/11 (Ε6).** Στο `main` υπάρχουν πλέον τα πακέτα `model/cipher`, `model/crypto`, `model/io`, `model/key`
του Ηλία και τα tests CipherTest, AesCipherTest, CipherFactoryTest, KeyDerivationTest, KeyManagerTest,
BundleConsistencyTest και OfficialTestCasesTest (μόνο TC-01). Οι γραμμές ENC-01/02/03/08, APP-04, NFR-01/02/09/11
έχουν τα πραγματικά ονόματα· οι υπόλοιπες μένουν «προγραμματίζεται».

**Έλεγχος 23/11 (Ε7).** Από τις 16/11 δεν έχει μπει νέα κλάση στο `app/src/main/java/` (λείπουν ακόμη τα
`model/file`, `model/vault`, `model/password`, `model/history`, `model/settings`). Γι' αυτό οι γραμμές VLT-01…VLT-14
και οι υπόλοιπες μένουν «προγραμματίζεται»· τα tests του θησαυροφυλακίου και το TC-03 μπαίνουν μόλις ανέβει ο κώδικας.

**Έλεγχος 30/11 (Ε8).** Με το PR #13 του Ηλία (24/11) μπήκαν τα `model/history`, `model/settings`, το `view/`
(Navigator, Screen, I18n, ThemeManager, Dialogs, Feedback, ExitGuard, Views, TaskRunner, ActionRunner, FileDialogs),
οι HomeController, TextCryptoController και τα `model/io` (AtomicFileWriter, ProgressListener). Μπήκαν και τα tests
HistoryServiceTest, SettingsRepositoryTest και οι έλεγχοι Screen/AppModule στο BundleConsistencyTest. Λείπουν ακόμη
τα `model/file`, `model/vault`, `model/password`, `model/signature`, `model/stego`, `model/analysis`, `model/lab`:
οι γραμμές τους μένουν «προγραμματίζεται».

**Έλεγχος 7/12 (Ε9).** Με τα PR #18 και #19 του Ηλία (3/12) μπήκαν τα `model/file`, `model/vault`, `model/password`
και οι FileCryptoController, PdfController, VaultController, VaultListController, VaultEntryActions (και στο `view/`
DropZone, FileSelection, ChoiceFilter, StrengthIndicator, ChangePasswordDialog, PreviewWindow, AutoLockMonitor). Μπήκαν
τα tests FileCryptoServiceTest, BatchEncryptorTest, PdfLockerTest, VaultTest, VaultManagerTest, VaultTimingTest,
VaultFilterTest, PasswordTest, τα TC-02/TC-03 στο OfficialTestCasesTest και ο έλεγχος CrackTime στο
BundleConsistencyTest. Λείπουν ακόμη τα `model/signature`, `model/stego`, `model/analysis`, `model/lab` και το
TutorialDialog: οι γραμμές SIG, STG, LAB-01…06/09 και APP-11/12 μένουν «προγραμματίζεται».

**Έλεγχος 14/12 (Ε10).** Με το PR #23 του Ηλία (13/12) μπήκε το `model/signature` (SignatureAlgorithm, PrivateKeyStore,
PublicKeyPem, FileSigner, SignatureRecord, SignatureFileCodec, SignatureVerifier, VerificationResult, FileHasher) και οι
SigKeysController, SignController, VerifyController, HashController. Μπήκαν το SignatureTest (TC-38…TC-42) και το TC-04
στο OfficialTestCasesTest: οι γραμμές SIG-01…SIG-06 έχουν πλέον πραγματικά ονόματα. Μετά το code freeze (13/12)
**λείπουν ακόμη** στο `main` τα `model/stego`, `model/analysis`, `model/lab`, οι controllers των UI-06/UI-07/UI-08 και
το TutorialDialog: οι γραμμές STG-01…06, LAB-01…06/09 και APP-11/12 μένουν «προγραμματίζεται».

**Έλεγχος 26/12.** Με το PR #26 του Ηλία μπήκε το `model/stego` και οι StegoHideController και StegoRevealController.
Με το `feat/lab-general` μπήκαν τα `model/lab`, `model/analysis`, οι BenchmarkController, CaesarLabController,
PasswordLabController, StepperController, SettingsController, HistoryController και το TutorialDialog. Μπήκαν τα tests
StegoServiceTest, BenchmarkTest, AnalysisTest και το TC-05 στο OfficialTestCasesTest. Δεν μένει πια καμία γραμμή
«προγραμματίζεται»: κάθε απαίτηση έχει πραγματική κλάση και test ή χειροκίνητο έλεγχο με screenshot
([2.4 § 5](P2/2.4-test-cases.md), [2.6](P2/2.6-screenshots/)). Τελική εκτέλεση: 93 JUnit πράσινα, 63 TC χωρίς αποτυχία.

«χειροκίνητα» = λειτουργία καθαρά διεπαφής· ελέγχεται με το χέρι ή με screenshot (2.6).


## Α. Κρυπτογράφηση (ENC)

| ID | Προτ. | UC | Οθόνη | Κλάση | Test |
|---|---|---|---|---|---|
| ENC-01 | M | UC-01 | UI-02 Κείμενο | TextCipher, CipherFactory, CaesarCipher, VigenereCipher, AesCipher, AesKeyCipher, TextCryptoController | CipherTest, AesCipherTest, CipherFactoryTest, OfficialTestCasesTest (TC-01) |
| ENC-02 | M | UC-02 | UI-02 Κείμενο | ίδιες με ENC-01 και Base64Text, TextCryptoController | CipherTest, AesCipherTest |
| ENC-03 | M | UC-01 | UI-02 Κείμενο | KeyDerivation, PasswordBox, AesCipher | KeyDerivationTest, AesCipherTest |
| ENC-04 | M | UC-03 | UI-02 Αρχεία | FileCryptoService, EncFileHeader, StreamCipherPump, FileCryptoController | FileCryptoServiceTest (TC-16) |
| ENC-05 | M | UC-04 | UI-02 Αρχεία | FileCryptoService, AtomicFileWriter | FileCryptoServiceTest (TC-18, TC-19), OfficialTestCasesTest (TC-02) |
| ENC-06 | S | UC-03 | UI-02 Αρχεία | DropZone, FileSelection, FileDialogs | χειροκίνητα / screenshot (2.6) |
| ENC-07 | S | UC-05 | UI-02 PDF | PdfLocker, PdfController | PdfLockerTest (TC-22, TC-23) |
| ENC-08 | S | UC-06 | UI-02 Κείμενο | KeyManager, AesKeyCipher | KeyManagerTest, CipherTest |
| ENC-09 | S | UC-01 | UI-02 Κείμενο | Views, TextCryptoController | χειροκίνητα |
| ENC-10 | S | UC-03 | UI-02 Αρχεία | ProgressListener, StreamCipherPump, TaskRunner, ActionRunner | FileCryptoServiceTest (TC-16, TC-17) |
| ENC-11 | C | UC-03 | UI-02 Αρχεία | BatchEncryptor, BatchReport | BatchEncryptorTest (TC-21) |

## Β. Secure Vault (VLT)

| ID | Προτ. | UC | Οθόνη | Κλάση | Test |
|---|---|---|---|---|---|
| VLT-01 | M | UC-07 | UI-03 | VaultManager, VaultStore, PasswordStrengthMeter, StrengthIndicator, VaultListController | VaultManagerTest (TC-27, TC-28) |
| VLT-02 | M | UC-08 | UI-03 | VaultManager, VaultStore | VaultTest (TC-29, TC-30), OfficialTestCasesTest (TC-03) |
| VLT-03 | M | UC-09 | UI-04 | Vault, VaultCodec, VaultStore, DropZone | VaultTest (TC-29) |
| VLT-04 | M | UC-10 | UI-04 | VaultEntry, VaultController | VaultTest (TC-29) |
| VLT-05 | M | UC-10 | UI-04 | VaultFilter, ChoiceFilter | VaultFilterTest (TC-31) |
| VLT-06 | M | UC-11 | UI-04 | Vault, VaultEntryActions | VaultTest (TC-32) |
| VLT-07 | M | UC-13 | UI-04 | Vault, VaultSession, VaultController | VaultTest (TC-29) |
| VLT-08 | S | UC-13 | UI-04; UI-08 Ρυθμίσεις | InactivityTimer, VaultSession, AutoLockMonitor, ExitGuard, AppStartup | VaultTimingTest (TC-34) |
| VLT-09 | S | UC-12 | UI-04 | Vault, VaultEntryActions, Dialogs | VaultTest (TC-33) |
| VLT-10 | S | UC-14 | UI-04 | Vault, ChangePasswordDialog | VaultTest (TC-35) |
| VLT-11 | S | UC-15 | UI-03 | VaultManager, VaultInfo, VaultListController | VaultManagerTest (TC-36) |
| VLT-12 | S | UC-08 | UI-03 | LoginThrottle, VaultManager | VaultManagerTest, VaultTimingTest (TC-37), OfficialTestCasesTest (TC-03) |
| VLT-13 | C | UC-09 | UI-04 | VaultEntry, Vault, VaultFilter | VaultTest (TC-33), VaultFilterTest (TC-31) |
| VLT-14 | C | UC-10 | UI-04 | Vault, PreviewKind, PreviewWindow | VaultTest, VaultFilterTest (TC-32) |

## Γ. Ψηφιακή υπογραφή (SIG)

| ID | Προτ. | UC | Οθόνη | Κλάση | Test |
|---|---|---|---|---|---|
| SIG-01 | M | UC-16 | UI-05 Κλειδιά | SignatureAlgorithm, PrivateKeyStore, SigKeysController | SignatureTest (TC-38) |
| SIG-02 | M | UC-17 | UI-05 Υπογραφή | FileSigner, SignatureRecord, SignatureFileCodec, SignController | SignatureTest (TC-40), OfficialTestCasesTest (TC-04) |
| SIG-03 | M | UC-18 | UI-05 Επαλήθευση | SignatureVerifier, VerificationResult, VerifyController | SignatureTest (TC-40, TC-41), OfficialTestCasesTest (TC-04) |
| SIG-04 | S | UC-16 | UI-05 Κλειδιά | PublicKeyPem | SignatureTest (TC-39) |
| SIG-05 | S | UC-19 | UI-05 Αποτύπωμα SHA-256 | FileHasher, Hex, HashController | SignatureTest (TC-42) |
| SIG-06 | C | UC-18 | UI-05 Κλειδιά; UI-05 Επαλήθευση | SignatureRecord, SignatureAlgorithm, VerifyController | SignatureTest (TC-40), OfficialTestCasesTest (TC-04) |

## Δ. Στεγανογραφία (STG)

| ID | Προτ. | UC | Οθόνη | Κλάση | Test |
|---|---|---|---|---|---|
| STG-01 | M | UC-20 | UI-06 Απόκρυψη | StegoService, LsbCodec, StegoFrame | StegoServiceTest, OfficialTestCasesTest |
| STG-02 | M | UC-21 | UI-06 Ανάκτηση | StegoService, RevealedPayload, StegoRevealController | OfficialTestCasesTest (TC-05), StegoServiceTest |
| STG-03 | S | UC-20 | UI-06 Απόκρυψη | PasswordBox, PayloadKind | StegoServiceTest |
| STG-04 | S | UC-20 | UI-06 Απόκρυψη | StegoService, LsbCodec, StegoHideController | StegoServiceTest |
| STG-05 | C | UC-20 | UI-06 Απόκρυψη | StegoHideController, ImageView | χειροκίνητα / screenshot (2.6) |
| STG-06 | C | UC-20 | UI-06 Απόκρυψη; UI-06 Ανάκτηση | HiddenFile, StegoService | StegoServiceTest |

## Ε. Εργαστήριο κρυπτογραφίας (LAB)

| ID | Προτ. | UC | Οθόνη | Κλάση | Test |
|---|---|---|---|---|---|
| LAB-01 | M | UC-22 | UI-07 Σύγκριση αλγορίθμων | BenchmarkAlgorithm, JceBenchmarkAlgorithm, AesGcmBenchmark, AesCbcBenchmark, ChaCha20Benchmark, BenchmarkCatalog, BenchmarkRunner | BenchmarkTest |
| LAB-02 | S | UC-22 | UI-07 Σύγκριση αλγορίθμων | BenchmarkRunner | BenchmarkTest |
| LAB-03 | S | UC-22 | UI-07 Σύγκριση αλγορίθμων | BenchmarkController, BarChart | χειροκίνητα / screenshot (2.6) |
| LAB-04 | C | UC-22 | UI-07 Σύγκριση αλγορίθμων | BenchmarkCsv | BenchmarkTest |
| LAB-05 | M | UC-23 | UI-07 Κρυπτανάλυση Caesar | BruteForceAnalyzer, Candidate, CaesarLabController | AnalysisTest |
| LAB-06 | C | UC-23 | UI-07 Κρυπτανάλυση Caesar | FrequencyAnalyzer, CaesarLabController | AnalysisTest |
| LAB-07 | S | UC-24 | UI-07 Κωδικοί | PasswordStrengthMeter, PasswordStrength, CrackTime · PasswordLabController | PasswordTest (TC-52), BundleConsistencyTest (κλειδιά CrackTime) |
| LAB-08 | S | UC-24 | UI-07 Κωδικοί | PasswordGenerator, PasswordPolicy · PasswordLabController | PasswordTest (TC-52) |
| LAB-09 | C | UC-23 | UI-07 Βήμα-βήμα | CipherStepper, CipherStep, StepperController | AnalysisTest |

## ΣΤ. Γενικές λειτουργίες (APP)

| ID | Προτ. | UC | Οθόνη | Κλάση | Test |
|---|---|---|---|---|---|
| APP-01 | M | όλες | UI-01 | HomeController, Screen, AppModule | BundleConsistencyTest (κλειδιά Screen/AppModule) + χειροκίνητα / screenshot (2.6) |
| APP-02 | M | όλες | όλες | Navigator | χειροκίνητα |
| APP-03 | M | όλες (και UC-13) | όλες | ExitGuard, AppStartup, VaultSession | VaultTimingTest + χειροκίνητα (TC-60) |
| APP-04 | M | όλες | όλες | CryptoException, I18n, Feedback | BundleConsistencyTest |
| APP-05 | M | όλες (π.χ. UC-12, UC-15) | όλες | Dialogs | χειροκίνητα |
| APP-06 | S | UC-25 | UI-08 Ρυθμίσεις | I18n · SettingsController | BundleConsistencyTest |
| APP-07 | S | UC-25 | UI-08 Ρυθμίσεις | ThemeManager | SettingsRepositoryTest + screenshot (2.6) |
| APP-08 | S | UC-25 | UI-08 Ρυθμίσεις | SettingsRepository, Settings | SettingsRepositoryTest |
| APP-09 | S | UC-26 | UI-08 Ιστορικό | HistoryService, HistoryRepository, HistoryEntry | HistoryServiceTest |
| APP-10 | S | UC-26 | UI-08 Ρυθμίσεις; UI-08 Ιστορικό | HistoryFilter, HistoryService · HistoryController | HistoryServiceTest |
| APP-11 | S | UC-27 | όλες (κουμπί «?») | Navigator, Dialogs | TC-61 (2.4, με την εφαρμογή ανοιχτή) |
| APP-12 | S | UC-27 | UI-08 Ρυθμίσεις | TutorialDialog, AppStartup | TC-61 (2.4, με την εφαρμογή ανοιχτή) + χειροκίνητα |

## Μη λειτουργικές απαιτήσεις

| ID | Κατηγορία | Πώς ελέγχεται (1.3) | Test |
|---|---|---|---|
| NFR-01 | Ασφάλεια | Κλειδί 32 bytes, IV 12 bytes· το ίδιο κείμενο με τον ίδιο κωδικό δίνει διαφορετικό κρυπτοκείμενο σε 2 εκτελέσεις | AesCipherTest, KeyDerivationTest |
| NFR-02 | Ασφάλεια | Επαναλήψεις = 600.000, salt = 16 bytes, νέο salt σε κάθε κρυπτογράφηση | KeyDerivationTest |
| NFR-03 | Ασφάλεια | Το αρχείο ιστορικού έχει μόνο 5 πεδία (ημερομηνία, ενότητα, ενέργεια, όνομα αρχείου, αποτέλεσμα)· 0 εμφανίσεις του κωδικού στα αρχεία της εφαρμογής | HistoryServiceTest |
| NFR-04 | Ασφάλεια | Δεν υπάρχει λειτουργία ανάκτησης· η προειδοποίηση εμφανίζεται 1 φορά σε κάθε δημιουργία | χειροκίνητα / screenshot (2.6) |
| NFR-05 | Αξιοπιστία | Μετά από αποτυχία ή ακύρωση: αρχικό αρχείο ίδιο byte-προς-byte, 0 αρχεία εξόδου | FileCryptoServiceTest (TC-17, TC-18), OfficialTestCasesTest (TC-02) |
| NFR-06 | Απόδοση | Χρονομέτρηση: < 1 s για 10.000 χαρακτήρες, < 5 s για 50 MB | AesCipherTest (TC-13), FileCryptoServiceTest (TC-20) |
| NFR-07 | Ευχρηστία | Μέτρηση κλικ για κάθε UC με λειτουργίες M: ≤ 3 | χειροκίνητα |
| NFR-08 | Ευχρηστία | Αποθήκευση ως «.jpg» δίνει αρχείο .png· είσοδος JPEG δείχνει προειδοποίηση | StegoServiceTest |
| NFR-09 | Διεθνοποίηση | Τα δύο αρχεία πόρων έχουν ακριβώς τα ίδια κλειδιά· 0 κλειδιά που λείπουν | BundleConsistencyTest |
| NFR-10 | Φορητότητα | Εκκίνηση και `mvn test` επιτυχή με Java 17 (σε τουλάχιστον Windows και Linux) | `mvn clean test` |
| NFR-11 | Συντηρησιμότητα | Προσθήκη αλγορίθμου = 1 νέα κλάση + 1 γραμμή στη Factory, 0 αλλαγές σε controllers/FXML | CipherFactoryTest |
| NFR-12 | Ιδιωτικότητα | Όλες οι λειτουργίες δουλεύουν χωρίς σύνδεση· 0 εξαρτήσεις δικτύου ή βάσης δεδομένων | έλεγχος κώδικα |

## Περιπτώσεις χρήσης → προδιαγραφή → test cases

| UC | Προδιαγραφή | Διάγραμμα ακολουθίας (2.2) | Επίσημο TC (2.4) | Λοιπά TC (2.4) |
|---|---|---|---|---|
| UC-01 | [UC-01](P1/1.5-uc-specs/UC-01.md) | ναι (απόφαση #19) | TC-01 | TC-06, TC-07, TC-08, TC-09, TC-10, TC-11, TC-12, TC-13, TC-26, TC-62 |
| UC-02 | [UC-02](P1/1.5-uc-specs/UC-02.md) | — | TC-01 | TC-06, TC-07, TC-14, TC-15 |
| UC-03 | [UC-03](P1/1.5-uc-specs/UC-03.md) | — | — | TC-16, TC-17, TC-20, TC-21, TC-62 |
| UC-04 | [UC-04](P1/1.5-uc-specs/UC-04.md) | ναι (απόφαση #19) | TC-02 | TC-16, TC-18, TC-19 |
| UC-05 | [UC-05](P1/1.5-uc-specs/UC-05.md) | — | — | TC-22, TC-23 |
| UC-06 | [UC-06](P1/1.5-uc-specs/UC-06.md) | — | — | TC-24, TC-25 |
| UC-07 | [UC-07](P1/1.5-uc-specs/UC-07.md) | ναι (απόφαση #19) | — | TC-27, TC-28, TC-29 |
| UC-08 | [UC-08](P1/1.5-uc-specs/UC-08.md) | ναι (απόφαση #19) | TC-03 | TC-29, TC-30, TC-37 |
| UC-09 | [UC-09](P1/1.5-uc-specs/UC-09.md) | — | — | TC-29, TC-33 |
| UC-10 | [UC-10](P1/1.5-uc-specs/UC-10.md) | — | — | TC-29, TC-31, TC-32 |
| UC-11 | [UC-11](P1/1.5-uc-specs/UC-11.md) | — | — | TC-32 |
| UC-12 | [UC-12](P1/1.5-uc-specs/UC-12.md) | — | — | TC-33 |
| UC-13 | [UC-13](P1/1.5-uc-specs/UC-13.md) | — | — | TC-34, TC-60 |
| UC-14 | [UC-14](P1/1.5-uc-specs/UC-14.md) | — | — | TC-35 |
| UC-15 | [UC-15](P1/1.5-uc-specs/UC-15.md) | — | — | TC-36 |
| UC-16 | [UC-16](P1/1.5-uc-specs/UC-16.md) | — | — | TC-38, TC-39 |
| UC-17 | [UC-17](P1/1.5-uc-specs/UC-17.md) | — | TC-04 | TC-38, TC-40 |
| UC-18 | [UC-18](P1/1.5-uc-specs/UC-18.md) | ναι (απόφαση #19) | TC-04 | TC-40, TC-41 |
| UC-19 | [UC-19](P1/1.5-uc-specs/UC-19.md) | — | — | TC-42 |
| UC-20 | [UC-20](P1/1.5-uc-specs/UC-20.md) | ναι (απόφαση #19) | TC-05 | TC-43, TC-44, TC-45, TC-46, TC-48 |
| UC-21 | [UC-21](P1/1.5-uc-specs/UC-21.md) | — | TC-05 | TC-43, TC-44, TC-46, TC-47 |
| UC-22 | [UC-22](P1/1.5-uc-specs/UC-22.md) | — | — | TC-49 |
| UC-23 | [UC-23](P1/1.5-uc-specs/UC-23.md) | — | — | TC-50, TC-51 |
| UC-24 | [UC-24](P1/1.5-uc-specs/UC-24.md) | — | — | TC-52 |
| UC-25 | [UC-25](P1/1.5-uc-specs/UC-25.md) | — | — | TC-53, TC-54, TC-58 |
| UC-26 | [UC-26](P1/1.5-uc-specs/UC-26.md) | — | — | TC-55, TC-56, TC-57 |
| UC-27 | [UC-27](P1/1.5-uc-specs/UC-27.md) | — | — | TC-58, TC-61 |

Τα test cases είναι στο [2.4](P2/2.4-test-cases.md) (σχέδιο Ε5). Τα 5 επίσημα είναι η πρόταση για την απόφαση #20 του `docs/decisions.md`.

Σύνολο: 58 λειτουργικές απαιτήσεις, 12 μη λειτουργικές, 27 UC, 63 test cases.
