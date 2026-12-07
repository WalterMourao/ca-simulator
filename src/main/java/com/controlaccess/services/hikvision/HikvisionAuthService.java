package com.controlaccess.services.hikvision;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class HikvisionAuthService {

    private static final String REALM = "Hikvision";
    private static final String SECRET_KEY = "HIK_SIM_SECRET_KEY_2026";
    private static final long NONCE_VALIDITY_SECONDS = 300; // 5 minutes

    private static final Pattern KEY_VALUE_PATTERN = Pattern.compile("(\\w+)=(?:\"([^\"]*)\"|([^, ]*))");

    public String getRealm() {
        return REALM;
    }

    public String generateNonce(Long equipmentId) {
        long timestamp = Instant.now().getEpochSecond();
        String signature = md5(timestamp + ":" + equipmentId + ":" + SECRET_KEY);
        String payload = timestamp + ":" + equipmentId + ":" + signature;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8));
    }

    public boolean isNonceValid(String nonce, Long equipmentId) {
        if (nonce == null || nonce.trim().isEmpty()) {
            return false;
        }
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(nonce);
            String payload = new String(decoded, StandardCharsets.UTF_8);
            String[] parts = payload.split(":");
            if (parts.length != 3) {
                return false;
            }
            long timestamp = Long.parseLong(parts[0]);
            Long id = Long.parseLong(parts[1]);
            String signature = parts[2];

            if (!id.equals(equipmentId)) {
                return false;
            }

            long now = Instant.now().getEpochSecond();
            if (now - timestamp > NONCE_VALIDITY_SECONDS || timestamp > now + 60) {
                return false;
            }

            String expectedSignature = md5(timestamp + ":" + equipmentId + ":" + SECRET_KEY);
            return expectedSignature.equals(signature);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean validateBasicAuth(String authHeader, String expectedUsername, String expectedPassword) {
        if (authHeader == null || !authHeader.startsWith("Basic ")) {
            return false;
        }
        try {
            String base64Credentials = authHeader.substring(6).trim();
            byte[] credDecoded = Base64.getDecoder().decode(base64Credentials);
            String credentials = new String(credDecoded, StandardCharsets.UTF_8);
            final String[] values = credentials.split(":", 2);
            if (values.length != 2) {
                return false;
            }
            String username = values[0];
            String password = values[1];
            return expectedUsername.equals(username) && expectedPassword.equals(password);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean validateDigestAuth(String authHeader, String method, String expectedUsername, String expectedPassword, Long equipmentId) {
        if (authHeader == null || !authHeader.startsWith("Digest ")) {
            return false;
        }

        Map<String, String> params = parseDigestHeader(authHeader.substring(7));
        String username = params.get("username");
        String realm = params.get("realm");
        String nonce = params.get("nonce");
        String uri = params.get("uri");
        String clientResponse = params.get("response");
        String qop = params.get("qop");
        String nc = params.get("nc");
        String cnonce = params.get("cnonce");
        String algorithm = params.getOrDefault("algorithm", "MD5");

        if (username == null || nonce == null || uri == null || clientResponse == null) {
            return false;
        }

        if (!expectedUsername.equals(username)) {
            return false;
        }

        if (!isNonceValid(nonce, equipmentId)) {
            return false;
        }

        // Calculate A1
        String ha1;
        if ("MD5-sess".equalsIgnoreCase(algorithm)) {
            String inner = md5(username + ":" + realm + ":" + expectedPassword);
            ha1 = md5(inner + ":" + nonce + ":" + (cnonce != null ? cnonce : ""));
        } else {
            ha1 = md5(username + ":" + (realm != null ? realm : REALM) + ":" + expectedPassword);
        }

        // Calculate A2
        String ha2 = md5(method.toUpperCase() + ":" + uri);

        // Calculate expected Digest Response
        String expectedDigest;
        if ("auth".equalsIgnoreCase(qop) || "auth-int".equalsIgnoreCase(qop)) {
            expectedDigest = md5(ha1 + ":" + nonce + ":" + nc + ":" + cnonce + ":" + qop + ":" + ha2);
        } else {
            // qop undefined
            expectedDigest = md5(ha1 + ":" + nonce + ":" + ha2);
        }

        return expectedDigest.equalsIgnoreCase(clientResponse);
    }

    public Map<String, String> parseDigestHeader(String header) {
        Map<String, String> params = new HashMap<>();
        Matcher matcher = KEY_VALUE_PATTERN.matcher(header);
        while (matcher.find()) {
            String key = matcher.group(1);
            String quotedVal = matcher.group(2);
            String unquotedVal = matcher.group(3);
            params.put(key, quotedVal != null ? quotedVal : unquotedVal);
        }
        return params;
    }

    public String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] messageDigest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : messageDigest) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 not available", e);
        }
    }
}
