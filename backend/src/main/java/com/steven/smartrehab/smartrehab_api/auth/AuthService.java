package com.steven.smartrehab.smartrehab_api.auth;

import com.steven.smartrehab.smartrehab_api.error.ApiException;
import com.steven.smartrehab.smartrehab_api.user.User;
import com.steven.smartrehab.smartrehab_api.user.UserRepository;
import com.steven.smartrehab.smartrehab_api.user.UserResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        // sert a garder le meme temps de reponse quand l'e-mail n'existe pas
        this.dummyHash = passwordEncoder.encode("mot-de-passe-factice");
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = User.normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw emailAlreadyUsed();
        }
        User user = new User(
                email,
                passwordEncoder.encode(request.password()),
                request.displayName().trim(),
                request.role());
        try {
            user = users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw emailAlreadyUsed();
        }
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = User.normalizeEmail(request.email());
        User user = users.findByEmail(email).orElse(null);
        String hash = user != null ? user.getPasswordHash() : dummyHash;
        boolean passwordOk = passwordEncoder.matches(request.password(), hash);
        if (user == null || !passwordOk) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                    "Identifiants incorrects.");
        }
        return toResponse(user);
    }

    private AuthResponse toResponse(User user) {
        return new AuthResponse(UserResponse.from(user), tokenService.createAccessToken(user));
    }

    private ApiException emailAlreadyUsed() {
        return new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_USED",
                "Cette adresse e-mail est déjà utilisée.");
    }
}