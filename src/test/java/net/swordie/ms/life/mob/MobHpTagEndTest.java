package net.swordie.ms.life.mob;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/**
 * Von Leon Hard (8840014, Mob.wz info/HPgaugeHide 1, hpTagColor 1, hpTagBgcolor 5) gets no HP tag on a hit in GMS
 * v272, only MOB_HP_INDICATOR; at his death one tag with HP -1 comes right before his MOB_LEAVE_FIELD.
 */
public class MobHpTagEndTest {

    private static final int VON_LEON_HARD = 8840014;

    private final List<String> sent = new ArrayList<>();

    private Mob vonLeon() {
        MobInfo info = new MobInfo(VON_LEON_HARD);
        info.setBoss(true);
        info.setHpTagColor(1);
        info.setHpTagBgcolor(5);
        info.setHPgaugeHide(true);
        MobData.addMob(info);
        Mob mob = new Mob(VON_LEON_HARD) {
            @Override
            public void distributeExp() {
            }

            @Override
            public void dropDrops() {
            }
        };
        mob.setObjectId(0x9177CA);
        mob.setMaxHp(10_500_000_000L);
        mob.setHp(10_500_000_000L);
        mob.setField(new Field(211070400) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                sent.add(OutHeader.getOutHeaderByOp(outPacket.getHeader()).name());
            }

            @Override
            public void onMobDeath(Mob dead) {
            }
        });
        return mob;
    }

    @Test
    public void theEndTagIsTheGmsOne() {
        assertBytes("2F03 09 4EE38600 FFFFFFFFFFFFFFFF 00752B7D00000000 01 05",
                FieldPacket.fieldEffect(FieldEffect.mobHPTagEndFieldEffect(vonLeon())));
    }

    @Test
    public void aHitSendsOnlyTheHpIndicator() {
        Mob mob = vonLeon();
        mob.setHp(10_000_000_000L);
        mob.sendHpUpdate();
        assertEquals(List.of("MOB_HP_INDICATOR"), sent);
        assertFalse(mob.hasHpTag());
    }

    @Test
    public void theEndTagComesRightBeforeTheLeave() {
        Mob mob = vonLeon();
        mob.setHp(0);
        mob.die(true);
        int leave = sent.indexOf("MOB_LEAVE_FIELD");
        assertEquals("FIELD_EFFECT", sent.get(leave - 1));
        assertEquals(1, sent.stream().filter("FIELD_EFFECT"::equals).count());
    }
}
