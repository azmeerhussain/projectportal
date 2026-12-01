/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service.repositoryindexer.controller;

import com.bu.service.repositoryindexer.entity.ArtifactType;
import com.bu.service.repositoryindexer.featureservice.ArtifactService;
import com.bu.service.repositoryindexer.featureservice.RecordNotFoundException;
import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/**
 * Maps security and validation failures to fixed, generic responses. Messages never echo caller input (T2) or
 * reveal whether a hidden record exists (C5).
 */
@RestControllerAdvice
public class ApiExceptionHandler
{
    /** C5: missing records and records the caller may not access are both 404. */
    @ExceptionHandler({RecordNotFoundException.class, ArtifactType.UnknownArtifactTypeException.class})
    public ResponseEntity<ProblemDetail> notFound()
    {
        return problem( HttpStatus.NOT_FOUND, "Not found" );
    }

    /** C4: role checks (for example purge without admin). */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> forbidden()
    {
        return problem( HttpStatus.FORBIDDEN, "Forbidden" );
    }

    /** C8: validation, unknown fields, malformed JSON, bad parameters and bad uploads. */
    @ExceptionHandler({
            MethodArgumentNotValidException.class,
            HandlerMethodValidationException.class,
            ConstraintViolationException.class,
            HttpMessageNotReadableException.class,
            JsonProcessingException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            MissingServletRequestPartException.class,
            MultipartException.class,
            ArtifactService.InvalidUploadException.class
    })
    public ResponseEntity<ProblemDetail> badRequest()
    {
        return problem( HttpStatus.BAD_REQUEST, "Invalid request" );
    }

    /** T1: upload larger than the configured multipart limit. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ProblemDetail> payloadTooLarge()
    {
        return problem( HttpStatus.PAYLOAD_TOO_LARGE, "Payload too large" );
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ProblemDetail> unsupportedMediaType()
    {
        return problem( HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported media type" );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ProblemDetail> methodNotAllowed()
    {
        return problem( HttpStatus.METHOD_NOT_ALLOWED, "Method not allowed" );
    }

    private static ResponseEntity<ProblemDetail> problem( HttpStatus status, String detail )
    {
        return ResponseEntity.status( status ).body( ProblemDetail.forStatusAndDetail( status, detail ) );
    }
}
