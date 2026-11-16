package net.swordie.webapi.routes;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpExchange;
import org.junit.Assert;
import org.junit.Test;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;

/**
 * Whose address a web API request counts as (audit F-34, Review Focus 4). It keys the login and account-creation
 * limits, so a caller that could pick it could try passwords without limit.
 */
public class ClientAddressTest {

    private static HttpExchange request(String from, String forwardedFor) {
        Headers headers = new Headers();
        if (forwardedFor != null) {
            headers.add("X-Forwarded-For", forwardedFor);
        }
        return new HttpExchange() {
            @Override public Headers getRequestHeaders() { return headers; }
            @Override public Headers getResponseHeaders() { return new Headers(); }
            @Override public URI getRequestURI() { return URI.create("/api/login"); }
            @Override public String getRequestMethod() { return "POST"; }
            @Override public HttpContext getHttpContext() { return null; }
            @Override public void close() { }
            @Override public InputStream getRequestBody() { return InputStream.nullInputStream(); }
            @Override public OutputStream getResponseBody() { return OutputStream.nullOutputStream(); }
            @Override public void sendResponseHeaders(int code, long length) { }
            @Override public InetSocketAddress getRemoteAddress() { return new InetSocketAddress(from, 50000); }
            @Override public int getResponseCode() { return -1; }
            @Override public InetSocketAddress getLocalAddress() { return new InetSocketAddress("127.0.0.1", 3000); }
            @Override public String getProtocol() { return "HTTP/1.1"; }
            @Override public Object getAttribute(String name) { return null; }
            @Override public void setAttribute(String name, Object value) { }
            @Override public void setStreams(InputStream in, OutputStream out) { }
            @Override public com.sun.net.httpserver.HttpPrincipal getPrincipal() { return null; }
        };
    }

    /**
     * Without web.trustForwardedFor (nothing sits in front of port 3000 on this PC), a local program can't pick its own
     * address. The cases pass the setting rather than read this server's server.properties.
     */
    @Test
    public void aLoopbackRequestWithXForwardedFor192_168_1_50IsTreatedAsLoopbackNotLan() {
        Assert.assertEquals("127.0.0.1", LoginRoute.clientAddress(request("127.0.0.1", "192.168.1.50"), false));
    }

    @Test
    public void aLanRequestCannotClaimAnotherAddress() {
        Assert.assertEquals("192.168.1.20", LoginRoute.clientAddress(request("192.168.1.20", "127.0.0.1"), false));
    }

    /** Only a request from this PC (the proxy's) is read through X-Forwarded-For. */
    @Test
    public void behindAProxyALanRequestStillCannotClaimAnotherAddress() {
        Assert.assertEquals("192.168.1.20", LoginRoute.clientAddress(request("192.168.1.20", "127.0.0.1"), true));
    }

    /** With a proxy on this PC, the address it appended (the last one) counts, not one the visitor sent in front. */
    @Test
    public void behindAProxyTheLastForwardedAddressCounts() {
        Assert.assertEquals("203.0.113.9",
                LoginRoute.clientAddress(request("127.0.0.1", "6.6.6.6, 203.0.113.9"), true));
    }

    /** The character lookup limit counts by the same address, so a new X-Forwarded-For doesn't start a new count. */
    @Test
    public void aLoopbackCallerCannotPassTheLookupLimitWithXForwardedFor() {
        boolean allowed = true;
        for (int i = 0; i <= 60 && allowed; i++) { // the 61st lookup in a minute
            allowed = PublicRoute.allowLookup(request("127.0.0.1", "10.0.0." + i), false);
        }

        Assert.assertFalse(allowed);
    }
}
