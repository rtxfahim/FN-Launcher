package net.kdt.pojavlaunch.authenticator.accounts;


import android.graphics.BitmapFactory;
import android.util.Log;

import net.kdt.pojavlaunch.*;
import net.kdt.pojavlaunch.authenticator.AuthType;
import net.kdt.pojavlaunch.utils.FileUtils;

import java.io.*;
import java.net.URL;

import android.graphics.Bitmap;

import androidx.annotation.Keep;

import com.google.gson.JsonParseException;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.security.GeneralSecurityException;

import org.apache.commons.io.IOUtils;

@Keep
public class Account {
    public transient File mSaveLocation;
    public String accessToken = "0"; // access token
    public String profileId = "00000000-0000-0000-0000-000000000000"; // profile UUID, for obtaining skin
    public String username = "Steve";
    public AuthType authType = AuthType.LOCAL;
    public boolean isMicrosoft = false;
    public String refreshToken = "0";
    public String xuid;
    public String aerixOwnerId;
    public long expiresAt;
    private transient Bitmap mFaceCache;

    protected Account() {}

    public void updateSkinFace() {
        String skinFaceUrlTemplate = authType.skinUrl;
        if(skinFaceUrlTemplate == null) return;
        String skinFaceUrl = String.format(skinFaceUrlTemplate, username);
        try {
            Log.i("SkinLoader", "Updating skin face...");
            File skinFile = getSkinFaceFile();
            // Streaming it directly breaks on some devices
            byte[] skinBytes = IOUtils.toByteArray(new URL(skinFaceUrl));
            Bitmap skinBitmap = BitmapFactory.decodeByteArray(skinBytes, 0, skinBytes.length);
            if(skinBitmap == null) return;
            Bitmap skinFace = new SkinHeadRenderer().render(100, skinBitmap);
            skinBitmap.recycle();
            if(skinFace == null) return;
            try(FileOutputStream fileOutputStream = new FileOutputStream(skinFile)) {
                skinFace.compress(Bitmap.CompressFormat.WEBP, 90, fileOutputStream);
            }
            Log.i("SkinLoader", "Update skin face success");
        } catch (IOException e) {
            // Skin refresh limit, no internet connection, etc...
            // Simply ignore updating skin face
            Log.w("SkinLoader", "Could not update skin face", e);
        }
    }

    public boolean isLocal(){
        return accessToken.equals("0");
    }
    
    /**
     * Persist account metadata as JSON while encrypting both bearer and refresh tokens with
     * a non-exportable Android Keystore AES-GCM key. Token values remain plaintext only in
     * this in-memory Account object for the authentication/game APIs that need them.
     */
    public void save() throws IOException {
        FileUtils.ensureParentDirectory(mSaveLocation);
        JsonObject json = JsonParser.parseString(Tools.GLOBAL_GSON.toJson(this)).getAsJsonObject();
        try {
            json.addProperty("accessToken", AccountTokenCrypto.encryptForStorage(accessToken));
            json.addProperty("refreshToken", AccountTokenCrypto.encryptForStorage(refreshToken));
        } catch (GeneralSecurityException e) {
            throw new IOException("Unable to securely save account credentials", e);
        }
        try (OutputStreamWriter writer = new OutputStreamWriter(
                new FileOutputStream(mSaveLocation), java.nio.charset.StandardCharsets.UTF_8)) {
            Tools.GLOBAL_GSON.toJson(json, writer);
        }
    }

    /**
     * Read an account and transparently migrate legacy plaintext token fields to encrypted
     * storage. If decryption fails, leave the original file untouched and fail closed.
     */
    public static Account loadFromFile(File source) throws IOException {
        JsonObject json;
        try (FileReader reader = new FileReader(source)) {
            JsonElement root = JsonParser.parseReader(reader);
            if (root == null || !root.isJsonObject()) {
                throw new IOException("Invalid saved account data");
            }
            json = root.getAsJsonObject();
        }

        String storedAccessToken = readJsonString(json, "accessToken");
        String storedRefreshToken = readJsonString(json, "refreshToken");
        try {
            if (storedAccessToken != null) {
                json.addProperty("accessToken", AccountTokenCrypto.decryptFromStorage(storedAccessToken));
            }
            if (storedRefreshToken != null) {
                json.addProperty("refreshToken", AccountTokenCrypto.decryptFromStorage(storedRefreshToken));
            }

            Account account = Tools.GLOBAL_GSON.fromJson(json, Account.class);
            if (account == null) return null;
            account.mSaveLocation = source;

            // One-time migration for accounts created before encrypted token storage was added.
            if (AccountTokenCrypto.needsEncryption(storedAccessToken)
                    || AccountTokenCrypto.needsEncryption(storedRefreshToken)) {
                account.save();
            }
            return account;
        } catch (GeneralSecurityException e) {
            throw new IOException("Could not decrypt the saved account credentials", e);
        }
    }

    private static String readJsonString(JsonObject json, String name) {
        JsonElement value = json.get(name);
        return value == null || value.isJsonNull() ? null : value.getAsString();
    }

    public Account reload() {
        if (mSaveLocation == null) return null;
        try {
            return loadFromFile(mSaveLocation);
        } catch (IOException | JsonParseException e) {
            return null;
        }
    }

    public Bitmap getSkinFace(){
        if(isLocal()) return null;
        File skinFaceFile = getSkinFaceFile();
        if(!skinFaceFile.exists()) return null;
        if(mFaceCache == null) {
            mFaceCache = BitmapFactory.decodeFile(skinFaceFile.getAbsolutePath());
        }
        return mFaceCache;
    }

    private File getSkinFaceFile() {
        return new File(Tools.DIR_CACHE,  "skin-face-" + profileId +"-"+authType.name() + ".webp");
    }
}
