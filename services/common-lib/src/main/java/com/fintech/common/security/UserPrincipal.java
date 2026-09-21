package com.fintech.common.security;

import java.util.Set;

public record UserPrincipal(String id, String email, Set<String> roles) {
}
