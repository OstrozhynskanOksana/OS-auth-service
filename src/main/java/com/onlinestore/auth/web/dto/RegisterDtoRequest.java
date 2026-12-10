package com.onlinestore.auth.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.onlinestore.auth.web.annotation.ValidPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;

public record RegisterDtoRequest(@Schema(example = "user@example.com")
                                 @NotBlank(message = "must not be blank")
                                 @Email(message = "must be a valid email")
                                 @Size(max = 255, message = "must be at most 255 characters")
                                 String email,

                                 @Schema(description = "At least 8 characters, at most 72 bytes; "
                                         + "must contain a digit, a lowercase and an uppercase "
                                         + "letter and a special character",
                                         example = "Password123!")
                                 @ValidPassword
                                 String password) {

    @JsonIgnore
    @AssertTrue(message = "password must be at most 72 bytes")
    public boolean isPasswordWithinLimit() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
