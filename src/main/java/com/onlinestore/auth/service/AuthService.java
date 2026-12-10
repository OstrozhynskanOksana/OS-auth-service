package com.onlinestore.auth.service;

import com.onlinestore.auth.data.OutboxEventRepository;
import com.onlinestore.auth.data.UserRepository;
import com.onlinestore.auth.data.entity.AuthProvider;
import com.onlinestore.auth.data.entity.UserEntity;
import com.onlinestore.auth.service.event.UserRegisteredEvent;
import com.onlinestore.auth.service.exceptions.EmailAlreadyExistsException;
import com.onlinestore.auth.service.exceptions.InvalidCredentialsException;
import com.onlinestore.auth.service.security.JwtService;
import com.onlinestore.auth.web.dto.AuthDtoResponse;
import com.onlinestore.auth.web.dto.LoginDtoRequest;
import com.onlinestore.auth.web.dto.RegisterDtoRequest;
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
    private final OutboxEventRepository outboxEventRepository;

    @Transactional
    public AuthDtoResponse register(RegisterDtoRequest request) {
        UserEntity entity = new UserEntity();
        entity.setEmail(normalizeEmail(request.email()));
        entity.setPassword(passwordEncoder.encode(request.password()));

        UserEntity saved = saveAndPublishNewUser(entity);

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
    public UserEntity findOrRegisterOauth2User(String email, String providerId) {
        return userRepository.findByProviderAndProviderId(AuthProvider.GOOGLE, providerId)
                .orElseGet(() -> registerOauth2User(email, providerId));
    }

    private UserEntity registerOauth2User(String email, String providerId) {
        UserEntity entity = new UserEntity();
        entity.setEmail(normalizeEmail(email));
        entity.setProvider(AuthProvider.GOOGLE);
        entity.setProviderId(providerId);

        return saveAndPublishNewUser(entity);
    }

    private UserEntity saveAndPublishNewUser(UserEntity entity) {
        if (userRepository.existsByEmail(entity.getEmail())) {
            log.warn("Registration rejected: email already exists, provider={}",
                    entity.getProvider());
            throw new EmailAlreadyExistsException();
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
        } catch (DataIntegrityViolationException exception) {
            log.warn("Registration rejected: unique constraint violated, provider={}",
                    entity.getProvider(), exception);
            throw new EmailAlreadyExistsException();
        }
    }

    private static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
