/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LogSanitizerTest
{
    @Test
    void replacesLineBreaksAndControlCharacters()
    {
        assertThat( LogSanitizer.clean( "bob\r\nINFO forged x\u0000\t" ) ).isEqualTo( "bob__INFO forged_x__" );
    }

    @Test
    void truncatesLongValuesAndHandlesNull()
    {
        assertThat( LogSanitizer.clean( "a".repeat( 500 ) ) ).hasSize( LogSanitizer.MAX_LENGTH + 3 );
        assertThat( LogSanitizer.clean( null ) ).isEqualTo( "null" );
    }
}
