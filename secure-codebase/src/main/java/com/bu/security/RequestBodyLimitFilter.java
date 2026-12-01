/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * T1 (CWE-770): caps non-multipart request bodies (JSON writes). A declared oversize body is refused with 413 before
 * it is read; a chunked body is cut off while it is being read, which surfaces as a 400 from the JSON reader.
 * Multipart uploads are bounded separately by {@code spring.servlet.multipart.*}.
 */
public class RequestBodyLimitFilter extends OncePerRequestFilter
{
    private final long maxBodyBytes;

    public RequestBodyLimitFilter( long maxBodyBytes )
    {
        this.maxBodyBytes = maxBodyBytes;
    }

    @Override
    protected void doFilterInternal( HttpServletRequest request, HttpServletResponse response, FilterChain chain )
            throws ServletException, IOException
    {
        String contentType = request.getContentType();
        if ( contentType != null && contentType.toLowerCase( java.util.Locale.ROOT ).startsWith( MediaType.MULTIPART_FORM_DATA_VALUE ) )
        {
            chain.doFilter( request, response );
            return;
        }
        if ( request.getContentLengthLong() > maxBodyBytes )
        {
            response.setStatus( HttpStatus.PAYLOAD_TOO_LARGE.value() );
            response.setContentType( MediaType.APPLICATION_JSON_VALUE );
            response.getWriter().write( "{\"status\":413,\"error\":\"Payload Too Large\"}" );
            return;
        }
        chain.doFilter( new BoundedRequest( request, maxBodyBytes ), response );
    }

    private static final class BoundedRequest extends HttpServletRequestWrapper
    {
        private final long limit;
        private ServletInputStream stream;

        BoundedRequest( HttpServletRequest request, long limit )
        {
            super( request );
            this.limit = limit;
        }

        @Override
        public ServletInputStream getInputStream() throws IOException
        {
            if ( stream == null )
            {
                stream = new BoundedInputStream( super.getInputStream(), limit );
            }
            return stream;
        }
    }

    private static final class BoundedInputStream extends ServletInputStream
    {
        private final ServletInputStream delegate;
        private final long limit;
        private long read;

        BoundedInputStream( ServletInputStream delegate, long limit )
        {
            this.delegate = delegate;
            this.limit = limit;
        }

        @Override
        public int read() throws IOException
        {
            int value = delegate.read();
            if ( value != -1 )
            {
                count( 1 );
            }
            return value;
        }

        @Override
        public int read( byte[] buffer, int offset, int length ) throws IOException
        {
            int count = delegate.read( buffer, offset, length );
            if ( count > 0 )
            {
                count( count );
            }
            return count;
        }

        private void count( long bytes ) throws IOException
        {
            read += bytes;
            if ( read > limit )
            {
                throw new IOException( "Request body exceeds the configured limit" );
            }
        }

        @Override
        public boolean isFinished()
        {
            return delegate.isFinished();
        }

        @Override
        public boolean isReady()
        {
            return delegate.isReady();
        }

        @Override
        public void setReadListener( ReadListener listener )
        {
            delegate.setReadListener( listener );
        }
    }
}
