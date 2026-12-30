package com.steven.smartrehab.smartrehab_api.link;

import java.time.Instant;
import java.util.UUID;

// Resultat interne des requetes de liste : l'autre personne du lien.
public record LinkedUser(UUID id, String displayName, Instant linkedAt) {
}