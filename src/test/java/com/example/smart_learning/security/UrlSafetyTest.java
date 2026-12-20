package com.example.smart_learning.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 验证 SSRF 防护：拒绝内网/回环/链路本地/非 http(s) 目标，放行公网地址。 */
class UrlSafetyTest {

    @Test
    void rejectsPrivateLinkLocalAndNonHttpTargets() {
        assertThrows(IllegalArgumentException.class, () -> UrlSafety.assertPublicHttp("http://127.0.0.1:8080/actuator"));
        assertThrows(IllegalArgumentException.class, () -> UrlSafety.assertPublicHttp("http://localhost/"));
        assertThrows(IllegalArgumentException.class, () -> UrlSafety.assertPublicHttp("http://169.254.169.254/latest/meta-data/"));
        assertThrows(IllegalArgumentException.class, () -> UrlSafety.assertPublicHttp("http://10.0.0.5/"));
        assertThrows(IllegalArgumentException.class, () -> UrlSafety.assertPublicHttp("http://172.16.0.1/"));
        assertThrows(IllegalArgumentException.class, () -> UrlSafety.assertPublicHttp("http://192.168.1.1/"));
        assertThrows(IllegalArgumentException.class, () -> UrlSafety.assertPublicHttp("http://100.64.0.1/"));
        assertThrows(IllegalArgumentException.class, () -> UrlSafety.assertPublicHttp("http://[::1]/"));
        assertThrows(IllegalArgumentException.class, () -> UrlSafety.assertPublicHttp("file:///etc/passwd"));
        assertThrows(IllegalArgumentException.class, () -> UrlSafety.assertPublicHttp("gopher://127.0.0.1:6379/_PING"));
        assertThrows(IllegalArgumentException.class, () -> UrlSafety.assertPublicHttp("http://user:pass@8.8.8.8/"));
    }

    @Test
    void allowsPublicAddresses() {
        assertDoesNotThrow(() -> UrlSafety.assertPublicHttp("https://8.8.8.8/"));
        assertDoesNotThrow(() -> UrlSafety.assertPublicHttp("https://1.1.1.1/v1/chat"));
    }
}
