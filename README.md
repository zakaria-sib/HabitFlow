# HabitFlow

Application Android de gestion des habitudes quotidiennes : définition d'objectifs, suivi de progression, statistiques et rappels personnalisés.

> **Module :** Développement Mobile — EMSI Marrakech, 4IIR, 2026–2027
> **Encadrante :** Prof. OUSSAHI Salma
> **TP1 :** interfaces graphiques. Les données sont fictives et initialisées dans le code Java (pas de base de données, pas de traitement asynchrone, pas de notifications réelles).

## Présentation

| | |
|---|---|
| Langage / interfaces | Java + XML (template *Empty Views Activity*, pas de Kotlin ni de Compose) |
| Package | `com.emsi.habitflow` |
| SDK | minSdk 24 · targetSdk / compileSdk 37 |
| Dépendances | `appcompat`, `material`, `constraintlayout` uniquement |
| Thème | `Theme.HabitFlow` (parent `Theme.MaterialComponents.Light.NoActionBar.Bridge`) : vert `#2E7D5B`, accent orange `#F57C00` |

9 fonctionnalités réparties sur 7 activités :

| | Fonctionnalité | Activité / layout |
|---|---|---|
| F1 | Authentification | `LoginActivity` / `activity_login.xml` (activité de lancement) |
| F2 | Inscription + objectif principal (RadioButton) | `RegisterActivity` / `activity_register.xml` |
| F3 | Tableau de bord du jour (ListView, CheckBox, progression, PopupMenu) | `MainActivity` / `activity_main.xml`, `item_habit.xml` |
| F4 | Ajout / modification d'une habitude | `AddHabitActivity` / `activity_add_habit.xml` |
| F5 | Objectifs chiffrés, unité, série visée | `AddHabitActivity` |
| F6 | Rappel (Switch + TimePickerDialog) | `AddHabitActivity` |
| F7 | Détail, séries, progression, historique 7 jours | `HabitDetailActivity` / `activity_habit_detail.xml` |
| F8 | Statistiques (Spinner semaine/mois, TableLayout) | `StatsActivity` / `activity_stats.xml` |
| F9 | Profil, rappel par défaut, déconnexion | `ProfileActivity` / `activity_profile.xml` |

## Compte de démo

| E-mail | Mot de passe |
|---|---|
| `demo@emsi.ma` | `123456` |

Un compte créé depuis l'écran d'inscription fonctionne aussi, jusqu'à la fermeture de l'application (stockage en mémoire).

## Structure

```
app/src/main/
├── AndroidManifest.xml            7 activités, thème unique, LoginActivity = LAUNCHER
├── java/com/emsi/habitflow/
│   ├── model/      Habit.java (séries, jours prévus, taux) · User.java
│   ├── data/       HabitRepository.java · UserRepository.java (singletons en mémoire)
│   │               FakeData.java (données fictives en tableaux Java)
│   ├── adapter/    HabitAdapter.java (ArrayAdapter personnalisé + ViewHolder)
│   ├── ui/         BaseActivity.java (Toolbar, retour, bord à bord)
│   │               LoginActivity · RegisterActivity · MainActivity · AddHabitActivity
│   │               HabitDetailActivity · StatsActivity · ProfileActivity
│   └── util/       Extras.java (clés des extras) · DateUtils · ValidationUtils · HabitUi
└── res/
    ├── layout/     activity_*.xml · item_habit.xml · item_spinner*.xml · view_toolbar.xml
    ├── menu/       menu_main.xml (Options Menu) · menu_habit_popup.xml (PopupMenu)
    ├── drawable/   shapes bg_*.xml · progress_bar*.xml · icônes vectorielles ic_*.xml
    └── values/     strings.xml · colors.xml · dimens.xml · themes.xml
app/src/test/       HabitTest.java · HabitRepositoryTest.java (tests JVM)
apk/app-debug.apk   APK installable
```

**Couche de données remplaçable.** Les activités ne manipulent jamais la liste directement : elles appellent `HabitRepository` (`getAll`, `getById`, `add`, `update`, `delete`, `setDoneToday`). Pour le TP « base de données », il suffira de réécrire l'intérieur de `HabitRepository` / `UserRepository` (Room ou SQLite) et de supprimer `FakeData`, sans toucher aux écrans.

## Navigation

| Source | Action | Destination | Données transmises |
|---|---|---|---|
| Login | « Se connecter » (champs valides) | Main | `putExtra(Extras.USERNAME)` |
| Login | lien « Créer un compte » | Register | aucune (lancé par `registerForActivityResult`) |
| Register | « S'inscrire » ou flèche retour | Login | e-mail saisi, `setResult` → pré-remplit le champ |
| Main | « + » ou action « Ajouter » | AddHabit | `Extras.MODE = "add"` |
| Main | clic sur une habitude | HabitDetail | `HABIT_ID` (int) + `HABIT_NAME` |
| Main | appui long / « ⋮ » → « Modifier » | AddHabit | `MODE = "edit"` + `HABIT_ID` |
| HabitDetail | « Modifier » | AddHabit | `MODE = "edit"` + `HABIT_ID` |
| AddHabit | « Enregistrer » / « Annuler » | Main (`finish()`) | nom, catégorie, objectif, heure du rappel (`setResult`) |
| Main | menu → « Statistiques » | Stats | `USERNAME` |
| Main | menu → « Profil » | Profile | `USERNAME` + `EMAIL` |
| Profile | « Se déconnecter » + confirmation | Login | aucune, pile vidée (`FLAG_ACTIVITY_NEW_TASK \| FLAG_ACTIVITY_CLEAR_TASK`) |
| Detail / Add / Stats / Profile | flèche de la Toolbar ou bouton retour | activité précédente | aucune |

## Exigences du TP → où elles sont implémentées

| Exigence | Implémentation |
|---|---|
| TextView, EditText, Button, ImageView | tous les layouts (ex. `activity_login.xml`) |
| RadioButton | `activity_register.xml` (objectif), `activity_add_habit.xml` (fréquence) |
| CheckBox | `item_habit.xml` (fait), `activity_add_habit.xml` (jours), `activity_habit_detail.xml` |
| Spinner | `activity_add_habit.xml` (catégorie, unité), `activity_stats.xml` (période) |
| Autres composants | ListView, ProgressBar, SwitchCompat, ImageButton, FloatingActionButton, ScrollView |
| LinearLayout | tous les écrans (formulaires, cartes, `item_habit.xml`) |
| ConstraintLayout | `activity_login.xml` (chaîne verticale *packed*, largeur max en paysage) |
| FrameLayout | `activity_main.xml` (ListView + bouton flottant superposés), `view_toolbar.xml` |
| TableLayout | `activity_add_habit.xml` (jours), `activity_habit_detail.xml` (historique), `activity_stats.xml` (récapitulatif) |
| Données fictives en tableaux / collections | `data/FakeData.java` (tableaux parallèles), `ArrayList` dans les dépôts |
| ListView + ArrayAdapter personnalisé | `MainActivity` + `adapter/HabitAdapter.java` |
| ArrayAdapter pour les Spinner | `AddHabitActivity.setupSpinners()`, `StatsActivity.onCreate()` |
| Sélection → détail | `MainActivity` (`OnItemClickListener` → `HabitDetailActivity`) |
| Rafraîchissement après modification | `MainActivity.refreshList()` (`notifyDataSetChanged()`, appelé dans `onResume()`), `HabitDetailActivity.onResume()` |
| Intent, `putExtra`, `getStringExtra`, `getIntExtra` | `LoginActivity`, `MainActivity`, `HabitDetailActivity`, `StatsActivity`, `ProfileActivity` |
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
| Validation des saisies | champs vides, e-mail invalide, mot de passe < 6, confirmation différente (`RegisterActivity`) ; objectif ≤ 0, série ≤ 0, aucun jour en hebdomadaire (`AddHabitActivity`) |
| ListView avec CheckBox / ImageButton | `item_habit.xml` : `focusable="false"` ; `HabitAdapter` retire l'écouteur avant `setChecked()` |
| Paysage | chaque écran est dans un `ScrollView` ; le formulaire de connexion a une largeur maximale |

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

Installation sur un appareil connecté (débogage USB activé) :

```powershell
adb install -r apk\app-debug.apk
```

Autres commandes utiles :

```powershell
.\gradlew.bat testDebugUnitTest   # tests unitaires JVM (modèle et dépôt)
.\gradlew.bat lintDebug           # analyse lint (rapport : app\build\reports\lint-results-debug.html)
```

## Équipe

| Membre | Partie réalisée |
|---|---|
| SIBOUSSE Zakaria | Connexion, inscription, navigation commune (BaseActivity, Toolbar, Extras, manifeste) |
| CHAFIQ Oussama | Tableau de bord : MainActivity, HabitAdapter, liste, menus |
| ELJAATI Yahya | Formulaire d'habitude (cycle de vie, rotation) et écran de détail |
| LOUFRANI Youness | Statistiques et profil |
