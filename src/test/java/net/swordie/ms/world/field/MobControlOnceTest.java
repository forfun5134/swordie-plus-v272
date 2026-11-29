package net.swordie.ms.world.field;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * A respawned monster is given to its controller once. The controller used to be told before the monster's
 * MOB_ENTER_FIELD (a grant for a monster the client didn't have yet) and again with it, so a respawn wave cost the
 * controlling client two MOB_CHANGE_CONTROLLER (about 420 bytes each) and two MOB_NEXT_TARGET_FROM_SVR per monster.
 */
public class MobControlOnceTest {

    private static final int FIELD_ID = 100000000;
    private static final int MOB_ID = 100100;
    private static final int CHAR_ID = 0x130;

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

    private static Mob mob(int objectId) {
        Mob mob = new Mob(MOB_ID) {
            @Override
            public MobInfo getMobInfo() {
                return new MobInfo(MOB_ID);
            }
        };
        mob.setObjectId(objectId);
        return mob;
    }

    private static Char recording(List<Integer> headers) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setId(CHAR_ID);
        var client = new Client(null, new byte[4], new byte[4]) {
            @Override
            public void write(Packet packet) {
                headers.add((int) packet.getHeader());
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

    private static long count(List<Integer> headers, OutHeader header) {
        return headers.stream().filter(h -> h == header.getValue()).count();
    }

    private static Field fieldWithLoadedPlayer(List<Integer> headers) {
        Field field = field();
        Char chr = recording(headers);
        field.addChar(chr);
        field.spawnLifesForChar(chr);
        headers.clear();
        return field;
    }

    @Test
    public void aRespawnedMonsterIsGivenToItsControllerOnce() {
        List<Integer> headers = new ArrayList<>();
        Field field = fieldWithLoadedPlayer(headers);
        field.spawnLife(mob(0x0F4251), null);
        assertEquals(1, count(headers, OutHeader.MOB_ENTER_FIELD));
        assertEquals(1, count(headers, OutHeader.MOB_CHANGE_CONTROLLER));
        assertEquals(1, count(headers, OutHeader.MOB_NEXT_TARGET_FROM_SVR));
    }

    @Test
    public void theGrantStillComesAfterTheMonsterEnters() {
        List<Integer> headers = new ArrayList<>();
        Field field = fieldWithLoadedPlayer(headers);
        field.spawnLife(mob(0x0F4252), null);
        int enter = headers.indexOf((int) OutHeader.MOB_ENTER_FIELD.getValue()); // the int, not a boxed short
        int grant = headers.indexOf((int) OutHeader.MOB_CHANGE_CONTROLLER.getValue());
        assertEquals(headers.toString(), true, enter >= 0 && grant > enter);
    }

    @Test
    public void theFieldStillKnowsTheController() {
        List<Integer> headers = new ArrayList<>();
        Field field = fieldWithLoadedPlayer(headers);
        Mob mob = mob(0x0F4253);
        field.spawnLife(mob, null);
        assertEquals(CHAR_ID, field.getLifeToControllers().get(mob).getId());
    }

    @Test
    public void aMonsterAlreadyInTheMapIsGrantedOnceAfterItEntersForAnArrivingPlayer() {
        List<Integer> headers = new ArrayList<>();
        Field field = field();
        Mob mob = mob(0x0F4241);
        field.spawnLife(mob, null);
        Char chr = recording(headers);
        field.addChar(chr);
        headers.clear();
        field.spawnLifesForChar(chr);
        int enter = headers.indexOf((int) OutHeader.MOB_ENTER_FIELD.getValue());
        int grant = headers.indexOf((int) OutHeader.MOB_CHANGE_CONTROLLER.getValue());
        assertEquals(headers.toString(), 1, count(headers, OutHeader.MOB_CHANGE_CONTROLLER));
        assertEquals(headers.toString(), 1, count(headers, OutHeader.MOB_NEXT_TARGET_FROM_SVR));
        assertEquals(headers.toString(), true, enter >= 0 && grant > enter);
        assertEquals(CHAR_ID, field.getLifeToControllers().get(mob).getId());
    }
}
