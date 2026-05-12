package com.yanran.oa.common.security;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

public final class SensitiveDataCrypto {
    private static final String DEFAULT_SECRET = "yanran-oa-sensitive-secret";

    private SensitiveDataCrypto() {
    }

    public static String encrypt(String plainText) {
        if (plainText == null || plainText.isBlank()) {
            return "";
        }
        try {
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.ENCRYPT_MODE, keySpec());
            return Base64.getEncoder().encodeToString(cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("敏感数据加密失败", exception);
        }
    }

    public static String decrypt(String cipherText) {
        if (cipherText == null || cipherText.isBlank()) {
            return "";
        }
        try {
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.DECRYPT_MODE, keySpec());
            byte[] bytes = Base64.getDecoder().decode(cipherText);
            return new String(cipher.doFinal(bytes), StandardCharsets.UTF_8);
        } catch (Exception exception) {
            return "";
        }
    }

    private static SecretKeySpec keySpec() throws Exception {
        String secret = System.getenv("YANRAN_AES_KEY");
        if (secret == null || secret.isBlank()) {
            secret = DEFAULT_SECRET;
        }
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] bytes = digest.digest(secret.getBytes(StandardCharsets.UTF_8));
        byte[] key = new byte[16];
        System.arraycopy(bytes, 0, key, 0, 16);
        return new SecretKeySpec(key, "AES");
    }
}
