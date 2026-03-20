package org.compedia.global.rateLimiter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.PrintWriter;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RateLimiterRESTTest {

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    @Mock
    private PrintWriter writer;

    @DisplayName("doFilterInternal allows POST request when post token is available")
    @Test
    void doFilterInternalAllowsPostRequestWhenPostTokenIsAvailable() throws Exception {
        //given
        RateLimiterREST rateLimiter = new RateLimiterREST(10, 1, 60_000);
        when(request.getMethod()).thenReturn("POST");

        //when
        rateLimiter.doFilterInternal(request, response, filterChain);

        //then
        verify(filterChain, times(1)).doFilter(request, response);
        verify(response, never()).setStatus(429);
        verify(response, never()).getWriter();
    }

    @DisplayName("doFilterInternal allows GET request when get token is available")
    @Test
    void doFilterInternalAllowsGetRequestWhenGetTokenIsAvailable() throws Exception {
        //given
        RateLimiterREST rateLimiter = new RateLimiterREST(1, 10, 60_000);
        when(request.getMethod()).thenReturn("GET");

        //when
        rateLimiter.doFilterInternal(request, response, filterChain);

        //then
        verify(filterChain, times(1)).doFilter(request, response);
        verify(response, never()).setStatus(429);
        verify(response, never()).getWriter();
    }

    @DisplayName("doFilterInternal rejects POST request when post limit is exhausted")
    @Test
    void doFilterInternalRejectsPostRequestWhenPostLimitIsExhausted() throws Exception {
        //given
        RateLimiterREST rateLimiter = new RateLimiterREST(10, 1, 60_000);
        when(request.getMethod()).thenReturn("POST");
        when(response.getWriter()).thenReturn(writer);

        //when
        rateLimiter.doFilterInternal(request, response, filterChain);
        rateLimiter.doFilterInternal(request, response, filterChain);

        //then
        verify(filterChain, times(1)).doFilter(request, response);
        verify(response, times(1)).setStatus(429);
        verify(writer, times(1)).write("Rate limit exceeded. Please try again later.");
    }

    @DisplayName("doFilterInternal rejects GET request when get limit is exhausted")
    @Test
    void doFilterInternalRejectsGetRequestWhenGetLimitIsExhausted() throws Exception {
        //given
        RateLimiterREST rateLimiter = new RateLimiterREST(1, 10, 60_000);
        when(request.getMethod()).thenReturn("GET");
        when(response.getWriter()).thenReturn(writer);

        //when
        rateLimiter.doFilterInternal(request, response, filterChain);
        rateLimiter.doFilterInternal(request, response, filterChain);

        //then
        verify(filterChain, times(1)).doFilter(request, response);
        verify(response, times(1)).setStatus(429);
        verify(writer, times(1)).write("Rate limit exceeded. Please try again later.");
    }

    @DisplayName("doFilterInternal keeps post and get limits independent")
    @Test
    void doFilterInternalKeepsPostAndGetLimitsIndependent() throws Exception {
        //given
        RateLimiterREST rateLimiter = new RateLimiterREST(1, 1, 60_000);
        HttpServletRequest postRequest = mock(HttpServletRequest.class);
        HttpServletRequest getRequest = mock(HttpServletRequest.class);
        when(postRequest.getMethod()).thenReturn("POST");
        when(getRequest.getMethod()).thenReturn("GET");

        //when
        rateLimiter.doFilterInternal(postRequest, response, filterChain);
        rateLimiter.doFilterInternal(getRequest, response, filterChain);

        //then
        verify(filterChain, times(1)).doFilter(postRequest, response);
        verify(filterChain, times(1)).doFilter(getRequest, response);
        verify(response, never()).setStatus(429);
    }

    @DisplayName("doFilterInternal applies get limit to non-post methods")
    @Test
    void doFilterInternalAppliesGetLimitToNonPostMethods() throws Exception {
        //given
        RateLimiterREST rateLimiter = new RateLimiterREST(1, 10, 60_000);
        HttpServletRequest putRequest = mock(HttpServletRequest.class);
        HttpServletRequest deleteRequest = mock(HttpServletRequest.class);
        when(putRequest.getMethod()).thenReturn("PUT");
        when(deleteRequest.getMethod()).thenReturn("DELETE");
        when(response.getWriter()).thenReturn(writer);

        //when
        rateLimiter.doFilterInternal(putRequest, response, filterChain);
        rateLimiter.doFilterInternal(deleteRequest, response, filterChain);

        //then
        verify(filterChain, times(1)).doFilter(putRequest, response);
        verify(filterChain, never()).doFilter(deleteRequest, response);
        verify(response, times(1)).setStatus(429);
        verify(writer, times(1)).write("Rate limit exceeded. Please try again later.");
    }
}
