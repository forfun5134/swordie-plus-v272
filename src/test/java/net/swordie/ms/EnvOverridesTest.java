package net.swordie.ms;

import org.junit.Assert;
import org.junit.Test;

import java.util.Map;

/** Environment variable names and values for settings. */
public class EnvOverridesTest {

    @Test
    public void namesFollowTheKey() {
        Assert.assertEquals("SWORDIE_NET_LOGIN_PORT", EnvOverrides.name(EnvOverrides.PREFIX, "net.loginPort"));
        Assert.assertEquals("SWORDIE_DATA_WZ_DIR", EnvOverrides.name(EnvOverrides.PREFIX, "data.wzDir"));
        Assert.assertEquals("SWORDIE_NET_WEB_API_PORT", EnvOverrides.name(EnvOverrides.PREFIX, "net.webApiPort"));
        Assert.assertEquals("SWORDIE_DB_BACKUP_DIR", EnvOverrides.name(EnvOverrides.PREFIX, "db.backup.dir"));
        Assert.assertEquals("SWORDIE_WEB_REQUIRE_HTTPS", EnvOverrides.name(EnvOverrides.PREFIX, "web.requireHttps"));
        Assert.assertEquals("SWORDIE_CLIENT_HOOK_SHA256", EnvOverrides.name(EnvOverrides.PREFIX, "client.hookSha256"));
        Assert.assertEquals("SWORDIE_DB_PASSWORD", EnvOverrides.name(EnvOverrides.DB_PREFIX, "password"));
    }

    @Test
    public void blankOrMissingIsNotSet() {
        var env = Map.of("SWORDIE_NET_LOGIN_PORT", " 9484 ", "SWORDIE_DATA_DAT_DIR", "  ");
        Assert.assertEquals("9484", EnvOverrides.get(EnvOverrides.PREFIX, "net.loginPort", env::get));
        Assert.assertNull(EnvOverrides.get(EnvOverrides.PREFIX, "data.datDir", env::get));
        Assert.assertNull(EnvOverrides.get(EnvOverrides.PREFIX, "data.wzDir", env::get));
    }
}
