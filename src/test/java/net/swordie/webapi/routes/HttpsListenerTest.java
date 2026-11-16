package net.swordie.webapi.routes;

import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import net.swordie.webapi.TrustedProxies;
import net.swordie.webapi.WebTls;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.X509Certificate;
import java.util.Base64;

public class HttpsListenerTest {

    private static final String PASSWORD = "changeit";
    private static final String ALIAS = "web";

    private Path dir;
    private HttpsServer server;

    @Before
    public void makeCertificate() throws Exception {
        dir = Files.createTempDirectory("webtls");
        String keytool = Path.of(System.getProperty("java.home"), "bin", "keytool").toString();
        Process p = new ProcessBuilder(keytool, "-genkeypair", "-alias", ALIAS, "-keyalg", "RSA", "-keysize", "2048",
                "-dname", "CN=localhost", "-validity", "2", "-storetype", "PKCS12", "-keystore",
                dir.resolve("web.p12").toString(), "-storepass", PASSWORD, "-keypass", PASSWORD)
                .redirectErrorStream(true).start();
        p.getInputStream().readAllBytes();
        Assert.assertEquals(0, p.waitFor());
    }

    @After
    public void cleanUp() throws Exception {
        if (server != null) {
            server.stop(0);
        }
        try (var files = Files.walk(dir)) {
            files.sorted(java.util.Comparator.reverseOrder()).forEach(f -> f.toFile().delete());
        }
    }

    private int start(SSLContext tls) throws Exception {
        server = HttpsServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setHttpsConfigurator(new HttpsConfigurator(tls));
        server.createContext("/secure", exchange -> {
            int status = 200;
            try {
                LoginRoute.requireSecure(exchange, true, false, new TrustedProxies(""));
            } catch (jakarta.ws.rs.ForbiddenException e) {
                status = 403;
            }
            exchange.sendResponseHeaders(status, -1);
            exchange.close();
        });
        server.start();
        return server.getAddress().getPort();
    }

    private static int get(int port) throws Exception {
        SSLContext trustAll = SSLContext.getInstance("TLS");
        trustAll.init(null, new TrustManager[]{new X509TrustManager() {
            public void checkClientTrusted(X509Certificate[] chain, String type) {
            }

            public void checkServerTrusted(X509Certificate[] chain, String type) {
            }

            public X509Certificate[] getAcceptedIssuers() {
                return new X509Certificate[0];
            }
        }}, null);
        var connection = (HttpsURLConnection) new URL("https://localhost:" + port + "/secure").openConnection();
        connection.setSSLSocketFactory(trustAll.getSocketFactory());
        connection.setHostnameVerifier((host, session) -> true);
        int status = connection.getResponseCode();
        try (InputStream in = status < 400 ? connection.getInputStream() : connection.getErrorStream()) {
            if (in != null) {
                in.readAllBytes();
            }
        }
        return status;
    }

    @Test
    public void requestOnTheKeystoreListenerPassesRequireSecure() throws Exception {
        var tls = WebTls.create(dir.resolve("web.p12").toString(), PASSWORD, "", "");
        Assert.assertEquals(200, get(start(tls)));
    }

    @Test
    public void pemCertificateAndKeyWork() throws Exception {
        KeyStore store = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(dir.resolve("web.p12"))) {
            store.load(in, PASSWORD.toCharArray());
        }
        var mime = Base64.getMimeEncoder(64, "\n".getBytes());
        String cert = "-----BEGIN CERTIFICATE-----\n" + mime.encodeToString(store.getCertificate(ALIAS).getEncoded())
                + "\n-----END CERTIFICATE-----\n";
        String key = "-----BEGIN PRIVATE KEY-----\n"
                + mime.encodeToString(store.getKey(ALIAS, PASSWORD.toCharArray()).getEncoded())
                + "\n-----END PRIVATE KEY-----\n";
        Files.writeString(dir.resolve("cert.pem"), cert);
        Files.writeString(dir.resolve("key.pem"), key);
        var tls = WebTls.create("", "", dir.resolve("cert.pem").toString(), dir.resolve("key.pem").toString());
        Assert.assertEquals(200, get(start(tls)));
    }

    @Test
    public void wrongKeystorePasswordIsReportedNotThrownAsCrash() {
        try {
            WebTls.create(dir.resolve("web.p12").toString(), "wrong", "", "");
            Assert.fail();
        } catch (java.io.IOException expected) {
            Assert.assertNotNull(expected.getMessage());
        }
    }
}
