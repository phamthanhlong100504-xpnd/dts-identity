package com.dts.identity.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.InetAddress;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Simple in-memory rate limiter using token bucket algorithm.
 * Protects against brute-force attacks on auth endpoints.
 */
@Slf4j
@Component
public class RateLimitFilter implements Filter {

    private static final int MAX_REQUESTS_PER_MINUTE = 30;
    private static final int AUTH_MAX_REQUESTS_PER_MINUTE = 10;
    private static final int MAX_BUCKETS = 10_000;
    private static final long STALE_BUCKET_NANOS = 5L * 60_000_000_000L; // 5 minutes

    private final Map<String, TokenBucket> buckets = new ConcurrentHashMap<>();
    private final AtomicInteger requestCounter = new AtomicInteger();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String path = httpRequest.getRequestURI();
        boolean isAuthEndpoint = path != null && path.contains("/api/v1/auth/");
        int maxRequests = isAuthEndpoint ? AUTH_MAX_REQUESTS_PER_MINUTE : MAX_REQUESTS_PER_MINUTE;

        if ((requestCounter.incrementAndGet() & 0xFF) == 0 || buckets.size() > MAX_BUCKETS) {
            evictStaleBuckets();
        }

        String clientIp = getClientIp(httpRequest);
        String key = clientIp + ":" + (isAuthEndpoint ? "auth" : "api");

        TokenBucket bucket = buckets.get(key);
        if (bucket == null) {
            if (buckets.size() >= MAX_BUCKETS) {
                evictStaleBuckets();
            }
            bucket = buckets.computeIfAbsent(key, k -> new TokenBucket(maxRequests));
        }

        if (!bucket.tryConsume()) {
            log.warn("Rate limit exceeded: ip={}, path={}", clientIp, path);
            httpResponse.setStatus(429);
            httpResponse.setContentType(MediaType.APPLICATION_JSON_VALUE);
            httpResponse.getWriter().write(
                "{\"success\":false,\"message\":\"Too many requests. Please try again later.\"," +
                "\"data\":null,\"errorCode\":\"RATE-429\",\"traceId\":null," +
                "\"timestamp\":\"" + Instant.now() + "\"}");
            return;
        }

        chain.doFilter(request, response);
    }

    private String getClientIp(HttpServletRequest request) {
        String remoteAddr = request.getRemoteAddr();
        // Only trust forwarded IP headers when the direct caller is a local/internal proxy
        if (isTrustedProxy(remoteAddr)) {
            String xForwardedFor = request.getHeader("X-Forwarded-For");
            if (xForwardedFor != null && !xForwardedFor.isBlank()) {
                return xForwardedFor.split(",")[0].trim();
            }
        }
        return remoteAddr != null ? remoteAddr : "unknown";
    }

    private boolean isTrustedProxy(String remoteAddr) {
        if (remoteAddr == null || remoteAddr.isBlank()) {
            return false;
        }
        try {
            InetAddress address = InetAddress.getByName(remoteAddr);
            return address.isLoopbackAddress() || address.isSiteLocalAddress() || address.isLinkLocalAddress();
        } catch (Exception e) {
            return false;
        }
    }

    private void evictStaleBuckets() {
        long cutoff = System.nanoTime() - STALE_BUCKET_NANOS;
        buckets.entrySet().removeIf(entry -> entry.getValue().lastRefill < cutoff);
        if (buckets.size() > MAX_BUCKETS) {
            int toRemove = buckets.size() - MAX_BUCKETS;
            var it = buckets.keySet().iterator();
            while (it.hasNext() && toRemove > 0) {
                it.next();
                it.remove();
                toRemove--;
            }
        }
    }

    int bucketCount() {
        return buckets.size();
    }

    private static class TokenBucket {
        private final int maxTokens;
        private volatile double tokens;
        private volatile long lastRefill;

        TokenBucket(int maxTokens) {
            this.maxTokens = maxTokens;
            this.tokens = maxTokens;
            this.lastRefill = System.nanoTime();
        }

        synchronized boolean tryConsume() {
            refill();
            if (tokens >= 1) {
                tokens -= 1;
                return true;
            }
            return false;
        }

        private void refill() {
            long now = System.nanoTime();
            double elapsedMinutes = (now - lastRefill) / 60_000_000_000.0;
            tokens = Math.min(maxTokens, tokens + elapsedMinutes * maxTokens);
            lastRefill = now;
        }
    }
}
