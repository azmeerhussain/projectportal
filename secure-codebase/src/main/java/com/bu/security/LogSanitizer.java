/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.security;

import java.util.regex.Pattern;

/**
 * T2 (CWE-117): neutralises request-derived values before they are written to logs. Control characters, including
 * CR and LF, and Unicode line separators become {@code _}, and values are truncated, so a caller cannot start a
 * forged log line. The console/file log patterns apply the same CR/LF replacement as a second layer.
 */
public final class LogSanitizer
{
    static final int MAX_LENGTH = 200;
    private static final Pattern UNSAFE = Pattern.compile( "[\\p{Cntrl}\\u0085\\u2028\\u2029]" );

    private LogSanitizer()
    {
    }

    public static String clean( Object value )
    {
        if ( value == null )
        {
            return "null";
        }
        String text = UNSAFE.matcher( value.toString() ).replaceAll( "_" );
        return text.length() <= MAX_LENGTH ? text : text.substring( 0, MAX_LENGTH ) + "...";
    }
}
