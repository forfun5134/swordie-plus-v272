package net.swordie.ms.world.field;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobAppearType;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * A boss that entered with its effect is re-sent standing. GMS (Guardian Angel Slime Normal Clear, 21:50:33 and
 * 21:50:34, the same object) sends appear type 1 with its option first, then FF with no option, 4 bytes shorter;
 * sent as REGEN the slime, which has no regen action, closed the v272 client on re-entering 160040000.
 */
public class BossEntranceOnceTest {

    private static final int FIELD_ID = 160040000;
    private static final int SLIME = BossConstants.GUARDIAN_ANGEL_SLIME_NORMAL_MOB;
    private static final int CHAR_ID = 0x120;
    /** x 531, y -1089: the slime's spawn point. */
    private static final String POSITION = "1302BFFB";
    /** move action, current and home foothold, the controller-target byte. */
    private static final int HEAD_AFTER_POSITION = 1 + 2 + 2 + 1;
    private static final String ENTRANCE = "01" + "00000000" + "FF" + "64000000";
    private static final String STANDING = "FF" + "FF" + "64000000";

    @Rule
    public StandInDatabase database = new StandInDatabase();

    private static Field field() {
        return new Field(FIELD_ID) {
            @Override
            public FieldInfo getInfo() {
                return new FieldInfo(FIELD_ID);
            }

            @Override
            public void execUserEnterScript(Char chr) {
            }
        };
    }

    private static Mob slime() {
        Mob mob = new Mob(SLIME) {
            @Override
            public MobInfo getMobInfo() {
                return new MobInfo(SLIME);
            }
        };
        mob.setObjectId(0x0F4242);
        mob.setPosition(new Position(531, -1089));
        mob.setCurFoodhold(new Foothold(81, 0, 0));
        mob.setHomeFoothold(new Foothold(81, 0, 0));
        mob.setAppearType(MobAppearType.REGEN);
        mob.setAfterAttack(-1);
        mob.setCurrentAction(0);
        mob.setEliteGrade(-1);
        return mob;
    }

    private static Char recording(List<Packet> sent) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setId(CHAR_ID);
        var client = new Client(null, new byte[4], new byte[4]) {
            @Override
            public void write(Packet packet) {
                sent.add(packet);
            }
        };
        client.setChr(chr);
        chr.setClient(client);
        chr.setUser(new User());
        chr.getAccount().setUnion(new Union());
        AvatarLook look = new AvatarLook(true);
        look.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setAvatarLook(look);
        return chr;
    }

    private static Packet first(List<Packet> sent, OutHeader header) {
        return sent.stream().filter(p -> p.getHeader() == header.getValue()).findFirst().orElseThrow();
    }

    /** The appear type and what follows it up to the max HP percent. */
    private static String appear(Packet packet, int length) {
        String hex = HexFormat.of().withUpperCase().formatHex(packet.getData());
        int pos = hex.indexOf(POSITION);
        assertTrue(hex, pos >= 0);
        int start = pos + POSITION.length() + HEAD_AFTER_POSITION * 2;
        return hex.substring(start, start + length);
    }

    @Test
    public void theSlimeIsReSentStandingAfterItsEntrance() {
        List<Packet> sent = new ArrayList<>();
        Field field = field();
        Char chr = recording(sent);
        field.addChar(chr);
        field.spawnLifesForChar(chr);
        sent.clear();
        Mob mob = slime();
        field.spawnLife(mob, null);
        Packet entrance = first(sent, OutHeader.MOB_ENTER_FIELD);
        assertEquals(ENTRANCE, appear(entrance, ENTRANCE.length()));
        assertEquals(MobAppearType.NORMAL, mob.getAppearType());

        field.removeChar(chr);
        sent.clear();
        field.addChar(chr);
        field.spawnLifesForChar(chr);
        Packet again = first(sent, OutHeader.MOB_ENTER_FIELD);
        assertEquals(STANDING, appear(again, STANDING.length()));
        assertEquals(STANDING, appear(first(sent, OutHeader.MOB_CHANGE_CONTROLLER), STANDING.length()));
        assertEquals(4, entrance.getData().length - again.getData().length);
    }

    @Test
    public void aMonsterThatFadedInStillFadesInForLaterViews() {
        List<Packet> sent = new ArrayList<>();
        Field field = field();
        Char watcher = recording(sent);
        field.addChar(watcher);
        field.spawnLifesForChar(watcher);
        Mob mob = new Mob(100100) {
            @Override
            public MobInfo getMobInfo() {
                return new MobInfo(100100);
            }
        };
        mob.setObjectId(0x0F4243);
        mob.setAppearType(MobAppearType.REGEN);
        field.spawnLife(mob, null);
        assertEquals(MobAppearType.REGEN, mob.getAppearType());
    }
}
