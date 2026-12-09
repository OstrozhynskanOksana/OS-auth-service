package com.onlinestore.auth.web.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;

class RegisterDtoRequestTest {

    @Test
    void acceptsPasswordOf72Bytes() {
        assertThat(isValid("a".repeat(72))).isTrue();
    }

    @Test
    void countsBytesInsteadOfCharacters() {

        assertThat(isValid("я".repeat(37))).isFalse();
    }

    private static boolean isValid(String password) {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            return validator.validate(new RegisterDtoRequest("user@example.com", password))
                    .isEmpty();
        }
    }
}
