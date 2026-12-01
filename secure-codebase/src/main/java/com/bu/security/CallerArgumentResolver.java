/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.security;

import org.springframework.core.MethodParameter;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * C3: resolves a {@link Caller} controller argument from the validated JWT only. The subject is the token's
 * {@code sub}; roles are the {@code roles} claim, mapped to {@code ROLE_*} authorities by the security config.
 */
public class CallerArgumentResolver implements HandlerMethodArgumentResolver
{
    static final String ROLE_PREFIX = "ROLE_";

    @Override
    public boolean supportsParameter( MethodParameter parameter )
    {
        return Caller.class.equals( parameter.getParameterType() );
    }

    @Override
    public Caller resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory
    )
    {
        return fromAuthentication( SecurityContextHolder.getContext().getAuthentication() );
    }

    static Caller fromAuthentication( Authentication authentication )
    {
        if ( !(authentication instanceof JwtAuthenticationToken jwtAuthentication) || !authentication.isAuthenticated() )
        {
            throw new AuthenticationCredentialsNotFoundException( "Bearer token required" );
        }
        Set<String> roles = jwtAuthentication.getAuthorities().stream()
                .map( GrantedAuthority::getAuthority )
                .filter( authority -> authority.startsWith( ROLE_PREFIX ) )
                .map( authority -> authority.substring( ROLE_PREFIX.length() ) )
                .collect( Collectors.toUnmodifiableSet() );
        return new Caller( jwtAuthentication.getToken().getSubject(), roles );
    }
}
