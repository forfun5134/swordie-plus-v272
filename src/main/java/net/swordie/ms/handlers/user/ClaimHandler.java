package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.ClaimReports;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.ClaimResult;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Player reports from the client's report window (USER_CLAIM_REQUEST, sent by 272 0x145fea040). */
public class ClaimHandler {
    private static final Logger log = LogManager.getLogger(ClaimHandler.class);

    @Handler(op = InHeader.USER_CLAIM_REQUEST)
    public static void handleUserClaimRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        if (chr == null) {
            return;
        }
        int type = inPacket.decodeByte();
        String name = inPacket.decodeString();
        String reason = inPacket.decodeString();
        int chatLogBytes = inPacket.getUnreadAmount();
        Char target = c.getWorld().getCharByName(name);
        ClaimResult.Type refusal = refusal(chr, target);
        if (refusal != null) {
            chr.write(ClaimResult.packet(ClaimResult.of(refusal)));
            return;
        }
        int used = ClaimReports.add(chr);
        log.warn("[Report] {} ({}) reported {} ({}) type {} on channel {} map {}: \"{}\" ({} bytes of chat log)",
                chr.getName(), chr.getId(), target.getName(), target.getId(), type, c.getChannel(),
                chr.getFieldID(), reason, chatLogBytes);
        chr.write(ClaimResult.packet(ClaimResult.registered(ClaimReports.PER_DAY, used)));
    }

    private static ClaimResult.Type refusal(Char chr, Char target) {
        if (target == null) {
            return ClaimResult.Type.CHECK_NAME;
        }
        if (target.getId() == chr.getId()) {
            return ClaimResult.Type.CANNOT_REPORT_SELF;
        }
        if (target.getClient() == null || target.getClient().getChannel() != chr.getClient().getChannel()) {
            return ClaimResult.Type.OTHER_CHANNEL;
        }
        if (!ClaimReports.canReport(chr)) {
            return ClaimResult.Type.LIMIT_EXCEEDED;
        }
        return null;
    }
}
