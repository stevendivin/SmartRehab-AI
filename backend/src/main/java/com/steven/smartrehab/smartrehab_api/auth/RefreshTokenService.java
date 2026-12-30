package com.steven.smartrehab.smartrehab_api.auth;

import com.steven.smartrehab.smartrehab_api.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private static final Duration TTL = Duration.ofDays(30);

    private final SecureRandom random = new SecureRandom();
    private final RefreshTokenRepository tokens;

    public RefreshTokenService(RefreshTokenRepository tokens) {
        this.tokens = tokens;
    }

    /** Cree un refresh token, stocke son hachage et retourne la valeur en clair (une seule fois). */
    @Transactional
    public String issue(UUID userId) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.save(new RefreshToken(userId, hash(raw), Instant.now().plus(TTL)));
        return raw;
    }

    /**
     * Consomme un refresh token (rotation) et retourne l'identifiant du compte.
     * Si un token deja utilise est presente, on le considere vole et on revoque
     * toutes les sessions du compte. noRollbackFor garde cette revocation en base
     * malgre l'exception.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public UUID consume(String raw) {
        Instant now = Instant.now();
        RefreshToken token = tokens.findByTokenHash(hash(raw)).orElseThrow(RefreshTokenService::invalid);
        if (token.getRevokedAt() != null) {
            tokens.revokeAllForUser(token.getUserId(), now);
            throw invalid();
        }
        if (token.getExpiresAt().isBefore(now)) {
            throw invalid();
        }
        if (tokens.revokeIfActive(token.getId(), now) == 0) {
            // utilise au meme instant par une autre requete
            tokens.revokeAllForUser(token.getUserId(), now);
            throw invalid();
        }
        return token.getUserId();
    }

    /** Revoque un token, seulement s'il appartient au compte indique. */
    @Transactional
    public void revoke(UUID userId, String raw) {
        tokens.findByTokenHash(hash(raw))
                .filter(t -> t.getUserId().equals(userId))
                .ifPresent(t -> tokens.revokeIfActive(t.getId(), Instant.now()));
    }

    private static String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static ApiException invalid() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                "Refresh token invalide ou expiré.");
    }
}