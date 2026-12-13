package net.kdt.pojavlaunch.authenticator.accounts;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Device-local encryption for saved Minecraft and Microsoft session tokens.
 *
 * The AES key is generated inside Android Keystore and is never written to the account
 * database or exported by this class. No cloud or FahimNodes account service is involved.
 */
public final class AccountTokenCrypto {
    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "fn_launcher_account_tokens_v1";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String PREFIX = "fnenc:v1:";
    private static final String ANY_ENCRYPTED_PREFIX = "fnenc:";
    private static final String AAD = "FNLauncher/account-token/v1";
    private static final int IV_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;

    private AccountTokenCrypto() {}

    public static synchronized String encryptForStorage(String value)
            throws GeneralSecurityException, IOException {
        if (value == null || value.isEmpty() || "0".equals(value)) return value;
        if (value.startsWith(ANY_ENCRYPTED_PREFIX)) {
            throw new GeneralSecurityException("Unexpected encrypted token value in memory");
        }

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
        cipher.updateAAD(AAD.getBytes(StandardCharsets.UTF_8));
        byte[] iv = cipher.getIV();
        byte[] encrypted = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
        byte[] payload = ByteBuffer.allocate(iv.length + encrypted.length)
                .put(iv)
                .put(encrypted)
                .array();
        return PREFIX + Base64.encodeToString(payload, Base64.NO_WRAP);
    }

    public static synchronized String decryptFromStorage(String value)
            throws GeneralSecurityException, IOException {
        if (value == null || value.isEmpty() || "0".equals(value)) return value;
        if (!value.startsWith(ANY_ENCRYPTED_PREFIX)) return value; // legacy plaintext; migrated on save
        if (!value.startsWith(PREFIX)) {
            throw new GeneralSecurityException("Unsupported encrypted account token version");
        }

        final byte[] payload;
        try {
            payload = Base64.decode(value.substring(PREFIX.length()), Base64.NO_WRAP);
        } catch (IllegalArgumentException e) {
            throw new GeneralSecurityException("Saved account token is not valid ciphertext", e);
        }
        if (payload.length <= IV_LENGTH_BYTES) {
            throw new GeneralSecurityException("Saved account token is incomplete");
        }

        byte[] iv = new byte[IV_LENGTH_BYTES];
        byte[] ciphertext = new byte[payload.length - IV_LENGTH_BYTES];
        System.arraycopy(payload, 0, iv, 0, IV_LENGTH_BYTES);
        System.arraycopy(payload, IV_LENGTH_BYTES, ciphertext, 0, ciphertext.length);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), new GCMParameterSpec(TAG_LENGTH_BITS, iv));
        cipher.updateAAD(AAD.getBytes(StandardCharsets.UTF_8));
        byte[] cleartext = cipher.doFinal(ciphertext);
        return new String(cleartext, StandardCharsets.UTF_8);
    }

    public static boolean needsEncryption(String value) {
        return value != null && !value.isEmpty() && !"0".equals(value)
                && !value.startsWith(ANY_ENCRYPTED_PREFIX);
    }

    private static SecretKey getOrCreateKey() throws GeneralSecurityException, IOException {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
        keyStore.load(null);

        java.security.Key existing = keyStore.getKey(KEY_ALIAS, null);
        if (existing instanceof SecretKey) return (SecretKey) existing;
        if (existing != null) {
            throw new GeneralSecurityException("Unexpected key type in Android Keystore");
        }

        KeyGenerator generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build();
        generator.init(spec);
        return generator.generateKey();
    }
}
