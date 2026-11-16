package net.swordie.webapi.routes;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpsExchange;
import jakarta.ws.rs.ForbiddenException;
import net.swordie.webapi.TrustedProxies;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;

public class LoginRouteProxyTest {

    private static final String WEBSITE = "203.0.113.7";
    private static final String VISITOR = "198.51.100.23";
    private static final String LAN_PROXY = "192.168.1.20";

    private static <T extends HttpExchange> T exchange(Class<T> type, String from, String... headers) {
        T exchange = Mockito.mock(type);
        try {
            Mockito.when(exchange.getRemoteAddress()).thenReturn(new InetSocketAddress(InetAddress.getByName(from), 40000));
        } catch (UnknownHostException e) {
            throw new AssertionError(e);
        }
        Headers h = new Headers();
        for (int i = 0; i < headers.length; i += 2) {
            h.add(headers[i], headers[i + 1]);
        }
        Mockito.when(exchange.getRequestHeaders()).thenReturn(h);
        return exchange;
    }

    private static HttpExchange http(String from, String... headers) {
        return exchange(HttpExchange.class, from, headers);
    }

    private static void secure(HttpExchange exchange, TrustedProxies proxies) {
        LoginRoute.requireSecure(exchange, true, true, proxies);
    }

    @Test
    public void listedProxyForwardedAddressIsTheVisitor() {
        var proxies = new TrustedProxies(WEBSITE);
        Assert.assertEquals(VISITOR, LoginRoute.clientAddress(http(WEBSITE, "X-Forwarded-For", VISITOR), false, proxies));
    }

    @Test
    public void unlistedAddressForwardedHeaderIsIgnored() {
        var proxies = new TrustedProxies("192.0.2.1");
        Assert.assertEquals(WEBSITE, LoginRoute.clientAddress(http(WEBSITE, "X-Forwarded-For", VISITOR), false, proxies));
        Assert.assertEquals(WEBSITE, LoginRoute.clientAddress(http(WEBSITE, "X-Forwarded-For", VISITOR), true, proxies));
    }

    @Test
    public void cidrRangeMatches() {
        var proxies = new TrustedProxies("10.1.0.0/16, 203.0.113.0/24");
        Assert.assertEquals(VISITOR, LoginRoute.clientAddress(http("203.0.113.200", "X-Forwarded-For", VISITOR), false, proxies));
        Assert.assertEquals("10.2.0.5", LoginRoute.clientAddress(http("10.2.0.5", "X-Forwarded-For", VISITOR), false, proxies));
    }

    @Test
    public void trustedHopsAreSkippedFromTheRight() {
        var proxies = new TrustedProxies(WEBSITE + ", 192.0.2.9");
        var exchange = http(WEBSITE, "X-Forwarded-For", "1.1.1.1, " + VISITOR + ", 192.0.2.9");
        Assert.assertEquals(VISITOR, LoginRoute.clientAddress(exchange, false, proxies));
    }

    @Test
    public void loopbackProxyStillNeedsTheSwitchAndUsesTheLastHop() {
        var none = new TrustedProxies("");
        var exchange = http("127.0.0.1", "X-Forwarded-For", "1.1.1.1, " + VISITOR);
        Assert.assertEquals(VISITOR, LoginRoute.clientAddress(exchange, true, none));
        Assert.assertEquals("127.0.0.1", LoginRoute.clientAddress(exchange, false, none));
    }

    @Test
    public void listedProxyOnTheLocalNetworkSayingHttpsIsSecure() {
        LoginRoute.requireSecure(http(LAN_PROXY, "X-Forwarded-For", VISITOR, "X-Forwarded-Proto", "https"), true, false,
                new TrustedProxies(LAN_PROXY));
    }

    @Test(expected = ForbiddenException.class)
    public void listedProxyOnTheInternetSayingHttpsOverPlainHttpIsRefused() {
        secure(http(WEBSITE, "X-Forwarded-For", VISITOR, "X-Forwarded-Proto", "https"), new TrustedProxies(WEBSITE));
    }

    @Test
    public void listedProxyOnTheInternetOnTheHttpsPortIsSecure() {
        secure(exchange(HttpsExchange.class, WEBSITE, "X-Forwarded-For", VISITOR), new TrustedProxies(WEBSITE));
    }

    @Test(expected = ForbiddenException.class)
    public void listedProxyOverPlainHttpIsRefused() {
        secure(http(WEBSITE, "X-Forwarded-For", VISITOR), new TrustedProxies(WEBSITE));
    }

    @Test(expected = ForbiddenException.class)
    public void unlistedAddressClaimingHttpsIsRefused() {
        secure(http(WEBSITE, "X-Forwarded-For", VISITOR, "X-Forwarded-Proto", "https"), new TrustedProxies(""));
    }

    @Test
    public void requestOnTheHttpsListenerIsSecure() {
        secure(exchange(HttpsExchange.class, WEBSITE), new TrustedProxies(""));
    }

    @Test(expected = ForbiddenException.class)
    public void plainRequestFromOutsideIsRefused() {
        secure(http(WEBSITE), new TrustedProxies(""));
    }

    @Test
    public void loopbackProgramAndProxyStillWork() {
        var none = new TrustedProxies("");
        secure(http("127.0.0.1"), none);
        secure(http("127.0.0.1", "X-Forwarded-For", VISITOR, "X-Forwarded-Proto", "https"), none);
    }
}
