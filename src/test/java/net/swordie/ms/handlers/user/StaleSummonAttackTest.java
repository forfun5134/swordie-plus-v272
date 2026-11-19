package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** A summon attack still in flight after a map change names a summon of the old field; here that id is another object. */
public class StaleSummonAttackTest {

    private static final int STALE_SUMMON_OID = 0x0F4255;
    private static final int OLD_FIELD_MOB_A = 0x0F4262;
    private static final int OLD_FIELD_MOB_B = 0x0F4267;
    private static final int MOB_TEMPLATE = 0x2032F8;
    private static final long HP = 1_000_000;

    /** Lethe's Summon Basic attack of 192001002 the v272 client sent right after entering the next field. */
    private static final String STALE_ATTACK = "55 42 0F 00 FF FF FF FF A1 CE 0F 00 EA B3 71 0B 00 00 00 00 00 00 00 00 01 00 00 00 00 00 00 0C 00 53 75 6D 6D 6F 6E 20 42 61 73 69 63 A1 CE 0F 00 00 00 00 00 00 0A 22 00 78 07 E7 FF 91 07 C2 FF 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 62 42 0F 00 F8 32 20 00 07 00 00 00 00 00 00 00 00 00 02 F8 32 20 00 01 DE 07 E7 FF DA 07 E7 FF 64 00 00 00 EF 00 00 00 00 00 00 00 00 00 00 00 00 00 00 8B 04 00 00 00 00 00 00 46 01 00 00 00 00 00 00 00 00 00 00 00 01 BD 07 B3 FF F9 07 E7 FF DD 07 CD FF 00 00 00 00 00 00 00 00 00 00 F8 32 20 00 87 DC 10 8B 03 00 00 00 00 00 00 00 1B 9A E6 5C 01 00 00 00 62 94 DD 20 07 00 00 00 D2 BA 41 D2 67 42 0F 00 F8 32 20 00 07 00 00 00 00 00 00 00 00 00 02 F8 32 20 00 01 88 07 E7 FF 84 07 E7 FF 64 00 00 00 35 01 00 00 00 00 00 00 00 00 00 00 00 00 00 EF 02 00 00 00 00 00 00 7F 02 00 00 00 00 00 00 00 00 00 00 00 01 67 07 B3 FF A3 07 E7 FF 87 07 CD FF 00 00 00 00 00 00 00 00 00 00 F8 32 20 00 87 DC 10 8B 03 00 00 00 00 00 00 00 1B 9A E6 5C 01 00 00 00 62 94 DD 20 07 00 00 00 D2 BA 41 D2 67 83 0A E4";

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static byte[] bytes(String hex) {
        String[] parts = hex.trim().split(" ");
        byte[] out = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            out[i] = (byte) Integer.parseInt(parts[i], 16);
        }
        return out;
    }

    private static Mob mob(int objectId) {
        Mob mob = new Mob(MOB_TEMPLATE);
        mob.setObjectId(objectId);
        mob.setMaxHp(HP);
        mob.setHp(HP);
        return mob;
    }

    @Test
    public void anAttackFromAnIdThatIsNoSummonHereIsDroppedWithoutAnError() {
        MobData.addMob(new MobInfo(MOB_TEMPLATE));
        Char chr = WorldTestUtil.player(WorldType.Normal);
        Field field = new Field(450011450) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
            }
        };
        chr.setField(field);
        field.addLife(mob(STALE_SUMMON_OID));
        Mob a = mob(OLD_FIELD_MOB_A);
        Mob b = mob(OLD_FIELD_MOB_B);
        field.addLife(a);
        field.addLife(b);
        Client c = new Client(null, new byte[4], new byte[4]);
        c.setChr(chr);

        AttackHandler.handleSummonedAttack(c, new InPacket(bytes(STALE_ATTACK)));

        assertEquals(HP, a.getHp());
        assertEquals(HP, b.getHp());
    }
}
