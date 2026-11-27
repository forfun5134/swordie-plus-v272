package net.swordie.ms.world.field.instance.instancehelper.arcane;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ArcaneMinigameFixesTest {

    private static void set(Object target, String name, Object value) throws Exception {
        java.lang.reflect.Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    @SuppressWarnings("unchecked")
    private static Set<Integer> clusters(ErdaSpectrumInstanceHelper helper) throws Exception {
        java.lang.reflect.Field f = ErdaSpectrumInstanceHelper.class.getDeclaredField("clusters");
        f.setAccessible(true);
        return (Set<Integer>) f.get(helper);
    }

    // ------------------------------------------------------------------------------------- Erda Spectrum

    /** A red cluster that came out right of the collector and was knocked into the left (red) gate. */
    @Test
    public void aClusterKnockedAcrossTheCollectorScoresInTheFarGate() throws Exception {
        ErdaSpectrumInstanceHelper helper = new ErdaSpectrumInstanceHelper(false); // red gate left
        set(helper, "collectorOn", true);
        int id = 0x0F44CA;
        clusters(helper).add(id);
        Field field = mock(Field.class);
        when(field.getId()).thenReturn(ErdaSpectrumInstanceHelper.FIELD);
        Mob cluster = mock(Mob.class);
        when(cluster.getTemplateId()).thenReturn(ErdaSpectrumInstanceHelper.RED_CLUSTER);
        when(cluster.getPosition()).thenReturn(new Position(600, 47)); // where it came out: right of x 483
        when(field.getLifeByObjectID(id)).thenReturn(cluster);
        Char chr = mock(Char.class);
        when(chr.getField()).thenReturn(field);

        helper.clustersInGate(chr, ErdaSpectrumInstanceHelper.SIDE_LEFT, new int[]{id});

        verify(field).removeLife(id, true);
        assertTrue(clusters(helper).isEmpty());
    }

    /** The collector takes the Erda monsters out at once (leave type 3), not over their death animation. */
    @Test
    public void theCollectorTakesTheErdaMonstersOutAtOnce() throws Exception {
        ErdaSpectrumInstanceHelper helper = new ErdaSpectrumInstanceHelper(false);
        set(helper, "charge", 1);
        Field field = mock(Field.class);
        when(field.getId()).thenReturn(ErdaSpectrumInstanceHelper.FIELD);
        int erdaTemplate = -1;
        for (int t = 8640000; t < 8650000 && erdaTemplate < 0; t++) {
            if (ErdaSpectrumInstanceHelper.isErdaMob(t)) {
                erdaTemplate = t;
            }
        }
        assertTrue("no Erda monster template", erdaTemplate > 0);
        Mob erda = mock(Mob.class);
        when(erda.getTemplateId()).thenReturn(erdaTemplate);
        when(erda.getObjectId()).thenReturn(77);
        when(field.getMobs()).thenReturn(Set.of(erda));
        Char chr = mock(Char.class);
        when(chr.getField()).thenReturn(field);
        when(chr.getPosition()).thenReturn(new Position(483, 47));

        assertTrue(helper.activateCollector(chr));

        verify(field).removeMobAtOnce(erda);
        verify(field, never()).removeLife(77, true);
    }

    // ------------------------------------------------------------------------------------- Hungry Muto

    /** Each species keeps to its own area (v265's fixed points), in both phases: never shuffled across the map. */
    @Test
    public void eachHungryMutoSpeciesSpawnsOnlyAtItsAreasPoints() {
        assertEquals(8, HungryMutoInstanceHelper.AREA_POINTS.size());
        for (int phase = 0; phase < 2; phase++) {
            Field field = mock(Field.class);
            when(field.getMobs()).thenReturn(Set.of());
            new HungryMutoInstanceHelper().spawnPhase(field, phase);
            for (int area = 0; area < 8; area++) {
                for (Position p : HungryMutoInstanceHelper.AREA_POINTS.get(area)) {
                    verify(field).spawnMob(HungryMutoInstanceHelper.PHASE_MOBS[phase][area], p.getX(), p.getY(), false, 0);
                }
            }
        }
        // Pinedeer (area 0) left of centre on the y -354 platform, Birdshark (area 7) at the top centre
        assertEquals(9833030, HungryMutoInstanceHelper.PHASE_MOBS[0][0]);
        assertEquals(-380, HungryMutoInstanceHelper.AREA_POINTS.get(0).get(0).getY());
        assertEquals(9833045, HungryMutoInstanceHelper.PHASE_MOBS[1][7]);
    }

    @Test
    public void aMonsterGrowsBackWhereItCameOut() {
        HungryMutoInstanceHelper helper = new HungryMutoInstanceHelper();
        Field field = mock(Field.class);
        Position point = HungryMutoInstanceHelper.AREA_POINTS.get(3).get(2);
        helper.respawn(field, 9833033, point, helper.getSpawnGeneration());
        verify(field).spawnMob(9833033, point.getX(), point.getY(), false, 0);
    }

    @Test
    public void aRespawnFromBeforeThePhaseChangeIsDropped() {
        HungryMutoInstanceHelper helper = new HungryMutoInstanceHelper();
        Field field = mock(Field.class);
        when(field.getMobs()).thenReturn(Set.of());
        int before = helper.getSpawnGeneration();
        helper.spawnPhase(field, 1);
        Position point = HungryMutoInstanceHelper.AREA_POINTS.get(0).get(0);
        helper.respawn(field, 9833030, point, before);
        verify(field, never()).spawnMob(9833030, point.getX(), point.getY(), false, 0);
    }

    /** The Slurpy Tree grows in a random one of the eight areas, picked again each time (Nexon's weekly guide). */
    @Test
    public void theSlurpyTreeGrowsBackInOneOfTheAreas() {
        HungryMutoInstanceHelper helper = new HungryMutoInstanceHelper();
        Set<String> allPoints = new HashSet<>();
        HungryMutoInstanceHelper.AREA_POINTS.forEach(a -> a.forEach(p -> allPoints.add(p.getX() + "," + p.getY())));
        Set<Integer> areasSeen = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            Field field = mock(Field.class);
            helper.respawn(field, 9833046, null, helper.getSpawnGeneration());
            var x = org.mockito.ArgumentCaptor.forClass(Integer.class);
            var y = org.mockito.ArgumentCaptor.forClass(Integer.class);
            verify(field).spawnMob(org.mockito.ArgumentMatchers.eq(9833046), x.capture(), y.capture(),
                    org.mockito.ArgumentMatchers.eq(false), org.mockito.ArgumentMatchers.eq(0L));
            assertTrue(allPoints.contains(x.getValue() + "," + y.getValue()));
            for (int area = 0; area < 8; area++) {
                for (Position p : HungryMutoInstanceHelper.AREA_POINTS.get(area)) {
                    if (p.getX() == x.getValue() && p.getY() == y.getValue()) {
                        areasSeen.add(area);
                    }
                }
            }
        }
        assertTrue("the tree keeps to too few areas: " + areasSeen, areasSeen.size() >= 6);
    }

    // ------------------------------------------------------------------------------------- Spirit Savior

    @Test
    public void theToxicSpiritAppearsInTheMiddleOfTheMap() {
        Position p = SpiritSaviorInstanceHelper.chaserSpawn();
        // 921172300's view range is x -3312..2962: the middle, on the platform x -529..177 (y -1391)
        assertTrue(p.getX() > -529 && p.getX() < 177);
        assertEquals(-1400, p.getY());
    }

    // ------------------------------------------------------------------------------------- Esfera Guardian

    /** In the turret the client needs AimBox2D carrying the shell skill: it is what shows the aiming arc. */
    @Test
    public void boardingTheTurretGivesTheAimingMode() {
        EsferaGuardianInstanceHelper helper = new EsferaGuardianInstanceHelper();
        Char chr = mock(Char.class);
        var tsm = mock(net.swordie.ms.client.character.skills.temp.TemporaryStatManager.class);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);

        helper.boarded(chr);

        var option = org.mockito.ArgumentCaptor.forClass(net.swordie.ms.client.character.skills.Option.class);
        verify(tsm).putCharacterStatValue(org.mockito.ArgumentMatchers.eq(
                net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.AimBox2D), option.capture());
        // n goes out as a short and the client drops the mode while n <= 0 (0x1458d7621): the level, not the skill id
        int n = option.getValue().nOption;
        assertTrue("nOption " + n + " doesn't survive the short it is sent as", n > 0 && n <= Short.MAX_VALUE);
        assertEquals(1, n);
        // r is what the client takes the mode's skill from (0x1460cc2b6)
        assertEquals(EsferaGuardianInstanceHelper.SHELL, option.getValue().rOption);
        verify(tsm).sendSetStatPacket();
        // the client only takes the mode with a shell skill the character has: the turret lends both
        verify(chr).addSkill(EsferaGuardianInstanceHelper.SHELL, 1, 1);
        verify(chr).addSkill(EsferaGuardianInstanceHelper.SUPER_SHELL, 1, 1);
        when(chr.getSkill(EsferaGuardianInstanceHelper.SHELL)).thenReturn(mock(net.swordie.ms.client.character.skills.Skill.class));
        when(chr.getSkill(EsferaGuardianInstanceHelper.SUPER_SHELL)).thenReturn(mock(net.swordie.ms.client.character.skills.Skill.class));

        when(tsm.hasStat(net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.AimBox2D)).thenReturn(true);
        helper.gotOff(chr);
        verify(tsm).removeStat(net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.AimBox2D);
        verify(chr).removeSkillAndSendPacket(EsferaGuardianInstanceHelper.SHELL);
        verify(chr).removeSkillAndSendPacket(EsferaGuardianInstanceHelper.SUPER_SHELL);
    }

    // ------------------------------------------------------------------------------------- Spirit Savior delivery

    /** Rescued spirits brought to the goal area send the Toxic Spirit away; the next freed spirit calls a new one. */
    @Test
    public void deliveringSpiritsSendsTheToxicSpiritAway() throws Exception {
        SpiritSaviorInstanceHelper helper = new SpiritSaviorInstanceHelper();
        Field field = mock(Field.class);
        Mob chaser = mock(Mob.class);
        when(chaser.getObjectId()).thenReturn(55);
        when(field.getLifeByObjectID(55)).thenReturn(chaser);
        set(helper, "chaser", chaser);
        set(helper, "freed", 3);
        Char chr = mock(Char.class);
        when(chr.getField()).thenReturn(field);
        when(chr.getScriptManager()).thenReturn(mock(net.swordie.ms.scripts.ScriptManagerImpl.class));

        helper.sendChaserAway(chr);

        verify(field).removeMobAtOnce(chaser);
        java.lang.reflect.Field f = SpiritSaviorInstanceHelper.class.getDeclaredField("chaser");
        f.setAccessible(true);
        assertEquals(null, f.get(helper));
    }

    // ------------------------------------------------------------------------------------- Ranheim Defense

    /** The red bar is the Ranheim Rod's HP indicator: it has to go out when the rod loses HP, or the bar stays full. */
    @Test
    public void theRodsHpGoesToTheRedBar() {
        Field field = mock(Field.class);
        Mob rod = new Mob(9833980);
        rod.setObjectId(0x0F4276);
        rod.setMaxHp(1_000_000_000L);
        rod.setHp(1_000_000_000L);
        when(field.getLifeByTemplateId(9833980)).thenReturn(rod);

        RanheimDefenseInstanceHelper.showRodHp(field, 85);

        var sent = org.mockito.ArgumentCaptor.forClass(net.swordie.ms.connection.OutPacket.class);
        verify(field).broadcastPacket(sent.capture());
        assertEquals(net.swordie.ms.handlers.header.OutHeader.MOB_HP_INDICATOR.getValue(), sent.getValue().getHeader());
        String hex = net.swordie.ms.connection.packet.PacketBytes.hex(sent.getValue());
        assertTrue(hex, hex.endsWith("76 42 0F 00 55 00 00 00 00 00")); // the rod, 85 (of 100)
        assertEquals(850_000_000L, rod.getHp());
    }
}
