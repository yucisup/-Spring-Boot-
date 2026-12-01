package com.rehab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

import com.rehab.auth.JwtUtil;
import com.rehab.config.RehabProperties;

import io.jsonwebtoken.Claims;

class JwtUtilTest {

    @Test
    void testGenerateAndParse() {
        RehabProperties props = new RehabProperties();
        props.getJwt().setSecret("rehab-system-jwt-secret-key-please-change-me-2025");
        props.getJwt().setExpireHours(1);
        JwtUtil jwtUtil = new JwtUtil(props);

        String token = jwtUtil.generateToken(4L, "patient01", "PATIENT");
        assertNotNull(token);

        Claims claims = jwtUtil.parseToken(token);
        assertEquals("patient01", claims.getSubject());
        assertEquals("PATIENT", claims.get("role", String.class));
        assertEquals(4L, claims.get("userId", Long.class));
    }
}
