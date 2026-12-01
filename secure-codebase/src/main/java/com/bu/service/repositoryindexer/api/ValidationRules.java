/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service.repositoryindexer.api;

import java.util.Set;

/**
 * C8: shared input rules for request payloads.
 */
public final class ValidationRules
{
    /** No control characters (blocks CR/LF and other line-forging input). Empty strings are allowed. */
    public static final String SINGLE_LINE = "^[^\\p{Cntrl}\\u0085\\u2028\\u2029]*$";

    /** Token-sub style identifier. */
    public static final String IDENTIFIER = "^[A-Za-z0-9._@:|+\\-]+$";

    /** Absolute http(s) URL without whitespace or control characters. */
    public static final String HTTP_URL = "^https?://[^\\s\\p{Cntrl}]+$";

    public static final int MAX_URL_LENGTH = 2048;
    public static final int MAX_TEXT_LENGTH = 10_000;
    public static final long MAX_EPOCH_MILLIS = 253_402_300_799_999L; // 9999-12-31T23:59:59.999Z
    public static final long MAX_VIDEO_DURATION_MILLIS = 7L * 24 * 60 * 60 * 1000;

    /** Allowed manuscript upload media types (type/subtype, parameters ignored). */
    public static final Set<String> MANUSCRIPT_MEDIA_TYPES = Set.of(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/x-tex",
            "application/x-latex",
            "text/plain",
            "text/markdown"
    );

    private ValidationRules()
    {
    }
}
