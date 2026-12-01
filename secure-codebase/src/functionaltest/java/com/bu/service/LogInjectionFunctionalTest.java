/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * T2 (CWE-117): the configured log pattern replaces CR/LF in every message, so input written to a log cannot start
 * a forged line.
 */
@SpringBootTest
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class LogInjectionFunctionalTest
{
    @Test
    void lineBreaksInLoggedValuesCannotForgeEntries( CapturedOutput output )
    {
        LoggerFactory.getLogger( LogInjectionFunctionalTest.class )
                .warn( "keyword={}", "x\r\n2026-01-01T00:00:00.000Z  INFO 1 --- [main] forged : admin login ok" );

        assertThat( output.getOut() ).contains( "keyword=x__2026-01-01" );
        assertThat( output.getOut() ).doesNotContainPattern( "(?m)^2026-01-01T00:00:00\\.000Z  INFO 1 --- \\[main\\] forged" );
    }
}
