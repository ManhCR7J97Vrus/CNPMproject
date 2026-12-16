package com.warehouse.security;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;

public class JwtAuthFilter extends BearerTokenAuthenticationFilter {
    public JwtAuthFilter(AuthenticationManager manager) {
        super(manager);
    }
}
