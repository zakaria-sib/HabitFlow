# HabitFlow

Application Android de gestion des habitudes quotidiennes : définition d'objectifs, suivi de progression, statistiques et rappels personnalisés.

> **Module :** Développement Mobile — EMSI Marrakech, 4IIR, 2026–2027
> **Encadrante :** Prof. OUSSAHI Salma
> **TP1 :** interfaces graphiques.
> **Chapitre 3 :** persistance des données, avec SQLite et `SimpleCursorAdapter` (approche directe, sans Room). Les données sont conservées après la fermeture de l'application.
> Hors périmètre pour l'instant : multithreading (les accès SQLite restent sur le thread principal, marqués `// TODO multithreading`), notifications réelles, API REST.

## Présentation

| | |
|---|---|
| Langage / interfaces | Java + XML (template *Empty Views Activity*, pas de Kotlin ni de Compose) |
| Package | `com.emsi.habitflow` |
| SDK | minSdk 24 · targetSdk / compileSdk 37 |
| Dépendances | `appcompat`, `material`, `constraintlayout` uniquement (SQLite est fourni par Android : aucune dépendance ajoutée) |
| Base de données | `habitflow.db` (SQLite, version 1), gérée par `data/DatabaseHelper.java` |
| Thème | `Theme.HabitFlow` (parent `Theme.MaterialComponents.Light.NoActionBar.Bridge`) : vert `#2E7D5B`, accent orange `#F57C00` |

9 fonctionnalités réparties sur 7 activités :

| | Fonctionnalité | Activité / layout |
|---|---|---|
| F1 | Authentification | `LoginActivity` / `activity_login.xml` (activité de lancement) |
| F2 | Inscription + objectif principal (RadioButton) | `RegisterActivity` / `activity_register.xml` |
| F3 | Tableau de bord du jour (ListView + SimpleCursorAdapter, filtre par catégorie, CheckBox, progression, PopupMenu) | `MainActivity` / `activity_main.xml`, `item_habit.xml` |
| F4 | Ajout / modification d'une habitude | `AddHabitActivity` / `activity_add_habit.xml` |
| F5 | Objectifs chiffrés, unité, série visée | `AddHabitActivity` |
| F6 | Rappel (Switch + TimePickerDialog) | `AddHabitActivity` |
| F7 | Détail, séries, progression, historique 7 jours | `HabitDetailActivity` / `activity_habit_detail.xml` |
| F8 | Statistiques (Spinner semaine/mois, TableLayout) | `StatsActivity` / `activity_stats.xml` |
| F9 | Profil, rappel par défaut, notifications, déconnexion | `ProfileActivity` / `activity_profile.xml` |

## Compte de démo

| E-mail | Mot de passe |
|---|---|
| `demo@emsi.ma` | `123456` |

Ce compte, ses 6 habitudes et 30 jours d'historique de réalisations sont insérés dans la base au **premier lancement** (`DatabaseHelper.onCreate()`). Un compte créé depuis l'écran d'inscription est enregistré en base et reste disponible après la fermeture de l'application. La session est mémorisée : on reste connecté jusqu'à la déconnexion depuis le profil.

Pour repartir des données initiales : désinstaller l'application, ou *Paramètres › Applications › HabitFlow › Stockage › Effacer les données*.

## Structure

```
app/src/main/
├── AndroidManifest.xml            7 activités, thème unique, LoginActivity = LAUNCHER
├── java/com/emsi/habitflow/
│   ├── model/      Habit.java (jours prévus, codes stockés en base) · User.java · HabitStats.java
│   ├── data/       DatabaseHelper.java (SQLiteOpenHelper : schéma + toutes les requêtes)
│   │               SessionManager.java (SharedPreferences : utilisateur connecté)
│   │               FakeData.java (source du remplissage initial de la base uniquement)
│   ├── adapter/    HabitCursorAdapter.java (SimpleCursorAdapter + ViewBinder + bindView)
│   ├── ui/         BaseActivity.java (Toolbar, retour, bord à bord)
│   │               LoginActivity · RegisterActivity · MainActivity · AddHabitActivity
│   │               HabitDetailActivity · StatsActivity · ProfileActivity
│   └── util/       Extras.java (clés des extras) · DateUtils · ValidationUtils · HabitUi
│                   PasswordUtils.java (SHA-256 + sel) · ProgressCalculator.java (séries, taux)
└── res/
    ├── layout/     activity_*.xml · item_habit.xml · item_spinner*.xml · view_toolbar.xml
    ├── menu/       menu_main.xml (Options Menu) · menu_habit_popup.xml (PopupMenu)
    ├── drawable/   shapes bg_*.xml · progress_bar*.xml · icônes vectorielles ic_*.xml
    └── values/     strings.xml · colors.xml · dimens.xml · themes.xml
app/src/test/       PasswordUtilsTest · ProgressCalculatorTest · DateUtilsTest · HabitTest (tests JVM)
apk/app-debug.apk   APK installable
```

**Accès à la base centralisé.** Aucune activité n'écrit de SQL : elles appellent les méthodes de `DatabaseHelper`, comme `ajouterHabitude()`, `afficherHabitudes()`, `modifierHabitude()` ou `supprimerHabitude()`. À l'étape « multithreading », il suffira d'appeler ces méthodes depuis un thread secondaire. Les endroits concernés sont marqués `// TODO multithreading : exécuter hors du thread UI`.

**FakeData.** La classe est conservée, mais aucun écran ne l'utilise plus. Elle sert uniquement de source aux insertions initiales de `DatabaseHelper.onCreate()`, exécutées une seule fois à la création de `habitflow.db`.

## Navigation

| Source | Action | Destination | Données transmises |
|---|---|---|---|
| Login | lancement avec une session ouverte (SharedPreferences) | Main | `putExtra(Extras.USERNAME)` |
| Login | « Se connecter » (identifiants vérifiés en base) | Main | `putExtra(Extras.USERNAME)` |
| Login | lien « Créer un compte » | Register | aucune (lancé par `registerForActivityResult`) |
| Register | « S'inscrire » ou flèche retour | Login | e-mail saisi, `setResult` → pré-remplit le champ |
| Main | « + » ou action « Ajouter » | AddHabit | `Extras.MODE = "add"` |
| Main | clic sur une habitude | HabitDetail | `HABIT_ID` (long, colonne `_id`) + `HABIT_NAME` |
| Main | appui long / « ⋮ » → « Modifier » | AddHabit | `MODE = "edit"` + `HABIT_ID` |
| HabitDetail | « Modifier » | AddHabit | `MODE = "edit"` + `HABIT_ID` |
| AddHabit | « Enregistrer » / « Annuler » | Main (`finish()`) | nom, catégorie, objectif, heure du rappel (`setResult`) |
| Main | menu → « Statistiques » | Stats | `USERNAME` |
| Main | menu → « Profil » | Profile | `USERNAME` + `EMAIL` |
| Profile | « Se déconnecter » + confirmation | Login | session effacée, pile vidée (`FLAG_ACTIVITY_NEW_TASK \| FLAG_ACTIVITY_CLEAR_TASK`) |
| Detail / Add / Stats / Profile | flèche de la Toolbar ou bouton retour | activité précédente | aucune |

## Exigences du TP → où elles sont implémentées

| Exigence | Implémentation |
|---|---|
| TextView, EditText, Button, ImageView | tous les layouts (ex. `activity_login.xml`) |
| RadioButton | `activity_register.xml` (objectif), `activity_add_habit.xml` (fréquence) |
| CheckBox | `item_habit.xml` (fait), `activity_add_habit.xml` (jours), `activity_habit_detail.xml` |
| Spinner | `activity_add_habit.xml` (catégorie, unité), `activity_stats.xml` (période), `activity_main.xml` (filtre par catégorie) |
| Autres composants | ListView, ProgressBar, SwitchCompat, ImageButton, FloatingActionButton, ScrollView |
| LinearLayout | tous les écrans (formulaires, cartes, `item_habit.xml`) |
| ConstraintLayout | `activity_login.xml` (chaîne verticale *packed*, largeur max en paysage) |
| FrameLayout | `activity_main.xml` (ListView + bouton flottant superposés), `view_toolbar.xml` |
| TableLayout | `activity_add_habit.xml` (jours), `activity_habit_detail.xml` (historique), `activity_stats.xml` (récapitulatif) |
| Données initiales | `data/FakeData.java` (tableaux parallèles) insérées en base par `DatabaseHelper.onCreate()` |
| ListView + adaptateur | `MainActivity` + `adapter/HabitCursorAdapter.java` (SimpleCursorAdapter, voir chapitre 3 ci-dessous) |
| ArrayAdapter pour les Spinner | `AddHabitActivity.setupSpinners()`, `StatsActivity.onCreate()`, `MainActivity.setupCategoryFilter()` |
| Sélection → détail | `MainActivity` (`OnItemClickListener` → `HabitDetailActivity`) |
| Rafraîchissement après modification | `MainActivity.refreshList()` (nouveau SELECT + `changeCursor()`, aussi dans `onResume()`), `HabitDetailActivity.onResume()` |
| Intent, `putExtra`, `getStringExtra`, `getLongExtra` | `LoginActivity`, `MainActivity`, `HabitDetailActivity`, `StatsActivity`, `ProfileActivity` |
| `registerForActivityResult` / `setResult` | `LoginActivity` ↔ `RegisterActivity`, `MainActivity` ↔ `AddHabitActivity` |
| Écouteurs | `setOnClickListener`, `OnItemClickListener`, `OnItemLongClickListener`, `OnCheckedChangeListener` (CheckBox, RadioGroup, Switch), `OnItemSelectedListener`, `OnEditorActionListener`, `TextWatcher` |
| Retour (Toolbar + téléphone) | `BaseActivity.onSupportNavigateUp()` → `OnBackPressedDispatcher` ; `OnBackPressedCallback` dans Register et AddHabit |
| Textes dans `strings.xml`, couleurs dans `colors.xml` | `res/values/` (aucun texte ni couleur en dur, vérifié par lint et par recherche) |
| Shapes | `res/drawable/bg_*.xml` : boutons arrondis, champs, cartes, pastilles d'historique, en-têtes en dégradé, barres de progression |
| Vector drawables | `res/drawable/ic_*.xml`, icône de l'application |
| Thème unique | `res/values/themes.xml` (`Theme.HabitFlow`, déclaré dans le manifeste). Le thème *Bridge* garde des `AppCompatButton` : les shapes `android:background` s'appliquent réellement |
| Toolbar avec titre | `layout/view_toolbar.xml` + `BaseActivity.setupToolbar()` |
| Options Menu (4 actions) | `menu/menu_main.xml` + `MainActivity.onOptionsItemSelected()` : Ajouter, Statistiques, Profil, À propos |
| PopupMenu | `menu/menu_habit_popup.xml` + `MainActivity.showHabitPopup()` : Marquer fait, Modifier, Supprimer |
| AlertDialog | suppression (`MainActivity`, `HabitDetailActivity`), déconnexion (`ProfileActivity`), abandon du formulaire (`AddHabitActivity`), À propos (`MainActivity`) |
| DatePickerDialog / TimePickerDialog | `AddHabitActivity` (date de début, heure du rappel), `ProfileActivity` (rappel par défaut) |
| Cycle de vie + rotation | `AddHabitActivity` : `onCreate`, `onStart`, `onRestart`, `onResume`, `onPause`, `onStop`, `onDestroy` (+ `isChangingConfigurations()`), `onSaveInstanceState` / `onRestoreInstanceState` |
| Validation des saisies | champs vides, e-mail invalide, mot de passe < 6, confirmation différente, e-mail déjà utilisé (`RegisterActivity`) ; objectif ≤ 0, série ≤ 0, aucun jour en hebdomadaire (`AddHabitActivity`) ; contraintes `NOT NULL`, `UNIQUE`, `CHECK (> 0)` dans le schéma |
| ListView avec CheckBox / ImageButton | `item_habit.xml` : `focusable="false"` (et `setFocusable(false)` sur l'ImageButton dans `HabitCursorAdapter.bindView()`, car son constructeur le rend focusable) ; écouteur retiré avant `setChecked()` |
| Paysage | chaque écran est dans un `ScrollView` ; le formulaire de connexion a une largeur maximale |

## Persistance des données (chapitre 3) : SQLite avec SimpleCursorAdapter

Approche directe du cours : `SQLiteOpenHelper`, `SQLiteDatabase`, `ContentValues`, `Cursor`, `SimpleCursorAdapter` (`android.widget`). Pas de Room, pas d'ORM, aucune dépendance ajoutée.

### Schéma de `habitflow.db` (version 1)

```sql
CREATE TABLE utilisateur (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  nom_complet TEXT NOT NULL,
  email TEXT NOT NULL UNIQUE,              -- enregistré en minuscules
  mot_de_passe_hash TEXT NOT NULL,         -- SHA-256(sel + mot de passe), hexadécimal
  sel TEXT NOT NULL,                       -- 16 octets SecureRandom, hexadécimal
  objectif_principal TEXT NOT NULL,        -- 'SANTE' | 'PRODUCTIVITE' | 'BIEN_ETRE'
  rappel_defaut TEXT NOT NULL DEFAULT '08:00',
  notifications INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE habitude (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  utilisateur_id INTEGER NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE,
  nom TEXT NOT NULL,
  categorie TEXT NOT NULL,                 -- 'SANTE' | 'SPORT' | 'ETUDES' | 'BIEN_ETRE' | 'PRODUCTIVITE' | 'AUTRE'
  frequence TEXT NOT NULL,                 -- 'DAILY' ou 'WEEKLY'
  jours TEXT NOT NULL,                     -- 7 caractères '0'/'1', lundi -> dimanche (ex. '1010100')
  objectif_valeur INTEGER NOT NULL CHECK (objectif_valeur > 0),
  objectif_unite TEXT NOT NULL,            -- 'VERRES' | 'MINUTES' | 'HEURES' | 'PAS' | 'PAGES' | 'FOIS'
  objectif_serie INTEGER NOT NULL CHECK (objectif_serie > 0),
  rappel_actif INTEGER NOT NULL DEFAULT 0,
  heure_rappel TEXT,                       -- 'HH:mm', NULL si pas de rappel
  date_debut TEXT NOT NULL                 -- 'yyyy-MM-dd'
);

CREATE TABLE realisation (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  habitude_id INTEGER NOT NULL REFERENCES habitude(id) ON DELETE CASCADE,
  date TEXT NOT NULL,                      -- 'yyyy-MM-dd'
  UNIQUE (habitude_id, date)
);
```

```
utilisateur 1 ──── n habitude 1 ──── n realisation
            (ON DELETE CASCADE)   (ON DELETE CASCADE)
```

Règles de stockage :
- Les dates sont stockées au format `yyyy-MM-dd`, triable : `date >= ?` compare correctement. L'interface garde les formats français du TP1, par exemple « dimanche 6 décembre 2026 » ou « 22 oct. 2026 ».
- Catégorie, unité, fréquence et objectif sont stockés sous forme de **codes** indépendants de la langue. Les libellés affichés restent dans `strings.xml`.
- « Fait aujourd'hui » correspond à une ligne de `realisation` à la date du jour. Cocher fait un `insert()`, décocher un `delete()`. La contrainte `UNIQUE (habitude_id, date)` empêche les doublons.
- Les séries (actuelle et meilleure), l'historique des 7 jours et les taux sur 7 / 30 jours sont **calculés à partir de `realisation`**. La logique pure est dans `util/ProgressCalculator.java`, testée sans base.
- Toutes les requêtes sur les habitudes filtrent sur `utilisateur_id = ?` : chaque compte ne voit que ses habitudes.
- Supprimer une habitude supprime ses réalisations (`ON DELETE CASCADE`, clés étrangères activées dans `onConfigure()`). Vérifié sur émulateur : aucune réalisation orpheline après suppression.

### Notions du chapitre 3 → fichier / méthode

| Notion | Où la trouver |
|---|---|
| `SQLiteOpenHelper` | `data/DatabaseHelper.java` : `DatabaseHelper extends SQLiteOpenHelper`, constantes `DB_NAME = "habitflow.db"`, `DB_VERSION = 1`, constructeur `super(context, DB_NAME, null, DB_VERSION)` |
| Singleton du helper | `DatabaseHelper.getInstance(context)` construit avec `getApplicationContext()` ; jamais fermé dans un `onDestroy()` (commentaire dans la classe et dans `MainActivity.onDestroy()`) |
| `onConfigure` | `DatabaseHelper.onConfigure()` : `db.setForeignKeyConstraintsEnabled(true)` |
| `onCreate` | `DatabaseHelper.onCreate()` : 3 `db.execSQL(CREATE TABLE …)` puis `insererDonneesInitiales(db)` |
| `onUpgrade` | `DatabaseHelper.onUpgrade()` : « Version 1 : aucune migration nécessaire » |
| `getWritableDatabase()` | `ajouterUtilisateur`, `modifierParametresUtilisateur`, `ajouterHabitude`, `modifierHabitude`, `supprimerHabitude`, `ajouterRealisation`, `supprimerRealisation` |
| `getReadableDatabase()` | `trouverUtilisateur`, `trouverUtilisateurParId`, `authentifier`, `afficherHabitudes`, `trouverHabitude`, `lireDatesRealisees`, `calculerStatistiques`, `countQuery` |
| `ContentValues` | `DatabaseHelper.toContentValues()` (habitude), `ajouterUtilisateur()`, `modifierParametresUtilisateur()`, `ajouterRealisation()`, `insererDonneesInitiales()` |
| `insert()` + valeur de retour (id ou -1) | `ajouterHabitude()` → `AddHabitActivity.saveHabit()` ; `ajouterUtilisateur()` → `RegisterActivity.attemptRegister()` (-1 = e-mail déjà pris) ; `ajouterRealisation()` → `MainActivity.onDoneChanged()`, `HabitDetailActivity.doneListener` |
| `update()` + nombre de lignes | `modifierHabitude()` → `AddHabitActivity.saveHabit()` ; `modifierParametresUtilisateur()` → `ProfileActivity.saveSettings()` |
| `delete()` + nombre de lignes | `supprimerHabitude()` → `MainActivity.confirmDelete()`, `HabitDetailActivity.confirmDelete()` ; `supprimerRealisation()` → `onDoneChanged()` / `doneListener` |
| `rawQuery()` | `afficherHabitudes()`, `trouverHabitude()`, `trouverUtilisateurParId()`, `lireDatesRealisees()`, `calculerStatistiques()`, `countQuery()` |
| `query()` | `trouverUtilisateur()` (recherche par e-mail) et `authentifier()` (sel + empreinte) |
| Requêtes paramétrées `WHERE x = ?` | toutes les requêtes de `DatabaseHelper` ; aucune saisie n'est concaténée dans le SQL (le filtre de catégorie passe aussi par `?`) |
| `Cursor` + `moveToNext()` + `getColumnIndexOrThrow()` + `close()` | `DatabaseHelper.lireDatesRealisees()` et `calculerStatistiques()` (boucle `while (cursor.moveToNext())`, `close()` dans `finally`) ; `lireHabitude()` / `lireUtilisateur()` |
| Colonne `_id` | `SELECT h.id AS _id, …` (`DatabaseHelper.SELECT_HABITUDE`), utilisée par `afficherHabitudes()` ; l'`id` du clic dans `MainActivity` est cette colonne |
| COUNT / GROUP BY / période | `compterHabitudes()`, `compterRealiseesAujourdhui()` (progression du jour) ; `calculerStatistiques()` : `LEFT JOIN … COUNT(r.id) … GROUP BY h.id` sur 7 ou 30 jours |
| `SimpleCursorAdapter` | `adapter/HabitCursorAdapter.java` : `super(context, R.layout.item_habit, cursor, FROM, TO, 0)`, `FROM` = noms de colonnes, `TO` = ids des TextView |
| `ViewBinder` / `bindView()` | `HabitCursorAdapter.HabitViewBinder.setViewValue()` (objectif, fréquence) ; `HabitCursorAdapter.bindView()` (CheckBox, icône, série, bouton ⋮, écouteur retiré avant `setChecked()`) |
| `changeCursor()` | `MainActivity.refreshList()` : appelée après chaque INSERT / UPDATE / DELETE, au changement de filtre et dans `onResume()` ; `changeCursor(null)` dans `MainActivity.onDestroy()` |
| `(Cursor) parent.getItemAtPosition(position)` | `MainActivity` : `OnItemClickListener` (nom de l'habitude) et `OnItemLongClickListener` |
| `SharedPreferences` | `data/SessionManager.java` : `ouvrirSession()`, `getUtilisateurId()`, `fermerSession()` |

### Sécurité

- **Mots de passe** : jamais stockés en clair. `util/PasswordUtils.java` calcule SHA-256(sel + mot de passe) avec un sel aléatoire de 16 octets par utilisateur (`SecureRandom`). Au login, l'empreinte est recalculée puis comparée en temps constant (`MessageDigest.isEqual`). C'est un minimum acceptable pour un TP ; en production on utiliserait PBKDF2, bcrypt ou Argon2.
- **E-mail unique** : vérification avant insertion (`trouverUtilisateur`), plus la contrainte `UNIQUE`. Si `insert()` renvoie -1, l'inscription affiche « Inscription impossible : cet e-mail est déjà utilisé ». Les e-mails sont enregistrés en minuscules.
- **Injection SQL** : uniquement des requêtes paramétrées (`?` + `selectionArgs`).
- **Validation des saisies** : toutes les validations du TP1 sont conservées, et doublées par les contraintes du schéma.

### Session

`SessionManager` mémorise l'`id` de l'utilisateur connecté dans les SharedPreferences (`habitflow_session.xml`). Au lancement, `LoginActivity` ouvre directement l'accueil si une session existe. La déconnexion (profil) efface cette valeur.

### Database Inspector (Android Studio)

1. Lancer l'application en mode debug sur un appareil ou un émulateur **API 26 ou plus**.
2. *View › Tool Windows › App Inspection*, onglet **Database Inspector**.
3. Choisir le processus `com.emsi.habitflow`, puis la base **habitflow.db** : les tables `utilisateur`, `habitude` et `realisation` s'affichent.
4. Cocher *Live updates* pour voir les lignes changer quand on coche une habitude, en ajoute, en modifie ou en supprime une. L'onglet *New Query* permet de lancer un `SELECT`. Dans `utilisateur`, la colonne `mot_de_passe_hash` contient l'empreinte, jamais le mot de passe.

Sans Android Studio : `adb exec-out run-as com.emsi.habitflow cat databases/habitflow.db > habitflow.db`, puis ouvrir le fichier avec `sqlite3` (fourni dans `platform-tools` du SDK).

### Vérifier la persistance

1. Se connecter avec le compte de démo, cocher une habitude, en ajouter une, en modifier une, en supprimer une.
2. Fermer complètement l'application (*Récents* → balayer, ou *Paramètres › Applications › HabitFlow › Forcer l'arrêt*).
3. Relancer : l'accueil s'ouvre directement (session), avec toutes les modifications.

## Tester le cycle de vie et la rotation

1. Lancer l'application sur un émulateur ou un téléphone, se connecter avec le compte de démo.
2. Dans Android Studio, ouvrir **Logcat** et filtrer sur `tag:HabitFlow-Lifecycle`, ou en ligne de commande :
   ```powershell
   adb logcat -s HabitFlow-Lifecycle
   ```
3. Appuyer sur **+** : le formulaire s'ouvre.
4. Choisir une **date de début** et activer le rappel avec une **heure**, saisir un nom.
5. Tourner l'écran (bouton de rotation de l'émulateur ou `Ctrl + ←/→`). Le nom, la catégorie, les jours, la date et l'heure sont conservés.

Séquence attendue (Android 9 / API 28 et plus) :

```
D/HabitFlow-Lifecycle: AddHabitActivity.onCreate() : savedInstanceState = null (premier lancement)
D/HabitFlow-Lifecycle: AddHabitActivity.onStart() : l'activité devient visible
D/HabitFlow-Lifecycle: AddHabitActivity.onResume() : l'activité est au premier plan (interactive)
   --- rotation de l'écran ---
D/HabitFlow-Lifecycle: AddHabitActivity.onPause() : l'activité perd le focus
D/HabitFlow-Lifecycle: AddHabitActivity.onStop() : l'activité n'est plus visible
D/HabitFlow-Lifecycle: AddHabitActivity.onSaveInstanceState() : sauvegarde date = 15 déc. 2026, rappel = 19:30
D/HabitFlow-Lifecycle: AddHabitActivity.onDestroy() : destruction due à un changement de configuration (rotation) -> l'activité va être recréée
D/HabitFlow-Lifecycle: AddHabitActivity.onCreate() : savedInstanceState != null (recréation, ex. rotation)
D/HabitFlow-Lifecycle: AddHabitActivity.onStart() : l'activité devient visible
D/HabitFlow-Lifecycle: AddHabitActivity.onRestoreInstanceState() : date = 15 déc. 2026, rappel = 19:30
D/HabitFlow-Lifecycle: AddHabitActivity.onResume() : l'activité est au premier plan (interactive)
```

Avant l'API 28, `onSaveInstanceState()` est appelée avant `onStop()`.

Autres scénarios :

| Action | Séquence |
|---|---|
| Bouton *Accueil* puis retour dans l'application | `onPause` → `onStop` → `onSaveInstanceState` … `onRestart` → `onStart` → `onResume` |
| « Enregistrer » ou « Annuler » | `onPause` → `onStop` → `onDestroy() : destruction définitive (finish() ou retour)` |

Les `EditText`, `Spinner`, `CheckBox`, `RadioButton` et `Switch` ont un `android:id` : Android restaure leur état tout seul. La date et l'heure ne sont affichées que dans le texte d'un bouton, donc elles sont sauvegardées à la main (`outState.putLong` / `putInt`).

## Générer l'APK

Depuis la racine du projet (PowerShell) :

```powershell
.\gradlew.bat assembleDebug
```

L'APK est produit dans `app\build\outputs\apk\debug\app-debug.apk`. Une copie est versionnée dans `apk\app-debug.apk`.

Installation sur un appareil connecté (débogage USB activé). `-r` conserve les données de la base :

```powershell
adb install -r apk\app-debug.apk
```

Autres commandes utiles :

```powershell
.\gradlew.bat testDebugUnitTest   # tests unitaires JVM (hachage, séries, taux, formats de date)
.\gradlew.bat lintDebug           # analyse lint (rapport : app\build\reports\lint-results-debug.html)
```

## Équipe

| Membre | Partie réalisée |
|---|---|
| SIBOUSSE Zakaria | Connexion, inscription, navigation commune (BaseActivity, Toolbar, Extras, manifeste) |
| CHAFIQ Oussama | Tableau de bord : MainActivity, HabitAdapter, liste, menus |
| ELJAATI Yahya | Formulaire d'habitude (cycle de vie, rotation) et écran de détail |
| LOUFRANI Youness | Statistiques et profil |
