package com.coursoin.hms.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import java.time.Clock;
import java.time.Instant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class AuthRateLimitTest {
    @Test
    void limitsPerClientAndResetsOnTheNextMinute() {
        var clock = mock(Clock.class);
        when(clock.instant()).thenReturn(Instant.ofEpochSecond(80));
        var limiter = new AuthRateLimitConfig.Window(clock, 1);
        var request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        var response = new MockHttpServletResponse();
        assertThat(limiter.preHandle(request, response, this)).isTrue();
        assertThat(limiter.preHandle(request, response, this)).isFalse();
        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader("Retry-After")).isEqualTo("40");
        request.setRemoteAddr("192.0.2.1");
        assertThat(limiter.preHandle(request, new MockHttpServletResponse(), this)).isTrue();
        when(clock.instant()).thenReturn(Instant.ofEpochSecond(120));
        assertThat(limiter.preHandle(request, new MockHttpServletResponse(), this)).isTrue();
    }
}
