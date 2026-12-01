/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service;

import com.bu.Application;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * C1, C7: the service refuses to start without its encryption key or a token verification key.
 */
class StartupRefusalFunctionalTest
{
    @Test
    void refusesToStartWithoutEncryptionKey()
    {
        assertThatThrownBy( () -> start( "--MANUSCRIPT_ENCRYPTION_KEY=" ) )
                .satisfies( failure -> assertRootMessage( failure, "MANUSCRIPT_ENCRYPTION_KEY is required" ) );
    }

    @Test
    void refusesToStartWithShortEncryptionKey()
    {
        assertThatThrownBy( () -> start( "--MANUSCRIPT_ENCRYPTION_KEY=c2hvcnQ=" ) )
                .satisfies( failure -> assertRootMessage( failure, "exactly 32 bytes" ) );
    }

    @Test
    void refusesToStartWithoutTokenVerificationKey()
    {
        assertThatThrownBy( () -> start( "--JWT_PUBLIC_KEY=" ) )
                .satisfies( failure -> assertRootMessage( failure, "JWT_JWK_SET_URI or JWT_PUBLIC_KEY" ) );
    }

    private static void start( String override )
    {
        new SpringApplicationBuilder( Application.class )
                .profiles( "test" )
                .run( "--server.port=0", override )
                .close();
    }

    private static void assertRootMessage( Throwable failure, String expected )
    {
        Throwable root = failure;
        while ( root.getCause() != null )
        {
            root = root.getCause();
        }
        assertThat( root.getMessage() ).contains( expected );
    }
}
