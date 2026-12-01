/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * T1 (CWE-770): one caller cannot flood the API; each token sub has its own request budget.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.rate-limit.requests-per-minute=5")
class RateLimitFunctionalTest
{
    @Autowired
    private MockMvc mockMvc;

    @Test
    void callerOverBudgetGets429AndOtherCallersAreUnaffected() throws Exception
    {
        for ( int i = 0; i < 5; i++ )
        {
            mockMvc.perform( get( "/api/v1/labs" ).with( TestTokens.as( "flooder" ) ) )
                    .andExpect( status().isOk() );
        }
        mockMvc.perform( get( "/api/v1/labs" ).with( TestTokens.as( "flooder" ) ) )
                .andExpect( status().isTooManyRequests() )
                .andExpect( header().exists( HttpHeaders.RETRY_AFTER ) );

        mockMvc.perform( get( "/api/v1/labs" ).with( TestTokens.as( "quiet-user" ) ) )
                .andExpect( status().isOk() );
    }
}
