package net.swordie.webapi.routes;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import net.swordie.ms.Server;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.ClientSocket;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.World;
import net.swordie.webapi.ApiConstants;
import net.swordie.webapi.protocol.result.StatusResult;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Path("/status")
public class StatusRoute {

    @GET
    @Path("")
    @Produces({MediaType.APPLICATION_JSON})
    public StatusResult getStatus() {
        var result = new StatusResult();
        // Player Count
        result.playerCount = countListedOnline();

        // Server Started Time
        result.startTime = Server.getInstance().getStartedTime().toString();

        // Server Version
        result.version = String.format("%s.%s", ServerConstants.VERSION, ServerConstants.MINOR_VERSION);

        // Shutdown
        result.isShutdown = Server.getInstance().isInShutdown();
        result.remainingMin = Server.getInstance().getMinutesRemaining();
        result.shutdownMin = Server.getInstance().getShutdownScheduledMinutes();

        return result;
    }

    /** The login port and every running world's channel ports, each with the port the client dials. */
    @GET
    @Path("ports")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> getPorts() {
        List<Map<String, Object>> worlds = new ArrayList<>();
        for (World world : Server.getInstance().getWorlds()) {
            List<Map<String, Object>> channels = new ArrayList<>();
            for (Channel channel : world.getChannels()) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("channel", channel.getChannelId());
                entry.putAll(ports(channel.getPort()));
                channels.add(entry);
            }
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("id", world.getWorldId().getVal());
            entry.put("name", world.getName());
            entry.put("channels", channels);
            worlds.add(entry);
        }
        Map<String, Object> answer = new LinkedHashMap<>();
        answer.put("login", ports(ServerConstants.LOGIN_PORT));
        answer.put("worlds", worlds);
        return answer;
    }

    private static Map<String, Object> ports(int listen) {
        Map<String, Object> ports = new LinkedHashMap<>();
        ports.put("listen", listen);
        ports.put("dial", ClientSocket.clientPort(listen));
        return ports;
    }

    /** Online characters, without hidden GMs, unlisted ones, and staff when WEB_HIDE_STAFF is on. */
    private static int countListedOnline() {
        int n = 0;
        for (World world : Server.getInstance().getWorlds()) {
            for (Channel channel : world.getChannels()) {
                for (Char chr : new java.util.ArrayList<>(channel.getChars().values())) {
                    if (!chr.isHidden() && !ServerHooks.isUnlisted(chr) && (!ServerConstants.WEB_HIDE_STAFF
                            || chr.getUser() == null || chr.getUser().isPlayer())) {
                        n++;
                    }
                }
            }
        }
        return n;
    }

}
