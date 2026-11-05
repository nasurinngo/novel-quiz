package com.nasurinngo.novelquiz.quiz;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

import org.springframework.stereotype.Component;

/**
 * 正解の作品 id を AES-GCM で暗号化したトークンにする。
 * 鍵がないと中身を読めず、書き換えると復号に失敗する。
 */
@Component
public class QuizTokenCodec {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;

    private final SecretKey key;
    private final SecureRandom random = new SecureRandom();

    // 鍵は起動ごとにランダム生成してメモリにだけ持つ（設定ファイルに秘密を書かないため）
    public QuizTokenCodec() {
        this(generateKey());
    }

    QuizTokenCodec(SecretKey key) {
        this.key = key;
    }

    public String encode(long workId) {
        // IV（毎回変える乱数）のおかげで、同じ正解でも毎回違うトークンになる
        byte[] iv = new byte[IV_LENGTH];
        random.nextBytes(iv);
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(ByteBuffer.allocate(Long.BYTES).putLong(workId).array());
            byte[] token = ByteBuffer.allocate(IV_LENGTH + encrypted.length).put(iv).put(encrypted).array();
            return Base64.getUrlEncoder().withoutPadding().encodeToString(token);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public long decode(String token) {
        if (token == null) {
            throw new InvalidQuizTokenException();
        }
        byte[] bytes;
        try {
            bytes = Base64.getUrlDecoder().decode(token);
        } catch (IllegalArgumentException e) {
            throw new InvalidQuizTokenException();
        }
        if (bytes.length != IV_LENGTH + Long.BYTES + TAG_BITS / 8) {
            throw new InvalidQuizTokenException();
        }
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, bytes, 0, IV_LENGTH));
            byte[] plain = cipher.doFinal(bytes, IV_LENGTH, bytes.length - IV_LENGTH);
            return ByteBuffer.wrap(plain).getLong();
        } catch (AEADBadTagException e) {
            // 改ざんされた、または別の鍵（再起動前のサーバー）で作られたトークン
            throw new InvalidQuizTokenException();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static SecretKey generateKey() {
        try {
            KeyGenerator generator = KeyGenerator.getInstance("AES");
            generator.init(256);
            return generator.generateKey();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
