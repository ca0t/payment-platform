package com.pay.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * AES-256-CBC 加解密工具。
 *
 * 使用说明：
 * - 默认从配置读取十六进制密钥（示例为开发用途的占位值）；
 * - 生产环境密钥应通过 KMS/环境变量注入，切勿硬编码；
 * - 当前实现使用固定 IV 仅用于开发/测试，生产请替换为随机 IV + 密文携带。
 */
@Component
public class PlatformAesUtil {

    private static final String ALGORITHM = "AES/CBC/PKCS5Padding";
    private static final byte[] FIXED_IV = "0000000000000000".getBytes(StandardCharsets.UTF_8); // 16 bytes IV (dev only)

    private final SecretKeySpec secretKey;

    /**
     * 构造函数。
     *
     * @param hexKey 配置中的十六进制密钥（32 长度 → 16 字节，开发环境简化为 AES-128）
     */
    public PlatformAesUtil(@Value("${payment.aes-key:00000000000000000000000000000000}") String hexKey) {
        // 接受 32 位十六进制密钥 → 16 字节（开发环境简化为 AES-128）
        byte[] keyBytes = hexToBytes(hexKey.substring(0, 32));
        this.secretKey = new SecretKeySpec(keyBytes, "AES");
    }

    /**
     * 加密为 Base64 文本。
     *
     * @param plaintext 明文
     * @return Base64 密文
     */
    public String encrypt(String plaintext) {
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new IvParameterSpec(FIXED_IV));
            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception e) {
            throw new IllegalStateException("AES encrypt failed", e);
        }
    }

    /**
     * 解密 Base64 文本。
     *
     * @param ciphertext Base64 密文
     * @return 明文
     */
    public String decrypt(String ciphertext) {
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new IvParameterSpec(FIXED_IV));
            byte[] decoded = Base64.getDecoder().decode(ciphertext);
            return new String(cipher.doFinal(decoded), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("AES decrypt failed", e);
        }
    }

    /**
     * 十六进制字符串转字节数组。
     */
    private static byte[] hexToBytes(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }
}
