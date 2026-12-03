package net.swordie.webapi

import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.KeyStore
import java.security.PrivateKey
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext

/** The TLS setup of the web API's own HTTPS port: a PKCS12 keystore, or a PEM certificate chain with a PKCS8 PEM key. */
object WebTls {

    private const val KEY_ALIAS = "web"
    private const val PEM_KEY_HEADER = "-----BEGIN PRIVATE KEY-----"
    private const val PEM_KEY_FOOTER = "-----END PRIVATE KEY-----"
    private val KEY_ALGORITHMS = listOf("RSA", "EC", "RSASSA-PSS", "Ed25519")

    @JvmStatic
    fun isConfigured(keystore: String, certPem: String, keyPem: String): Boolean =
        keystore.isNotBlank() || certPem.isNotBlank() && keyPem.isNotBlank()

    /** @throws IOException with a message for the server owner when the files are missing or unusable */
    @JvmStatic
    @Throws(IOException::class)
    fun create(keystore: String, keystorePassword: String, certPem: String, keyPem: String): SSLContext {
        try {
            val password = keystorePassword.toCharArray()
            val store: KeyStore = if (keystore.isNotBlank()) {
                KeyStore.getInstance("PKCS12").also { created ->
                    Files.newInputStream(Path.of(keystore)).use { input -> created.load(input, password) }
                }
            } else {
                fromPem(Path.of(certPem), Path.of(keyPem), password)
            }
            val keys = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
            keys.init(store, password)
            val context = SSLContext.getInstance("TLS")
            context.init(keys.keyManagers, null, null)
            return context
        } catch (e: GeneralSecurityException) {
            throw IOException("the certificate or key can't be used: " + e.message, e)
        } catch (e: IllegalArgumentException) {
            throw IOException("the certificate or key can't be used: " + e.message, e)
        } catch (e: NoSuchFileException) {
            throw IOException("file not found: " + e.file, e)
        }
    }

    @Throws(IOException::class, GeneralSecurityException::class)
    private fun fromPem(certFile: Path, keyFile: Path, password: CharArray): KeyStore {
        val chain: Collection<Certificate>
        Files.newInputStream(certFile).use { input ->
            chain = CertificateFactory.getInstance("X.509").generateCertificates(input)
        }
        if (chain.isEmpty()) {
            throw GeneralSecurityException("no certificate in $certFile")
        }
        val text = Files.readString(keyFile, StandardCharsets.US_ASCII)
        val start = text.indexOf(PEM_KEY_HEADER)
        val end = text.indexOf(PEM_KEY_FOOTER)
        if (start < 0 || end < start) {
            throw GeneralSecurityException("$keyFile must hold an unencrypted PKCS8 key (BEGIN PRIVATE KEY)")
        }
        val der = Base64.getMimeDecoder().decode(text.substring(start + PEM_KEY_HEADER.length, end))
        var key: PrivateKey? = null
        for (algorithm in KEY_ALGORITHMS) {
            key = privateKey(algorithm, der)
            if (key != null) {
                break
            }
        }
        if (key == null) {
            throw GeneralSecurityException("the key in $keyFile is not an RSA, EC or Ed25519 key")
        }
        val store = KeyStore.getInstance("PKCS12")
        store.load(null, null)
        store.setKeyEntry(KEY_ALIAS, key, password, chain.toTypedArray())
        return store
    }

    private fun privateKey(algorithm: String, der: ByteArray): PrivateKey? =
        try {
            KeyFactory.getInstance(algorithm).generatePrivate(PKCS8EncodedKeySpec(der))
        } catch (e: GeneralSecurityException) {
            null
        }
}
