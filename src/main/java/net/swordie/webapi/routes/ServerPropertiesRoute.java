package net.swordie.webapi.routes;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.InternalServerErrorException;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import net.swordie.ms.ServerPropertiesFile;
import net.swordie.ms.ServerPropertyTable;
import net.swordie.ms.ServerPropertyTable.Setting;
import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.User;
import net.swordie.webapi.ApiConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

/**
 * The launcher's server.properties page: the settings in resources/data/server-properties.tsv, never any other key.
 * Needs the login token of an Admin account.
 * <p>
 * GET /api/admin/server-properties  {"settings": [{key, type, choices, section, simple, restart, label, description,
 *                                   default, value (in server.properties, null if absent), effective (what the server
 *                                   uses now), fromEnv}], "restartPending"}
 * PUT /api/admin/server-properties  {"changes": {"key": "value" or null}}: null takes the line out (back to the
 *                                   default); answers the GET shape plus restartNeeded. A setting with restart 0 is
 *                                   used at once, the others at the next start.
 */
@Path("/admin/server-properties")
public class ServerPropertiesRoute extends BaseResource {

    private static final Logger log = LogManager.getLogger(ServerPropertiesRoute.class);

    @GET
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> list(@HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireAdmin(token);
        return view(readFile());
    }

    @PUT
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> save(Map<String, Object> body, @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        Map<String, Setting> table = ServerPropertyTable.settings();
        Map<String, String> changes = validate(body, table);
        boolean restartNeeded;
        Properties after;
        synchronized (ServerPropertiesFile.class) {
            Properties before = readFile();
            try {
                ServerPropertiesFile.write(ServerSettings.file(), changes);
            } catch (IOException e) {
                log.error("[Admin] " + admin.getName() + ": could not write server.properties: " + e.getMessage());
                throw new InternalServerErrorException("server.properties couldn't be written: " + e.getMessage());
            }
            after = readFile();
            restartNeeded = false;
            for (String key : changes.keySet()) {
                boolean changed = !Objects.equals(before.getProperty(key), after.getProperty(key));
                if (!changed) {
                    continue;
                }
                if (table.get(key).restart()) {
                    restartNeeded = true;
                } else {
                    ServerSettings.setLive(key, after.getProperty(key));
                }
            }
        }
        log.info("[Admin] " + admin.getName() + ": server.properties " + String.join(", ", changes.keySet()));
        Map<String, Object> res = view(after);
        res.put("restartNeeded", restartNeeded);
        return res;
    }

    /** @return the changes as they are written, or a 400 naming the first key that isn't in the table or doesn't fit */
    static Map<String, String> validate(Map<String, Object> body, Map<String, Setting> table) {
        Object raw = body == null ? null : body.get("changes");
        if (!(raw instanceof Map<?, ?> sent) || sent.isEmpty()) {
            throw new BadRequestException("Send {\"changes\": {\"key\": \"value\" or null}}.");
        }
        Map<String, String> changes = new LinkedHashMap<>();
        for (Map.Entry<?, ?> e : sent.entrySet()) {
            String key = String.valueOf(e.getKey());
            Setting s = table.get(key);
            if (s == null) {
                throw new BadRequestException(key + " can't be changed here.");
            }
            Object v = e.getValue();
            if (v instanceof Map || v instanceof List) {
                throw new BadRequestException(key + ": send the value as text, or null.");
            }
            try {
                changes.put(key, v == null ? null : s.normalize(String.valueOf(v)));
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException(ex.getMessage());
            }
        }
        return changes;
    }

    private static Properties readFile() {
        try {
            return ServerPropertiesFile.read(ServerSettings.file());
        } catch (IOException e) {
            throw new InternalServerErrorException("server.properties couldn't be read: " + e.getMessage());
        }
    }

    static Map<String, Object> view(Properties file) {
        List<Map<String, Object>> rows = new ArrayList<>();
        boolean restartPending = false;
        for (Setting s : ServerPropertyTable.settings().values()) {
            String value = file.getProperty(s.key());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("key", s.key());
            m.put("type", s.type().id());
            m.put("choices", s.choices());
            m.put("section", s.section());
            m.put("simple", s.simple());
            m.put("restart", s.restart());
            m.put("label", s.label());
            m.put("description", s.description());
            m.put("default", ServerSettings.defaultValue(s.key()));
            m.put("value", value);
            m.put("effective", ServerSettings.current(s.key()));
            m.put("fromEnv", ServerSettings.isFromEnv(s.key()));
            rows.add(m);
            restartPending |= s.restart() && !Objects.equals(value, ServerSettings.fileValueInUse(s.key()));
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("settings", rows);
        res.put("restartPending", restartPending);
        return res;
    }
}
