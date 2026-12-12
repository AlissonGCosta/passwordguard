package br.costa.passwordguard.service.password;

import br.costa.passwordguard.exception.VaultCryptographyException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

@Component
@RequiredArgsConstructor
public class EncriptPass {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH = 128;

    private final SecretKey secretKey;
    private final SecureRandom secureRandom = new SecureRandom();

    private byte[] generateIv() {

        byte[] iv = new byte[IV_LENGTH];
        secureRandom.nextBytes(iv);
        return iv;
    }

    public  String encript(String password){
        try{
            byte[] iv = generateIv();

            Cipher cipher = Cipher.getInstance(ALGORITHM);

            GCMParameterSpec parameters = new GCMParameterSpec(TAG_LENGTH, iv);

            cipher.init(Cipher.ENCRYPT_MODE, secretKey, parameters);

            byte[] encrypted = cipher.doFinal(password.getBytes(StandardCharsets.UTF_8));

            ByteBuffer buffer = ByteBuffer.allocate(iv.length + encrypted.length);

            buffer.put(iv);
            buffer.put(encrypted);

            return Base64.getEncoder().encodeToString(buffer.array());


        }catch (GeneralSecurityException e){
            throw new VaultCryptographyException(e);

        }
    }

    public String decrypt(String encrpytedPassword){

        try{
            byte[] data = Base64.getDecoder().decode(encrpytedPassword);

            int minimumLength = IV_LENGTH + (TAG_LENGTH / 8);

            if(data.length < minimumLength){
                throw new IllegalArgumentException("Invalid encrypted vault data.");

            }

            ByteBuffer buffer = ByteBuffer.wrap(data);

            byte[] iv = new byte[IV_LENGTH];
            buffer.get(iv);

            byte[] encrypted = new byte[buffer.remaining()];
            buffer.get(encrypted);

            Cipher cipher = Cipher.getInstance(ALGORITHM);

            GCMParameterSpec parameters = new GCMParameterSpec(TAG_LENGTH, iv);

            cipher.init(Cipher.DECRYPT_MODE, secretKey, parameters);

            byte[] decrypted = cipher.doFinal(encrypted);

            return new String(decrypted, StandardCharsets.UTF_8);

        }catch (GeneralSecurityException | IllegalArgumentException e){

            throw new VaultCryptographyException(e);

        }


    }

}
