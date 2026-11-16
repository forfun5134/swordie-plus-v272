package net.swordie.webapi;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.Collection;
import java.util.List;

/** The TLS setup of the web API's own HTTPS port: a PKCS12 keystore, or a PEM certificate chain with a PKCS8 PEM key. */
public final class WebTls {

    private static final String KEY_ALIAS = "web";
    private static final String PEM_KEY_HEADER = "-----BEGIN PRIVATE KEY-----";
    private static final String PEM_KEY_FOOTER = "-----END PRIVATE KEY-----";
    private static final List<String> KEY_ALGORITHMS = List.of("RSA", "EC", "RSASSA-PSS", "Ed25519");

    private WebTls() {
    }

    public static boolean isConfigured(String keystore, String certPem, String keyPem) {
        return !keystore.isBlank() || !certPem.isBlank() && !keyPem.isBlank();
    }

    /** @throws IOException with a message for the server owner when the files are missing or unusable */
    public static SSLContext create(String keystore, String keystorePassword, String certPem, String keyPem)
            throws IOException {
        try {
            char[] password = keystorePassword.toCharArray();
            KeyStore store;
            if (!keystore.isBlank()) {
                store = KeyStore.getInstance("PKCS12");
                try (InputStream in = Files.newInputStream(Path.of(keystore))) {
                    store.load(in, password);
                }
            } else {
                store = fromPem(Path.of(certPem), Path.of(keyPem), password);
            }
            KeyManagerFactory keys = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            keys.init(store, password);
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(keys.getKeyManagers(), null, null);
            return context;
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IOException("the certificate or key can't be used: " + e.getMessage(), e);
        } catch (NoSuchFileException e) {
            throw new IOException("file not found: " + e.getFile(), e);
        }
    }

    private static KeyStore fromPem(Path certFile, Path keyFile, char[] password)
            throws IOException, GeneralSecurityException {
        Collection<? extends Certificate> chain;
        try (InputStream in = Files.newInputStream(certFile)) {
            chain = CertificateFactory.getInstance("X.509").generateCertificates(in);
        }
        if (chain.isEmpty()) {
            throw new GeneralSecurityException("no certificate in " + certFile);
        }
        String text = Files.readString(keyFile, StandardCharsets.US_ASCII);
        int start = text.indexOf(PEM_KEY_HEADER);
        int end = text.indexOf(PEM_KEY_FOOTER);
        if (start < 0 || end < start) {
            throw new GeneralSecurityException(keyFile + " must hold an unencrypted PKCS8 key (BEGIN PRIVATE KEY)");
        }
        byte[] der = Base64.getMimeDecoder().decode(text.substring(start + PEM_KEY_HEADER.length(), end));
        PrivateKey key = null;
        for (String algorithm : KEY_ALGORITHMS) {
            key = privateKey(algorithm, der);
            if (key != null) {
                break;
            }
        }
        if (key == null) {
            throw new GeneralSecurityException("the key in " + keyFile + " is not an RSA, EC or Ed25519 key");
        }
        KeyStore store = KeyStore.getInstance("PKCS12");
        store.load(null, null);
        store.setKeyEntry(KEY_ALIAS, key, password, chain.toArray(new Certificate[0]));
        return store;
    }

    private static PrivateKey privateKey(String algorithm, byte[] der) {
        try {
            return KeyFactory.getInstance(algorithm).generatePrivate(new PKCS8EncodedKeySpec(der));
        } catch (GeneralSecurityException e) {
            return null;
        }
    }
}
