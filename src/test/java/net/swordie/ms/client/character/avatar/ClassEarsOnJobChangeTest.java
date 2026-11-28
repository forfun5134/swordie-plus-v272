package net.swordie.ms.client.character.avatar;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.jobs.JobManager;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.assertEquals;

/** A character that becomes Ark, Illium, Adele, Khali or Mercedes by a job change gets the class ears. */
public class ClassEarsOnJobChangeTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    @Before public void world() {
        GameDataAssume.dats();
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        Item.setIdAssigner(new IdAssigner<>(Item.class));
    }

    @After public void restore() {
        FeatureOverrides.clear();
    }

    private static Char withJob(int job, EarStyle ear) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.setPosition(new Position(0, 0));
        var look = new AvatarLook(true);
        look.setEarStyle(ear);
        chr.getAvatarData().setAvatarLook(look);
        var field = new Field(100000000);
        field.setChannelInstance(new Channel(WorldId.Bera, 1));
        chr.setField(field);
        var union = new Union();
        union.setPresets(3);
        union.setUnionBoards(new ArrayList<>());
        union.setAccount(chr.getAccount());
        chr.getAccount().setUnion(union);
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setJob(job);
        cs.setLevel(10);
        cs.setHp(100);
        cs.setMaxHp(100);
        chr.setJobHandler(JobManager.getJobById((short) job, chr));
        return chr;
    }

    private static EarStyle after(int from, EarStyle ear, int to) {
        Char chr = withJob(from, ear);
        chr.setJob(to);
        return chr.getAvatarData().getAvatarLook().getEarStyle();
    }

    @Test public void aBeginnerTurnedArkGetsArksEars() {
        assertEquals(3, after(0, EarStyle.Normal, 15500).ordinal());
    }

    @Test public void aBeginnerTurnedIlliumGetsIlliumsEars() {
        assertEquals(2, after(0, EarStyle.Normal, 15200).ordinal());
    }

    @Test public void aBeginnerTurnedMercedesGetsElfEars() {
        assertEquals(EarStyle.Elf, after(0, EarStyle.Normal, 2300));
    }

    @Test public void aClassWithoutClassEarsKeepsTheEarsWorn() {
        assertEquals(EarStyle.Elf, after(0, EarStyle.Elf, 100));
        assertEquals(EarStyle.Flora, after(15200, EarStyle.Flora, 0));
    }

    @Test public void anAdvancementKeepsTheEarsAPearlChose() {
        assertEquals(EarStyle.Normal, after(2300, EarStyle.Normal, 2310));
    }
}
