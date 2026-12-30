<div align="right">

![Android](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Min SDK](https://img.shields.io/badge/minSdk-26-blue?style=for-the-badge)

</div>

# SmartRehab AI

Assistant de rééducation sur Android. La caméra du téléphone analyse le mouvement du patient, mesure l'angle de l'articulation suivie, compte les répétitions et juge leur amplitude, comme le ferait un kinésithérapeute qui observe une séance. Un patient peut relier son compte à son kinésithérapeute, qui suit ses séances et sa progression depuis la même application. L'application ne remplace pas un professionnel de santé.

L'analyse du mouvement se fait entièrement sur le téléphone. Aucune vidéo n'est enregistrée ni envoyée. Seuls les résultats des séances (répétitions, angles moyens, durée) sont envoyés au serveur, et uniquement si le patient est connecté avec un compte.

## Sommaire

- [Cas d'usage](#cas-dusage)
- [Fonctionnalités](#fonctionnalités)
- [Exercices](#exercices)
- [Fonctionnement](#fonctionnement)
- [Architecture](#architecture)
- [Stack technique](#stack-technique)
- [Installation](#installation)
- [Utilisation](#utilisation)
- [Tests](#tests)
- [Confidentialité et sécurité](#confidentialité-et-sécurité)
- [Limites connues](#limites-connues)
- [Feuille de route](#feuille-de-route)
- [Avertissement](#avertissement)

<!--
Captures d'ecran : une fois les images ajoutees dans docs/screenshots/,
supprimer ce commentaire (les lignes "<!--" et "-->") pour afficher la section.

## Captures d'écran

| Accueil | Exercices | Consignes |
|---|---|---|
| ![Accueil](docs/screenshots/01_accueil.png) | ![Exercices](docs/screenshots/02_exercices.png) | ![Consignes](docs/screenshots/03_consignes.png) |

| Séance en cours | Résumé | Historique |
|---|---|---|
| ![Séance](docs/screenshots/04_seance.png) | ![Résumé](docs/screenshots/05_resume.png) | ![Historique](docs/screenshots/06_historique.png) |

| Accueil kiné | Détail d'un patient |
|---|---|
| ![Accueil kiné](docs/screenshots/07_kine.png) | ![Détail patient](docs/screenshots/08_patient.png) |
-->

## Cas d'usage

Un patient opéré du genou doit faire 15 flexions par jour. Au lieu de suivre une simple vidéo, il ouvre l'application, pose son téléphone face à lui et fait ses répétitions. L'application détecte son corps, mesure l'angle du genou, compte les répétitions complètes, signale celles dont l'amplitude est insuffisante et enregistre la séance. Le patient a donné à son kinésithérapeute un code d'invitation : celui-ci voit les séances arriver, leur score et la courbe de progression, sans attendre la prochaine consultation.

## Fonctionnalités

**Analyse du mouvement**
- Estimation de pose en temps réel avec MediaPipe Pose (33 points du corps), squelette dessiné sur l'image
- Calcul de l'angle articulaire en pixels, pour ne pas déformer les angles sur une image en portrait
- Comptage des répétitions par machine à états, qui ignore les mouvements partiels
- Jugement de l'amplitude de chaque répétition, avec un message de correction en direct
- Contrôle de visibilité des 3 points suivis : hors champ, rien n'est compté et un message l'indique

**Suivi du patient**
- Choix du côté suivi, gauche ou droit, mémorisé d'une séance à l'autre
- Profil : nom du patient et côté par défaut
- Résumé de fin de séance : durée, répétitions, correctes, à corriger, angle moyen atteint, score
- Historique filtrable par exercice, suppression d'une séance avec confirmation
- Graphique de progression du score, calculé sur l'exercice filtré
- Indicateur de progression sur l'accueil (taux de répétitions correctes sur les 10 dernières séances)
- Écran de choix des exercices avec rappel de la dernière séance de chaque exercice

**Accompagnement et partage**
- Guide en quatre étapes avant chaque exercice : schéma de placement du téléphone, position de départ, mouvement animé, vérifications
- Rapport PDF partageable : synthèse, détail par exercice, courbe du score, liste des séances

**Comptes et synchronisation**
- Inscription et connexion en tant que patient ou kinésithérapeute, ou utilisation sans compte
- Les séances sont enregistrées d'abord sur le téléphone, puis envoyées au serveur quand le réseau le permet (fonctionnement hors ligne, reprise automatique)
- Les séances faites sans compte sont rattachées au premier compte patient qui se connecte
- La suppression d'une séance est répercutée sur le serveur

**Mode kinésithérapeute**
- Création d'un code d'invitation à usage unique, valable 48 heures, à partager au patient
- Liste des patients suivis avec nombre de séances, date de la dernière séance et score récent
- Détail d'un patient : filtres par exercice, côté et période, résumé, courbe de progression, liste des séances

**Mode patient : liaison avec le kinésithérapeute**
- Saisie du code d'invitation depuis le profil, liste des kinés qui suivent le patient, retrait d'un kiné à tout moment

## Exercices

| Exercice | Points suivis | Position conseillée |
|---|---|---|
| Flexion du genou | hanche, genou, cheville | de face ou de profil, jambe entière visible |
| Élévation du bras | hanche, épaule, coude | de face |
| Squat | hanche, genou, cheville | de profil, corps entier visible |
| Élévation de jambe | épaule, hanche, genou | de profil, jambe tendue |

Seuils utilisés par la machine à états (en degrés) :

| Exercice | Position tendue | Position fléchie | Amplitude jugée correcte |
|---|---|---|---|
| Flexion du genou | au-dessus de 160 | en dessous de 110 | 100 ou moins |
| Squat | au-dessus de 170 | en dessous de 100 | 90 ou moins |
| Élévation de jambe | au-dessus de 160 | en dessous de 120 | 100 ou moins |
| Élévation du bras | angle inversé (180 moins l'angle mesuré), au-dessus de 150 | en dessous de 100 | 90 ou moins |

Pour le squat, une répétition n'est prise en compte que si la hanche descend réellement, afin qu'un simple lever de jambe ne soit pas compté. Pour le bras, l'angle est inversé car le mouvement part d'un angle proche de zéro (bras le long du corps) et augmente quand le bras monte.

Ces seuils sont des valeurs raisonnables choisies pour ce projet, pas des normes cliniques validées. Ils sont définis dans `camera/CameraScreen.kt` et s'ajustent en une ligne.

## Fonctionnement

```text
Caméra (CameraX)
      |
Image redressée selon la rotation de l'appareil
      |
MediaPipe Pose : 33 points du corps
      |
Contrôle de visibilité des 3 points suivis
      |
Angle articulaire (produit scalaire, en pixels)
      |
Machine à états : tendu, descente, fléchi, remontée, tendu
      |
Répétition validée + jugement d'amplitude
      |
Sauvegarde locale (Room)  ----> historique, graphique, rapport PDF
      |
Envoi au serveur si un compte patient est connecté (file d'attente, reprise hors ligne)
      |
API Spring Boot + PostgreSQL  ----> accueil kiné, détail patient, progression
```

Machine à états de comptage :

```text
EXTENDED -> DESCENDING -> FLEXED -> ASCENDING -> EXTENDED  (+1 répétition)
```

Une répétition n'est validée qu'au retour complet en position tendue, après être passé par la position fléchie. Un mouvement qui ne descend pas assez fait revenir l'état à `EXTENDED` sans rien compter.

Données enregistrées pour chaque séance : exercice et côté, date de début, durée, nombre total de répétitions, répétitions correctes, répétitions à corriger, angle moyen atteint. Le score est le rapport entre répétitions correctes et répétitions totales. Chaque séance a un identifiant unique généré sur le téléphone, ce qui rend l'envoi idempotent : renvoyer une séance ne crée jamais de doublon.

Synchronisation : le téléphone reste la source de vérité de ses séances. Un échec réseau laisse la séance en attente, elle repart au prochain lancement ou à la prochaine séance. Une suppression locale d'une séance déjà envoyée est mise en attente puis transmise au serveur.

## Architecture

Application Android, dossier `app/` :

```text
com.steven.smartrehab
  analysis/        AngleCalculator, RepCounter
  camera/          CameraScreen (CameraX + MediaPipe + comptage en direct)
  data/local/      Room (SessionEntity, SessionDao, AppDatabase, migrations), UserPreferences
  pose/            PoseDetectorHelper, PoseOverlay
  remote/          client réseau (Retrofit, OkHttp), TokenStore, TokenAuthenticator,
                   AuthRepository, SyncManager
  presentation/
    home/          écran d'accueil patient
    exercise/      choix des exercices, guide en étapes, figures animées
    session/       résumé de séance
    history/       historique, graphique de progression
    profile/       profil, liaison avec le kinésithérapeute
    auth/          connexion, inscription, compte
    therapist/     accueil kiné, détail d'un patient
  ui/theme/        thème Material 3 (clair et sombre)
  utils/           ReportGenerator (rapport PDF)
```

La navigation entre écrans est gérée dans `MainActivity` par un état simple (`AppScreen`), avec gestion du bouton retour.

Backend, dossier `backend/` (package `com.steven.smartrehab.smartrehab_api`) :

```text
auth/        inscription, connexion, jetons (JWT d'accès, jeton de renouvellement opaque)
user/        utilisateurs et rôles (PATIENT, THERAPIST)
link/        invitations, liaison patient/kiné, liste des patients
exercise/    catalogue des exercices
session/     séances (envoi idempotent, liste, suppression)
progress/    progression par jour (patient et kiné)
config/      sécurité (règles par rôle), erreurs JSON 401 et 403
error/       format d'erreur commun
```

Le contrat complet de l'API est dans [`docs/api-contract.md`](docs/api-contract.md).

## Stack technique

| Domaine | Technologie |
|---|---|
| Langage et interface | Kotlin 2.2.10, Jetpack Compose, Material 3 |
| Caméra | CameraX |
| Vision par ordinateur | MediaPipe Tasks Vision (Pose Landmarker lite) |
| Persistance locale | Room 2.7.2 avec KSP, SharedPreferences |
| Réseau | Retrofit 2.11, OkHttp 4.12, Gson |
| Stockage des jetons | clé AES-256-GCM dans l'Android Keystore |
| Rapport | PdfDocument (Android), FileProvider |
| Backend | Spring Boot 4, Java 21, Spring Security, Spring Data JPA, Flyway |
| Base de données | PostgreSQL 17 (Docker) |
| Authentification | JWT HS256 (15 minutes) et jeton de renouvellement (30 jours, rotation), BCrypt |
| Tests | JUnit 4, Espresso/AndroidX Test, MockMvc (47 tests d'intégration backend) |
| Build | Android Gradle Plugin 8.10.0, compileSdk 36, minSdk 26, JVM 17 ; Maven Wrapper |

## Installation

**Application seule, sans serveur**

1. Cloner le dépôt et l'ouvrir dans Android Studio.
2. Vérifier que `pose_landmarker_lite.task` est dans `app/src/main/assets/`. Ce modèle MediaPipe est publié par Google.
3. Brancher un téléphone avec le débogage USB activé et lancer l'application.
4. Sur l'écran de connexion, choisir **Continuer sans compte**. L'analyse, l'historique et le rapport PDF fonctionnent sans serveur.

**Avec le serveur (comptes, synchronisation, mode kiné)**

1. Démarrer PostgreSQL 17 dans Docker. Le projet utilise un conteneur nommé `smartrehab-db`, exposé sur le port 5433 de la machine, avec une base `smartrehab` (et `smartrehab_test` pour les tests).
2. Renseigner les paramètres de connexion et la clé de signature JWT dans `backend/.env`. Ce fichier n'est pas versionné et ne doit jamais l'être.
3. Lancer l'API depuis `backend/` : `.\mvnw.cmd spring-boot:run` (Windows) ou `./mvnw spring-boot:run`. Elle écoute sur le port 8080 ; la santé du service est visible sur `/actuator/health`.
4. Rendre l'API joignable depuis le téléphone. En développement, l'application appelle l'adresse IP de l'ordinateur sur le réseau Wi-Fi local, définie à deux endroits : `API_BASE_URL` dans `app/build.gradle.kts` et le domaine autorisé en HTTP dans `app/src/main/res/xml/network_security_config.xml`. Si l'adresse change, modifier les deux. Le pare-feu doit autoriser le port 8080 sur le réseau privé.
5. Lancer l'application sur le téléphone, créer un compte patient, puis un compte kinésithérapeute (sur un autre appareil ou après déconnexion).

La version de production devra utiliser HTTPS : le HTTP en clair n'est autorisé que vers l'adresse de développement.

## Utilisation

**Patient**

1. Renseigner son nom et son côté à rééduquer dans **Mon profil**.
2. Pour être suivi par un kiné : saisir le code d'invitation reçu dans **Mon profil**, rubrique **Mon kiné**.
3. **Commencer une séance**, choisir le côté puis un exercice, et suivre le guide en quatre étapes.
4. Poser le téléphone sur un support stable à environ 2 mètres, puis **Commencer**.
5. Faire les répétitions. L'angle, le compteur et le retour d'amplitude s'affichent en direct.
6. **STOP** pour terminer : la séance est enregistrée si elle contient au moins une répétition, puis envoyée au serveur si un compte est connecté.
7. Dans **Historique**, filtrer par exercice, consulter la progression, supprimer une séance ou générer le **Rapport PDF**.

**Kinésithérapeute**

1. Créer un compte avec le rôle kinésithérapeute.
2. **Inviter un patient** : un code à 8 caractères s'affiche, valable 48 heures, à copier ou partager.
3. Une fois le patient lié, ouvrir sa fiche pour voir ses séances, son score et sa courbe de progression, avec filtres par exercice, côté et période.

Conseils pour de meilleurs résultats : éclairage de face, vêtements ajustés, une seule personne dans le champ, téléphone immobile.

## Tests

**Application** : les tests unitaires (`app/src/test/java`) couvrent le calcul d'angle (angle droit, jambe tendue, 45 degrés, symétrie, points confondus) et la machine à états de comptage (répétition complète, mouvement partiel, amplitude insuffisante, oscillations, angle moyen, réinitialisation, angle inversé). Lancement : `./gradlew testDebugUnitTest`.

Les tests instrumentés (`app/src/androidTest/java`, sur téléphone ou émulateur) vérifient le client réseau : connexion et lecture du profil (`ApiSmokeTest`), renouvellement automatique du jeton d'accès (`ApiRefreshTest`) et synchronisation d'une séance puis sa suppression (`ApiSyncTest`). Ils nécessitent le serveur démarré et un compte patient de développement.

**Backend** : 47 tests d'intégration (authentification, invitations, liaison, séances, progression, droits par rôle), exécutés avec MockMvc sur la base `smartrehab_test`. Lancement depuis `backend/` : `.\mvnw.cmd test` (Windows) ou `./mvnw test`.

## Confidentialité et sécurité

- Le flux caméra est analysé en direct sur le téléphone puis jeté : aucune image ni vidéo n'est enregistrée ni envoyée.
- Sans compte, les séances et le profil restent dans le stockage privé de l'application, sur le téléphone, et l'application n'envoie aucune donnée.
- Avec un compte patient, les résultats des séances (exercice, côté, date, durée, répétitions, angle moyen) sont envoyés au serveur. Elles ne sont visibles que par le patient et par les kinésithérapeutes qu'il a liés avec un code d'invitation. Le patient peut retirer un kiné à tout moment, ce qui coupe son accès.
- Le serveur est un serveur de développement : il ne faut pas y mettre de données réelles de patients.
- Les mots de passe sont hachés avec BCrypt. Les jetons d'accès durent 15 minutes ; les jetons de renouvellement sont stockés hachés côté serveur, à usage unique, et la réutilisation d'un ancien jeton révoque toutes les sessions du compte.
- Sur le téléphone, les jetons sont chiffrés avec une clé conservée dans l'Android Keystore.
- Les codes d'invitation sont à usage unique, expirent au bout de 48 heures, et les essais invalides sont limités (10 en 15 minutes).
- Le rapport PDF n'est partagé que sur action explicite de l'utilisateur, via la fenêtre de partage d'Android.
- L'application demande l'accès à la caméra et à internet (synchronisation). Le HTTP en clair est limité à l'adresse de développement.

Avant tout usage réel, il faudra un hébergement conforme à la réglementation sur les données de santé (RGPD, hébergeur certifié HDS en France), un consentement explicite du patient et un droit de suppression du compte et des données.

## Limites connues

- Mesure en deux dimensions avec une seule caméra : la précision dépend du placement, de la lumière et de vêtements ajustés.
- Les seuils d'amplitude sont indicatifs. Un professionnel de santé devrait pouvoir les ajuster selon le patient.
- La détection du squat repose sur le déplacement de la hanche et peut demander un réglage selon la distance à la caméra.
- Des répétitions très rapides peuvent être manquées (modèle léger exécuté sur le processeur).
- Le serveur n'est pas encore hébergé en ligne : la synchronisation ne fonctionne que sur le réseau local du développeur.
- Pas de vérification d'adresse e-mail, de réinitialisation de mot de passe ni de suppression de compte depuis l'application.
- Si le jeton de renouvellement est refusé (expiré ou révoqué), la session est fermée et il faut se reconnecter.
- Un compte kinésithérapeute ne peut pas encore régler les seuils d'un patient ni lui assigner des exercices.

## Feuille de route

- [x] Version 1.0 : application mobile complète (analyse, comptage, historique, rapport PDF)
- [x] Version 2 : backend Spring Boot et PostgreSQL, authentification, comptes patient et kinésithérapeute
- [x] Version 2 : synchronisation des séances (hors ligne, idempotente) et suppression répercutée
- [x] Version 2 : liaison patient et kiné par code d'invitation, tableau de bord du kiné dans l'application
- [ ] Hébergement du serveur en ligne en HTTPS, base de données gérée
- [ ] Conformité données de santé : consentement, suppression de compte, hébergeur HDS
- [ ] Modèle TensorFlow Lite pour évaluer la qualité du mouvement (angles, vitesse, stabilité)
- [ ] Autres exercices et réglage des seuils par le praticien
- [ ] Programmes d'exercices assignés par le kiné et rappels

## Avertissement

Outil de suivi personnel. Ce n'est pas un dispositif médical et il ne remplace pas l'avis d'un professionnel de santé.

## Auteur

Steven Divin Iteriteka, GitHub : [stevendivin](https://github.com/stevendivin)