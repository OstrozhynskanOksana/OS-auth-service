package com.onlinestore.auth.service;

import com.onlinestore.auth.dto.AuthDtoResponse;
import com.onlinestore.auth.dto.LoginDtoRequest;
import com.onlinestore.auth.dto.RegisterDtoRequest;
import com.onlinestore.auth.entity.AuthProvider;
import com.onlinestore.auth.entity.UserEntity;
import com.onlinestore.auth.event.UserRegisteredEvent;
import com.onlinestore.auth.exception.EmailAlreadyExistsException;
import com.onlinestore.auth.exception.InvalidCredentialsException;
import com.onlinestore.auth.repository.UserRepository;
import com.onlinestore.auth.security.JwtService;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public AuthDtoResponse register(RegisterDtoRequest request) {
        UserEntity entity = new UserEntity();
        entity.setEmail(normalizeEmail(request.email()));
        entity.setPassword(passwordEncoder.encode(request.password()));

        UserEntity saved = saveNewUser(entity);

        return new AuthDtoResponse(saved.getEmail(), jwtService.generateToken(saved));
    }

    @Transactional(readOnly = true)
    public AuthDtoResponse login(LoginDtoRequest request) {
        UserEntity entity = userRepository.findByEmail(normalizeEmail(request.email()))
                .orElseThrow(() -> {
                    log.warn("Login failed: unknown email");
                    return new InvalidCredentialsException();
                });

        if (entity.getPassword() == null
                || !passwordEncoder.matches(request.password(), entity.getPassword())) {
            log.warn("Login failed: wrong password for userId={}", entity.getId());
            throw new InvalidCredentialsException();
        }

        log.info("User logged in: userId={}", entity.getId());
        return new AuthDtoResponse(entity.getEmail(), jwtService.generateToken(entity));
    }

    @Transactional
    public UserEntity processOauth2User(String email, String providerId) {
        return userRepository.findByProviderAndProviderId(AuthProvider.GOOGLE, providerId)
                .orElseGet(() -> registerOauth2User(email, providerId));
    }

    private UserEntity registerOauth2User(String email, String providerId) {
        UserEntity entity = new UserEntity();
        entity.setEmail(normalizeEmail(email));
        entity.setProvider(AuthProvider.GOOGLE);
        entity.setProviderId(providerId);

        return saveNewUser(entity);
    }

    private UserEntity saveNewUser(UserEntity entity) {
        if (userRepository.existsByEmail(entity.getEmail())) {
            log.info("Registration rejected: email already exists, provider={}",
                    entity.getProvider());
            throw new EmailAlreadyExistsException(entity.getEmail());
        }

        try {
            UserEntity saved = userRepository.save(entity);
            eventPublisher.publishEvent(new UserRegisteredEvent(
                    saved.getId(),
                    saved.getEmail(),
                    saved.getProvider(),
                    saved.getCreatedAt()));
            log.info("User registered: userId={}, provider={}",
                    saved.getId(), saved.getProvider());
            return saved;
        } catch (DataIntegrityViolationException ex) {
            log.warn("Registration rejected: unique constraint violated, provider={}",
                    entity.getProvider(), ex);
            throw new EmailAlreadyExistsException(entity.getEmail());
        }
    }

    private static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
