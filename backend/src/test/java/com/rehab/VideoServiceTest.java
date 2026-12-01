package com.rehab;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rehab.config.RehabProperties;
import com.rehab.mapper.VideoMapper;
import com.rehab.service.VideoService;

class VideoServiceTest {

    private static final String SECRET = "rehab-video-sign-secret-key-2025";
    private VideoService videoService;

    @BeforeEach
    void setUp() {
        RehabProperties props = new RehabProperties();
        props.getUpload().setSignSecret(SECRET);
        props.getUpload().setSignExpireSeconds(300);
        VideoMapper mapper = mock(VideoMapper.class);
        videoService = new VideoService(mapper, props);
    }

    private String sign(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void testVerifySign_valid() throws Exception {
        long expires = System.currentTimeMillis() / 1000 + 300;
        String sign = sign(5L + ":" + expires);
        assertTrue(videoService.verifySign(5L, expires, sign));
    }

    @Test
    void testVerifySign_expired() throws Exception {
        long expires = System.currentTimeMillis() / 1000 - 1;
        String sign = sign(5L + ":" + expires);
        assertFalse(videoService.verifySign(5L, expires, sign));
    }

    @Test
    void testVerifySign_tampered() throws Exception {
        long expires = System.currentTimeMillis() / 1000 + 300;
        String sign = sign(999L + ":" + expires); // 用错误 id 生成
        assertFalse(videoService.verifySign(5L, expires, sign));
    }

    @Test
    void testVerifySign_blank() {
        assertFalse(videoService.verifySign(5L, System.currentTimeMillis() / 1000 + 300, ""));
        assertFalse(videoService.verifySign(5L, System.currentTimeMillis() / 1000 + 300, null));
    }
}
