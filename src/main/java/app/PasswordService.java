package app;
import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.util.*;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class PasswordService {
    static String hash(char[] password,byte[] salt)throws Exception {
        return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(password,salt,210000,256)).getEncoded());
    }
    static String encode(char[] password)throws Exception {
        byte[] salt=new byte[16];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt)+":"+hash(password,salt);
    }
    static boolean verify(char[] password,String stored)throws Exception {
        String[] s=stored.split(":");
        return MessageDigest.isEqual(Base64.getDecoder().decode(s[1]),Base64.getDecoder().decode(hash(password,Base64.getDecoder().decode(s[0]))));
    }
}
