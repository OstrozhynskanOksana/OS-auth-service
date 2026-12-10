package com.onlinestore.auth.web.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

class RegisterDtoRequestTest {
    private static final List<String> BAD_PASSWORD = List.of(
            "123aaaaaaaaaa", "1ab", "b&Aaaaaaaaaaa", "&^(aaaaaaa)");
    private static final List<String> GOOD_PASSWORD = List.of("1Aa&sdfghjk", "Password45#");

    @ParameterizedTest
    @FieldSource("BAD_PASSWORD")
    @NullAndEmptySource
    void rejectBadPassword(String password) {
        assertThat(isValid(password)).isFalse();
    }

    @ParameterizedTest
    @FieldSource("GOOD_PASSWORD")
    void acceptGoodPassword(String password) {
        assertThat(isValid(password)).isTrue();
    }

    @Test
    void acceptsPasswordOf72Bytes() {
        assertThat(isValid("Aa1!" + "a".repeat(68))).isTrue();
    }

    @Test
    void countsBytesInsteadOfCharacters() {
        // 39 characters, but 74 bytes in UTF-8
        assertThat(isValid("Aa1!" + "я".repeat(35))).isFalse();
    }

    private static boolean isValid(String password) {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            return validator.validate(new RegisterDtoRequest("user@example.com", password))
                    .isEmpty();
        }
    }
}
