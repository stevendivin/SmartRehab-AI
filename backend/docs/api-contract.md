# Contrat d'API SmartRehab AI, version 1

Base : `/api/v1`. Format : JSON, UTF-8. Dates : ISO 8601 en UTC.
Authentification : en-tête `Authorization: Bearer <accessToken>` sauf pour `/auth/*`.

## Rôles et règles d'accès

- `PATIENT` : accède uniquement à ses propres données.
- `THERAPIST` : accède uniquement aux données des patients liés à lui. Pour un patient non lié, l'API répond 404.
- Le patient peut rompre un lien à tout moment, ce qui retire immédiatement l'accès du kiné.

## Authentification

| Méthode | Chemin | Rôle | Description |
|---|---|---|---|
| POST | /auth/register | public | Crée un compte, retourne les jetons |
| POST | /auth/login | public | Connexion, retourne les jetons |
| POST | /auth/refresh | public | Échange un refresh token contre de nouveaux jetons (rotation) |
| POST | /auth/logout | connecté | Révoque le refresh token |
| GET | /me | connecté | Profil du compte connecté |

Jetons : access token JWT valable 15 minutes, refresh token valable 30 jours, renouvelé à chaque usage et stocké haché côté serveur.

Inscription :

```json
{ "email": "jean@example.com", "password": "au moins 10 caracteres", "displayName": "Jean", "role": "PATIENT" }
```

Réponse (inscription et connexion) :

```json
{
  "user": { "id": "uuid", "email": "jean@example.com", "displayName": "Jean", "role": "PATIENT" },
  "accessToken": "jwt",
  "refreshToken": "opaque"
}
```

Règles : e-mail converti en minuscules, mot de passe de 10 caractères minimum, nom affiché de 1 à 80 caractères.

## Exercices

| Méthode | Chemin | Rôle | Description |
|---|---|---|---|
| GET | /exercises | connecté | Liste des exercices disponibles |

La liste est lue dans la table `exercises` (4 exercices au départ). Elle est identique pour tous les comptes.

Réponse :

```json
[
  { "id": "knee_flexion", "name": "Flexion du genou" },
  { "id": "arm_raise", "name": "Élévation du bras" },
  { "id": "squat", "name": "Squat" },
  { "id": "leg_raise", "name": "Élévation de jambe" }
]
```

Les identifiants (`id`) sont ceux utilisés dans `exerciseId` pour les séances et la progression.

## Liens patient et kiné

| Méthode | Chemin | Rôle | Description |
|---|---|---|---|
| POST | /therapist/invitations | THERAPIST | Génère un code d'invitation à usage unique, valable 48 h |
| GET | /therapist/patients | THERAPIST | Liste des patients liés, avec un résumé |
| POST | /patient/links | PATIENT | Saisit un code d'invitation et se lie au kiné |
| GET | /patient/therapists | PATIENT | Liste des kinés liés |
| DELETE | /patient/therapists/{therapistId} | PATIENT | Rompt le lien (204) |

Invitation : réponse `{ "code": "K7M4XQ2P", "expiresAt": "2026-10-28T14:00:00Z" }`. Code de 8 caractères sans lettres ambiguës (pas de 0, O, 1, I).

Liaison : requête `{ "code": "K7M4XQ2P" }`, réponse `{ "therapistId": "uuid", "displayName": "Dr Martin" }`.

Élément de `GET /therapist/patients` :

```json
{
  "patientId": "uuid",
  "displayName": "Jean",
  "linkedAt": "2026-10-26T13:00:00Z",
  "sessionCount": 18,
  "lastSessionAt": "2026-10-26T12:30:00Z",
  "score": 95
}
```

`score` : pourcentage de répétitions correctes sur les 10 dernières séances, même définition que l'accueil de l'application. `null` si aucune séance.

## Séances

| Méthode | Chemin | Rôle | Description |
|---|---|---|---|
| PUT | /sessions/{id} | PATIENT | Crée une séance avec l'UUID choisi par le téléphone (idempotent) |
| GET | /sessions | PATIENT | Ses séances |
| DELETE | /sessions/{id} | PATIENT | Supprime une de ses séances (204) |
| GET | /therapist/patients/{patientId}/sessions | THERAPIST | Séances d'un patient lié |

Filtres de lecture : `exerciseId`, `from`, `to` (dates ISO), `limit` (200 par défaut, 500 maximum). Tri : `startedAt` décroissant.

Corps de `PUT /sessions/{id}` :

```json
{
  "exerciseId": "knee_flexion",
  "side": "left",
  "startedAt": "2026-10-26T13:05:12Z",
  "durationSeconds": 184,
  "totalReps": 15,
  "correctReps": 13,
  "incorrectReps": 2,
  "averageAngle": 96.4
}
```

- Création : 201. Même identifiant déjà enregistré pour le même patient : 200 sans modification (une séance est immuable). Identifiant appartenant à un autre compte : 409.
- Validations : `exerciseId` connu, `side` égal à `left` ou `right`, `correctReps + incorrectReps = totalReps`, `averageAngle` entre 0 et 180 ou `null`.
- Lecture : la réponse reprend ces champs, plus `id` et `patientId`.

## Progression

| Méthode | Chemin | Rôle | Description |
|---|---|---|---|
| GET | /progress | PATIENT | Évolution de ses séances, un point par jour |
| GET | /therapist/patients/{patientId}/progress | THERAPIST | Même évolution pour un patient lié |

Paramètres (tous facultatifs) :

- `exerciseId` : un seul exercice. Sans ce paramètre, tous les exercices sont regroupés.
- `side` : `left` ou `right`. Sans ce paramètre, les deux côtés sont regroupés.
- `from`, `to` : dates `AAAA-MM-JJ`, bornes incluses. Par défaut : les 30 derniers jours. Intervalle maximum : 366 jours.

Les jours sont découpés en UTC. Les jours sans séance n'apparaissent pas. Les points sont triés par date croissante, pour alimenter directement un graphique.

Réponse :

```json
{
  "from": "2026-12-01",
  "to": "2026-12-30",
  "summary": {
    "sessionCount": 12,
    "totalReps": 168,
    "correctReps": 141,
    "correctRate": 83.9,
    "averageAngle": 98.2
  },
  "points": [
    {
      "date": "2026-12-28",
      "sessionCount": 2,
      "totalReps": 30,
      "correctReps": 26,
      "correctRate": 86.7,
      "averageAngle": 97.1
    }
  ]
}
```

- `correctRate` : `correctReps / totalReps` en pourcentage, arrondi à une décimale. `null` si `totalReps` vaut 0.
- `averageAngle` : moyenne des angles moyens des séances, pondérée par `totalReps`. `null` si aucune séance du jour n'a d'angle.
- Sans séance sur la période : `summary` avec des compteurs à 0, des taux à `null`, et `points` vide.
- Erreurs : 400 `VALIDATION_ERROR` si `from` est après `to`, si l'intervalle dépasse 366 jours, si `exerciseId` est inconnu ou si `side` est invalide.

## Erreurs

Format unique :

```json
{ "status": 409, "code": "EMAIL_ALREADY_USED", "message": "Cette adresse e-mail est déjà utilisée." }
```

| HTTP | code |
|---|---|
| 400 | VALIDATION_ERROR, INVITATION_INVALID (inconnu, expiré ou déjà utilisé) |
| 401 | UNAUTHORIZED, INVALID_CREDENTIALS |
| 403 | FORBIDDEN (mauvais rôle) |
| 404 | NOT_FOUND (inclut un patient non lié) |
| 409 | EMAIL_ALREADY_USED, ALREADY_LINKED, SESSION_ID_CONFLICT |

Un message d'erreur de connexion ne dit jamais si c'est l'e-mail ou le mot de passe qui est faux.