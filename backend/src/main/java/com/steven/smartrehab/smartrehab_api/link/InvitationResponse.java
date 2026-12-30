package com.steven.smartrehab.smartrehab_api.link;

import java.time.Instant;

public record InvitationResponse(String code, Instant expiresAt) {
}