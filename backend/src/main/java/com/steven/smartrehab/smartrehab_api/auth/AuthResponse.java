package com.steven.smartrehab.smartrehab_api.auth;

import com.steven.smartrehab.smartrehab_api.user.UserResponse;

public record AuthResponse(UserResponse user, String accessToken, String refreshToken) {
}