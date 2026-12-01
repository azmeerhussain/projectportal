/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * T1 (CWE-770): fixed-window request budget per caller. Runs after bearer-token authentication, so authenticated
 * callers are keyed by their token {@code sub} and anonymous requests by client address. Over-budget requests get
 * 429 with {@code Retry-After}. Stale windows are evicted so the map cannot grow without bound.
 */
public class RateLimitFilter extends OncePerRequestFilter
{
    private static final Logger LOG = LoggerFactory.getLogger( RateLimitFilter.class );
    private static final long WINDOW_MILLIS = 60_000;
    private static final int EVICTION_THRESHOLD = 10_000;

    private final int requestsPerWindow;
    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public RateLimitFilter( int requestsPerWindow, Clock clock )
    {
        if ( requestsPerWindow < 1 )
        {
            throw new IllegalStateException( "Rate limit must be at least 1 request per minute" );
        }
        this.requestsPerWindow = requestsPerWindow;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal( HttpServletRequest request, HttpServletResponse response, FilterChain chain )
            throws ServletException, IOException
    {
        long now = clock.millis();
        long windowStart = now - (now % WINDOW_MILLIS);
        String key = callerKey( request );
        Window window = windows.compute( key, ( ignored, current ) ->
                current == null || current.start != windowStart
                        ? new Window( windowStart, 1 )
                        : new Window( windowStart, current.count + 1 ) );
        evictStaleWindows( windowStart );

        if ( window.count > requestsPerWindow )
        {
            if ( window.count == requestsPerWindow + 1 )
            {
                LOG.warn( "Rate limit exceeded for {}", LogSanitizer.clean( key ) );
            }
            long retryAfterSeconds = Math.max( 1, (windowStart + WINDOW_MILLIS - now + 999) / 1000 );
            response.setStatus( HttpStatus.TOO_MANY_REQUESTS.value() );
            response.setHeader( HttpHeaders.RETRY_AFTER, Long.toString( retryAfterSeconds ) );
            response.setContentType( MediaType.APPLICATION_JSON_VALUE );
            response.getWriter().write( "{\"status\":429,\"error\":\"Too Many Requests\"}" );
            return;
        }
        chain.doFilter( request, response );
    }

    private void evictStaleWindows( long currentWindowStart )
    {
        if ( windows.size() > EVICTION_THRESHOLD )
        {
            windows.entrySet().removeIf( entry -> entry.getValue().start != currentWindowStart );
        }
    }

    private static String callerKey( HttpServletRequest request )
    {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if ( authentication instanceof JwtAuthenticationToken jwt && jwt.isAuthenticated() )
        {
            return "sub:" + jwt.getToken().getSubject();
        }
        return "addr:" + request.getRemoteAddr();
    }

    private record Window( long start, int count )
    {
    }
}
