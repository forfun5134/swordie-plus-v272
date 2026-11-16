package net.swordie.webapi;

import org.junit.Assert;
import org.junit.Test;

import java.io.IOException;

public class WebTlsTest {

    @Test
    public void missingKeystoreGivesAReadableError() {
        try {
            WebTls.create("no-such-file.p12", "x", "", "");
            Assert.fail();
        } catch (IOException e) {
            Assert.assertTrue(e.getMessage().contains("no-such-file.p12"));
        }
    }

    @Test
    public void nothingConfiguredMeansNoHttps() {
        Assert.assertFalse(WebTls.isConfigured("", "cert.pem", ""));
        Assert.assertTrue(WebTls.isConfigured("a.p12", "", ""));
        Assert.assertTrue(WebTls.isConfigured("", "cert.pem", "key.pem"));
    }
}
