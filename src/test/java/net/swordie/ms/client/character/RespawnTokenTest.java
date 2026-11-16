package net.swordie.ms.client.character;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.ReviveType;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.*;

/** A Respawn Token turns the death window into the token's one and is used up by the revive that answers it. */
public class RespawnTokenTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    private static final int FIELD_ID = 100000000;
    private static final int TOKEN_ID = 601;
    private static final int TAKE_TOKEN = ReviveType.UPGRADETOMB.getVal();

    private static Char player(long tokenExpiry) {
        Char chr = WorldTestUtil.player(WorldType.Reboot);
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(Packet packet) {
            }
        };
        client.setChr(chr);
        chr.setClient(client);
        var info = new FieldInfo(FIELD_ID);
        chr.setField(new Field(FIELD_ID) {
            @Override public FieldInfo getInfo() {
                return info;
            }
        });
        if (tokenExpiry >= 0) {
            Item token = new Item();
            token.setId(TOKEN_ID);
            token.setBagIndex(1);
            token.setItemId(ItemConstants.RESPAWN_TOKEN);
            token.setQuantity(2);
            token.setInvType(InvType.CASH);
            token.setDateExpire(tokenExpiry == 0 ? FileTime.MAX_TIME() : FileTime.fromEpochMillis(tokenExpiry));
            chr.getCashInventory().addItem(token);
        }
        return chr;
    }

    @Test public void tokenWindowThenOneTokenForTheRevive() {
        Char chr = player(0);
        assertEquals(ReviveType.RESPAWN_TOKEN, DeathPenaltyModule.reviveType(chr, false));
        assertTrue(DeathPenaltyModule.useRespawnToken(chr, TAKE_TOKEN));
        assertEquals(1, chr.getCashInventory().getQuantity(ItemConstants.RESPAWN_TOKEN));
        assertFalse("One offer, one revive", DeathPenaltyModule.useRespawnToken(chr, TAKE_TOKEN));
        assertEquals(1, chr.getCashInventory().getQuantity(ItemConstants.RESPAWN_TOKEN));
    }

    @Test public void cancelRevivesInTownAndKeepsTheToken() {
        Char chr = player(0);
        DeathPenaltyModule.reviveType(chr, false);
        assertFalse(DeathPenaltyModule.useRespawnToken(chr, ReviveType.NORMAL.getVal()));
        assertEquals(2, chr.getCashInventory().getQuantity(ItemConstants.RESPAWN_TOKEN));
        assertFalse("The offer ends with the revive", chr.isRespawnTokenOffered());
    }

    @Test public void bossWindowAndExpiredOrMissingTokensKeepTheNormalRevive() {
        Char boss = player(0);
        assertEquals(ReviveType.BOSS, DeathPenaltyModule.reviveType(boss, true));
        assertFalse(DeathPenaltyModule.useRespawnToken(boss, TAKE_TOKEN));
        assertEquals(2, boss.getCashInventory().getQuantity(ItemConstants.RESPAWN_TOKEN));

        Char expired = player(System.currentTimeMillis() - 1000);
        assertEquals(ReviveType.NORMAL, DeathPenaltyModule.reviveType(expired, false));
        assertFalse(DeathPenaltyModule.useRespawnToken(expired, TAKE_TOKEN));

        assertEquals(ReviveType.NORMAL, DeathPenaltyModule.reviveType(player(-1), false));
    }
}
