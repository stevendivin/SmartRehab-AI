package com.steven.smartrehab.smartrehab_api.auth;

import com.steven.smartrehab.smartrehab_api.error.ApiException;
import com.steven.smartrehab.smartrehab_api.user.User;
import com.steven.smartrehab.smartrehab_api.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(RegisterRequest request) {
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
            return users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // deux inscriptions simultanees avec la meme adresse
            throw emailAlreadyUsed();
        }
    }

    private ApiException emailAlreadyUsed() {
        return new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_USED",
                "Cette adresse e-mail est déjà utilisée.");
    }
}