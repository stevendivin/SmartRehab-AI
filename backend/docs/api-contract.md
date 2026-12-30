# SmartRehab AI : contrat d'API (V2)

Ce document décrit l'API réellement implémentée par le backend (47 tests d'intégration verts).
Il sert de référence pour l'application Android.

## Conventions générales

- Base : `/api/v1`. Format : JSON, encodage UTF-8.
- Dates et heures : ISO 8601 en UTC (`2026-12-01T10:00:00Z`). Les dates seules (progression) sont au format `AAAA-MM-JJ`, en UTC.
- Identifiants : UUID, sauf les exercices (`knee_flexion`, `arm_raise`, `squat`, `leg_raise`).
- Authentification : en-tête `Authorization: Bearer <accessToken>` sur toutes les routes sauf celles marquées « publique ».
- Rôles : `PATIENT` et `THERAPIST`. Les routes `/patient/**` sont réservées aux patients, les routes `/therapist/**` aux kinés. Un mauvais rôle reçoit `403 FORBIDDEN`.
- Jetons : accessToken valable 15 minutes (JWT). refreshToken valable 30 jours, à usage unique (rotation).

## Format des erreurs

Toutes les erreurs ont la même forme :

```json
{ "status": 409, "code": "EMAIL_ALREADY_USED", "message": "Cet email est déjà utilisé." }
```

| Statut | Code | Cas |
|---|---|---|
| 400 | VALIDATION_ERROR | Champ manquant ou invalide, période de progression incorrecte, `correctReps + incorrectReps != totalReps` |
| 400 | UNKNOWN_EXERCISE | `exerciseId` inexistant lors de l'envoi d'une séance |
| 400 | INVITATION_INVALID | Code d'invitation inconnu, expiré ou déjà utilisé |
| 401 | INVALID_CREDENTIALS | Email ou mot de passe incorrect (message toujours identique) |
| 401 | UNAUTHORIZED | Jeton absent, invalide ou expiré ; refreshToken invalide, expiré ou révoqué |
| 403 | FORBIDDEN | Rôle insuffisant pour cette route |
| 404 | PATIENT_NOT_FOUND | Patient inexistant ou non lié à ce kiné |
| 404 | LINK_NOT_FOUND | Lien patient/kiné inexistant |
| 404 | SESSION_NOT_FOUND | Séance inexistante ou appartenant à un autre patient |
| 409 | EMAIL_ALREADY_USED | Inscription avec un email existant |
| 409 | ALREADY_LINKED | Le patient est déjà lié à ce kiné |
| 409 | SESSION_ID_CONFLICT | L'identifiant de séance appartient à un autre patient |
| 429 | TOO_MANY_ATTEMPTS | 10 codes d'invitation invalides en 15 minutes |

## Santé

### GET /actuator/health (publique)

Réponse `200` : `{ "status": "UP" }` (aucun détail).

## Authentification

### POST /auth/register (publique)

```json
{ "email": "jean@example.com", "password": "motdepasse123", "displayName": "Jean", "role": "PATIENT" }
```

- Email : 254 caractères maximum, converti en minuscules.
- Mot de passe : de 10 à 72 caractères (limite de BCrypt).
- `displayName` : 80 caractères maximum. `role` : `PATIENT` ou `THERAPIST`.
- Réponse `201` :

```json
{
  "user": { "id": "uuid", "email": "jean@example.com", "displayName": "Jean", "role": "PATIENT" },
  "accessToken": "...",
  "refreshToken": "..."
}
```

- Erreurs : `400 VALIDATION_ERROR`, `409 EMAIL_ALREADY_USED`.

### POST /auth/login (publique)

Corps : `{ "email": "...", "password": "..." }`. Réponse `200` : même forme que l'inscription.
Erreur : `401 INVALID_CREDENTIALS`.

### POST /auth/refresh (publique)

Corps : `{ "refreshToken": "..." }`. Réponse `200` : nouvelle paire de jetons (même forme que le login).
L'ancien refreshToken est révoqué. Rejouer un refreshToken déjà utilisé renvoie `401 UNAUTHORIZED` et révoque tous les jetons de l'utilisateur : il doit se reconnecter.

### POST /auth/logout (publique)

Corps : `{ "refreshToken": "..." }`. Réponse `204`.

### GET /me

Réponse `200` : l'objet `user` (id, email, displayName, role).

## Exercices

### GET /exercises (tout utilisateur connecté)

```json
[
  { "id": "arm_raise", "name": "Élévation du bras" },
  { "id": "knee_flexion", "name": "Flexion du genou" },
  { "id": "leg_raise", "name": "Élévation de jambe" },
  { "id": "squat", "name": "Squat" }
]
```

## Liaison patient et kiné

### POST /therapist/invitations (kiné)

Crée un code d'invitation de 8 caractères (lettres majuscules sans I, O ni 0, 1, plus chiffres 2 à 9), valable 48 heures, à usage unique.
Réponse `201` : `{ "code": "K7M2QX9P", "expiresAt": "2026-12-02T10:00:00Z" }`.

### POST /patient/links (patient)

Corps : `{ "code": "k7m2qx9p" }` (insensible à la casse, espaces retirés).
Réponse `201` : `{ "therapistId": "uuid", "displayName": "Dr Martin" }`.

- `400 INVITATION_INVALID` : code inconnu, expiré ou déjà utilisé.
- `409 ALREADY_LINKED` : le lien existe déjà (le code n'est pas consommé).
- `429 TOO_MANY_ATTEMPTS` : après 10 codes invalides en 15 minutes. Le compteur est en mémoire (remis à zéro au redémarrage du serveur) et se réinitialise après un succès.

### GET /patient/therapists (patient)

Réponse `200` : `[ { "therapistId": "uuid", "displayName": "Dr Martin", "linkedAt": "..." } ]`, du plus récent au plus ancien.

### DELETE /patient/therapists/{therapistId} (patient)

Supprime le lien. Réponse `204`. `404 LINK_NOT_FOUND` si le lien n'existe pas. Pour se relier de nouveau, il faut une nouvelle invitation.

### GET /therapist/patients (kiné)

```json
[
  {
    "patientId": "uuid",
    "displayName": "Jean",
    "linkedAt": "2026-12-01T09:00:00Z",
    "sessionCount": 12,
    "lastSessionAt": "2026-12-03T10:00:00Z",
    "score": 74
  }
]
```

`score` : pourcentage entier de répétitions correctes sur les 10 dernières séances. `lastSessionAt` et `score` valent `null` sans séance.

## Séances

Une séance est immuable : une fois enregistrée, elle n'est ni modifiée ni remplacée.

### PUT /patient/sessions/{id} (patient)

L'identifiant `id` est un UUID généré par l'application. La requête est idempotente.

```json
{
  "exerciseId": "knee_flexion",
  "side": "left",
  "startedAt": "2026-12-01T10:00:00Z",
  "durationSeconds": 60,
  "totalReps": 10,
  "correctReps": 8,
  "incorrectReps": 2,
  "averageAngle": 92.5
}
```

- `side` : `left` ou `right`. `durationSeconds` de 0 à 86400. Compteurs de 0 à 10000. `averageAngle` : de 0 à 180, optionnel.
- `correctReps + incorrectReps` doit être égal à `totalReps`.
- Réponse `201` à la première réception, `200` si la même séance est renvoyée (la séance déjà enregistrée est retournée, sans doublon). Corps : la séance avec son `id`.
- Erreurs : `400 VALIDATION_ERROR`, `400 UNKNOWN_EXERCISE`, `409 SESSION_ID_CONFLICT`.

### GET /patient/sessions?exerciseId=&limit= (patient)

Mes séances, de la plus récente à la plus ancienne. `limit` : 50 par défaut, 200 maximum. `exerciseId` est optionnel.

### DELETE /patient/sessions/{id} (patient)

Réponse `204`. `404 SESSION_NOT_FOUND` si la séance n'existe pas ou n'appartient pas au patient.

### GET /therapist/patients/{patientId}/sessions?exerciseId=&limit= (kiné)

Mêmes paramètres et même format que côté patient. `404 PATIENT_NOT_FOUND` si le patient n'est pas lié à ce kiné.

## Progression

### GET /patient/progress?exerciseId=&side=&from=&to= (patient)
### GET /therapist/patients/{patientId}/progress?exerciseId=&side=&from=&to= (kiné)

- `from` et `to` : dates `AAAA-MM-JJ` (UTC), `to` inclus. Par défaut : les 30 derniers jours jusqu'à aujourd'hui. Maximum 366 jours.
- `exerciseId` et `side` sont des filtres optionnels.
- Erreurs : `400 VALIDATION_ERROR` (période incorrecte, plus de 366 jours, `side` invalide), `404 PATIENT_NOT_FOUND` (côté kiné).

Réponse `200` :

```json
{
  "from": "2026-12-01",
  "to": "2026-12-03",
  "summary": {
    "sessionCount": 3, "totalReps": 30, "correctReps": 24,
    "correctRate": 80.0, "averageAngle": 90.0
  },
  "points": [
    { "date": "2026-12-01", "sessionCount": 2, "totalReps": 20, "correctReps": 14,
      "correctRate": 70.0, "averageAngle": 85.0 },
    { "date": "2026-12-02", "sessionCount": 0, "totalReps": 0, "correctReps": 0,
      "correctRate": null, "averageAngle": null },
    { "date": "2026-12-03", "sessionCount": 1, "totalReps": 10, "correctReps": 10,
      "correctRate": 100.0, "averageAngle": 100.0 }
  ]
}
```

- Un point par jour UTC de la période, y compris les jours sans séance.
- `correctRate` : pourcentage de répétitions correctes, arrondi à une décimale, `null` sans répétition.
- `averageAngle` : moyenne des angles moyens des séances, arrondie à une décimale, `null` si aucun angle.
