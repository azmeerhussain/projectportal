/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service.repositoryindexer.featureservice;

/**
 * C5: thrown both for records that do not exist and for records the caller may not access, so the two cases are
 * indistinguishable (always 404).
 */
public class RecordNotFoundException extends RuntimeException
{
    public RecordNotFoundException()
    {
        super( "Not found", null, false, false );
    }
}
