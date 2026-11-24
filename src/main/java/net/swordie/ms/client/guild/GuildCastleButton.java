package net.swordie.ms.client.guild;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.Stage;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.scripts.ScriptType;

/**
 * The guild window's Go to Guild Castle button. The client calls RPC 57 with an int 0 on the player's own
 * AUserController (USER_ACTOR_RPC 09 xx 0A00 &lt;object&gt; 3900 00000000), so the button does nothing until that
 * controller came in a SET_FIELD. GMS answers a guild master with the Maple Administrator's Guild Castle offer
 * (1109 ren-guildcastle 22:07:22.385, script q66651s) and anyone else with quest-ex 66704 "" and the "has not yet
 * activated the Guild Castle" line (1111-night 2234 Channel 1.txt 23:52:17.004), both from q66651s here.
 */
public final class GuildCastleButton {

    public static final int RPC = 57;
    static final int STORY = 66704;
    static final int OFFER_QUEST = 66651;
    static final String OFFER_SCRIPT = "q66651s";

    private GuildCastleButton() {
    }

    /** Whether this call was the button: RPC 57 on the character's own user controller. */
    public static boolean onCall(Char chr, int objectId, int rpc) {
        if (rpc != RPC || objectId != Stage.userControllerId(chr)) {
            return false;
        }
        Guild guild = chr.getGuild();
        if (guild == null) {
            return true;
        }
        if (!guild.isGuildMaster(chr)) {
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(STORY, "")));
        }
        chr.getScriptManager().startScript(OFFER_QUEST, OFFER_SCRIPT, ScriptType.Quest);
        return true;
    }
}
