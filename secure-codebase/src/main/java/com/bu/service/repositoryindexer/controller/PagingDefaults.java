/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service.repositoryindexer.controller;

/**
 * T1 (CWE-770): list endpoints return at most one bounded page.
 */
final class PagingDefaults
{
    static final String SIZE = "50";
    static final long MAX_SIZE = 100;

    private PagingDefaults()
    {
    }
}
