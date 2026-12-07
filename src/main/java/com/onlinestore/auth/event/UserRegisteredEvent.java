package com.onlinestore.auth.event;

import com.onlinestore.auth.entity.AuthProvider;
import java.time.Instant;

public record UserRegisteredEvent(Long userId,
                                  String email,
                                  AuthProvider provider,
                                  Instant createdAt) {
}
