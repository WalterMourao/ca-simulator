package com.controlaccess.services.hikvision;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class HikvisionAuthServiceTest {

    private HikvisionAuthService authService;

    @BeforeEach
    void setUp() {
        authService = new HikvisionAuthService();
    }

    @Test
    void shouldGenerateValidNonceAndValidateFreshness() {
        String nonce = authService.generateNonce(1L);
        assertNotNull(nonce);
        assertFalse(nonce.isEmpty());
        assertTrue(authService.isNonceValid(nonce, 1L));
    }

    @Test
    void shouldRejectNonceForDifferentEquipment() {
        String nonce = authService.generateNonce(1L);
        assertFalse(authService.isNonceValid(nonce, 2L));
    }

    @Test
    void shouldAuthenticateValidBasicCredentials() {
        // "admin:admin12345" in base64: YWRtaW46YWRtaW4xMjM0NQ==
        String basicHeader = "Basic YWRtaW46YWRtaW4xMjM0NQ==";
        assertTrue(authService.validateBasicAuth(basicHeader, "admin", "admin12345"));
    }

    @Test
    void shouldRejectInvalidBasicCredentials() {
        String basicHeader = "Basic YWRtaW46d3JvbmdwYXNz";
        assertFalse(authService.validateBasicAuth(basicHeader, "admin", "admin12345"));
    }

    @Test
    void shouldCalculateAndValidateDigestAuthWithQopAuth() {
        String username = "admin";
        String password = "password123";
        String realm = "Hikvision";
        String method = "GET";
        String uri = "/ISAPI/System/deviceInfo";
        String nonce = authService.generateNonce(1L);
        String nc = "00000001";
        String cnonce = "0a4f113b";
        String qop = "auth";

        // A1 = username:realm:password
        String a1 = username + ":" + realm + ":" + password;
        String ha1 = authService.md5(a1);

        // A2 = method:uri
        String a2 = method + ":" + uri;
        String ha2 = authService.md5(a2);

        // response = MD5(ha1:nonce:nc:cnonce:qop:ha2)
        String rawResponse = ha1 + ":" + nonce + ":" + nc + ":" + cnonce + ":" + qop + ":" + ha2;
        String calculatedDigest = authService.md5(rawResponse);

        String digestHeader = String.format("Digest username=\"%s\", realm=\"%s\", nonce=\"%s\", uri=\"%s\", response=\"%s\", qop=%s, nc=%s, cnonce=\"%s\"",
                username, realm, nonce, uri, calculatedDigest, qop, nc, cnonce);

        assertTrue(authService.validateDigestAuth(digestHeader, method, username, password, 1L));
    }

    @Test
    void shouldRejectDigestAuthWithWrongPassword() {
        String username = "admin";
        String realm = "Hikvision";
        String method = "POST";
        String uri = "/equipment/hikvision/1/api/resource/v1/person/single/add";
        String nonce = authService.generateNonce(1L);
        String nc = "00000001";
        String cnonce = "0a4f113b";
        String qop = "auth";

        // generate response with WRONG password
        String ha1 = authService.md5(username + ":" + realm + ":wrongpassword");
        String ha2 = authService.md5(method + ":" + uri);
        String calculatedDigest = authService.md5(ha1 + ":" + nonce + ":" + nc + ":" + cnonce + ":" + qop + ":" + ha2);

        String digestHeader = String.format("Digest username=\"%s\", realm=\"%s\", nonce=\"%s\", uri=\"%s\", response=\"%s\", qop=%s, nc=%s, cnonce=\"%s\"",
                username, realm, nonce, uri, calculatedDigest, qop, nc, cnonce);

        assertFalse(authService.validateDigestAuth(digestHeader, method, username, "correctpassword", 1L));
    }
}
