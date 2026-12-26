package com.coursoin.hms.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Clock;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class AuthRateLimitConfig implements WebMvcConfigurer {
    private final Clock clock;
    private final int authenticationLimit;
    private final int resetLimit;

    public AuthRateLimitConfig(Clock clock,
            @Value("${app.rate-limit.authentication.enabled}") boolean enabled,
            @Value("${app.rate-limit.authentication.requests-per-minute}") int limit,
            @Value("${app.rate-limit.password-reset.enabled}") boolean resetEnabled,
            @Value("${app.rate-limit.password-reset.requests-per-minute}") int resetLimit) {
        if (limit < 1 || resetLimit < 1) {
            throw new IllegalArgumentException("Requests per minute must be positive");
        }
        this.clock = clock;
        this.authenticationLimit = enabled ? limit : 0;
        this.resetLimit = resetEnabled ? resetLimit : 0;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        if (authenticationLimit > 0) {
            for (String action : new String[]{"login", "refresh"}) {
                registry.addInterceptor(new Window(clock, authenticationLimit))
                        .addPathPatterns("/api/v1/auth/" + action);
            }
        }
        if (resetLimit > 0) {
            registry.addInterceptor(new Window(clock, resetLimit))
                    .addPathPatterns("/api/v1/auth/password-reset/**");
        }
    }

    // Per-instance fixed UTC minute. The web proxy overwrites forwarded client addresses.
    static final class Window implements HandlerInterceptor {
        private static final int MAX_CLIENTS = 50_000;
        private final Map<String, Integer> counts = new HashMap<>();
        private final Clock clock;
        private final int limit;
        private long minute;

        Window(Clock clock, int limit) {
            this.clock = clock;
            this.limit = limit;
        }

        @Override
        public synchronized boolean preHandle(HttpServletRequest request,
                HttpServletResponse response, Object handler) {
            if (!"POST".equals(request.getMethod())) {
                return true;
            }
            long seconds = clock.instant().getEpochSecond();
            if (minute != seconds / 60) {
                counts.clear();
                minute = seconds / 60;
            }
            String client = request.getRemoteAddr();
            int count = counts.getOrDefault(client, 0);
            if (count >= limit || (count == 0 && counts.size() >= MAX_CLIENTS)) {
                response.setStatus(429);
                response.setHeader("Retry-After", Long.toString(60 - seconds % 60));
                return false;
            }
            counts.put(client, count + 1);
            return true;
        }
    }
}
