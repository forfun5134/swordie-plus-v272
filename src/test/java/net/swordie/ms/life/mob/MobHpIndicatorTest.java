package net.swordie.ms.life.mob;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class MobHpIndicatorTest {

    private static final int TEMPLATE = 8800103;
    private static final int KNIGHT = 8880500;

    private final List<Integer> sent = new ArrayList<>();
    private final List<OutPacket> packets = new ArrayList<>();

    private Mob bossArm() {
        return boss(TEMPLATE);
    }

    private Mob boss(int template) {
        MobInfo info = new MobInfo(template);
        info.setBoss(true);
        MobData.addMob(info);
        Mob mob = new Mob(template);
        mob.setObjectId(1000001);
        mob.setMaxHp(1000);
        mob.setHp(500);
        mob.setField(new Field(280030100) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                sent.add(outPacket.getHeader());
                packets.add(outPacket);
            }
        });
        return mob;
    }

    @Test
    public void bossHpBarUpdatesOnlyWhenThePercentChanges() {
        Mob arm = bossArm();
        arm.heal(5);
        assertEquals(List.of((int) OutHeader.MOB_HP_INDICATOR.getValue(), (int) OutHeader.MOB_DAMAGED.getValue()), sent);
        sent.clear();
        arm.heal(4);
        assertEquals(List.of((int) OutHeader.MOB_DAMAGED.getValue()), sent);
    }

    @Test
    public void blackMageKnightCountsHpInTenthsOfAPercent() {
        Mob knight = boss(KNIGHT);
        knight.setHp(1000);
        knight.setHp(999);
        knight.sendHpUpdate();
        knight.setHp(998);
        knight.sendHpUpdate();
        knight.setHp(998);
        knight.sendHpUpdate();
        assertEquals(2, packets.size());
        assertEquals(999, hpLeft(packets.get(0)));
        assertEquals(998, hpLeft(packets.get(1)));
    }

    private static int hpLeft(OutPacket p) {
        byte[] b = p.getData();
        return (b[6] & 0xff) | (b[7] & 0xff) << 8 | (b[8] & 0xff) << 16 | (b[9] & 0xff) << 24;
    }
}
