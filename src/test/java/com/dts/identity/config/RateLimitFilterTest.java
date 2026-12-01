package com.dts.identity.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;

class RateLimitFilterTest {

    @Test
    void publicCallerCannotBypassRateLimitWithSpoofedForwardedHeader() throws Exception {
        RateLimitFilter filter = new RateLimitFilter();

        for (int i = 0; i < 10; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/auth/login");
            req.setRemoteAddr("203.0.113.10");
            req.addHeader("X-Forwarded-For", "198.51.100." + i);
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, new MockFilterChain());
            assertEquals(200, res.getStatus());
        }

        MockHttpServletRequest blockedReq = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        blockedReq.setRemoteAddr("203.0.113.10");
        blockedReq.addHeader("X-Forwarded-For", "198.51.100.250");
        MockHttpServletResponse blockedRes = new MockHttpServletResponse();
        filter.doFilter(blockedReq, blockedRes, new MockFilterChain());

        assertEquals(429, blockedRes.getStatus());
        assertEquals(1, filter.bucketCount());
    }

    @Test
    void trustedInternalProxyUsesForwardedClientIpSeparately() throws Exception {
        RateLimitFilter filter = new RateLimitFilter();

        for (int i = 0; i < 10; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/auth/login");
            req.setRemoteAddr("172.18.0.5");
            req.addHeader("X-Forwarded-For", "198.51.100.1");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, new MockFilterChain());
            assertEquals(200, res.getStatus());
        }

        MockHttpServletRequest otherClientViaGateway = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        otherClientViaGateway.setRemoteAddr("172.18.0.5");
        otherClientViaGateway.addHeader("X-Forwarded-For", "198.51.100.2");
        MockHttpServletResponse res = new MockHttpServletResponse();
        filter.doFilter(otherClientViaGateway, res, new MockFilterChain());

        assertEquals(200, res.getStatus());
        assertEquals(2, filter.bucketCount());
    }
}
