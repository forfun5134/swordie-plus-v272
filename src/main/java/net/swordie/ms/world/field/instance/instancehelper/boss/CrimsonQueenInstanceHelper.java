package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.life.DeathType;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.Set;

/**
 * Crimson Queen (Root Abyss, Normal and Chaos). She cycles through her four expressions (Simmering, Joyous, Wrathful,
 * Sorrowful; v272 data has only the first three, ids 8920003 and 8920103 are gone); each is a separate mob with its own attacks, and HP carries over between them.
 * <p>
 * The fight starts in the garden and the Queen spawns in the castle map when her reactor is hit, so the helper
 * follows the map she spawns in.
 */
public class CrimsonQueenInstanceHelper extends BossMechanicsHelper {

    private static final int FACE_CHANGE_MS = 30_000;

    private static final int[] NORMAL_FACES = {
            BossConstants.NORMAL_CRIMSON_QUEEN_SIMMERING, BossConstants.NORMAL_CRIMSON_QUEEN_JOYOUS,
            BossConstants.NORMAL_CRIMSON_QUEEN_WRATHFUL};
    private static final int[] CHAOS_FACES = {
            BossConstants.CHAOS_CRIMSON_QUEEN_SIMMERING, BossConstants.CHAOS_CRIMSON_QUEEN_JOYOUS,
            BossConstants.CHAOS_CRIMSON_QUEEN_WRATHFUL};

    private record FaceLine(int weatherItem, String text) {}

    private static final int SIMMERING_LINE_ITEM = 5120099;
    private static final int JOYOUS_LINE_ITEM = 5120101;
    private static final int WRATHFUL_LINE_ITEM = 5120100;
    /** The line each Chaos face says as she takes it, in CHAOS_FACES order (BLOW_WEATHER, 3 s, cleared after). */
    private static final FaceLine[] CHAOS_FACE_LINES = {
            new FaceLine(SIMMERING_LINE_ITEM, "I'll be your opponent.  "),
            new FaceLine(JOYOUS_LINE_ITEM, "I'll destroy you all!  "),
            new FaceLine(WRATHFUL_LINE_ITEM, "To ashes! ")};
    private static final int FACE_LINE_SECONDS = 3;

    private volatile Field bossField;

    @Override
    protected Field getField() {
        return bossField;
    }

    @Override
    protected Set<Integer> getBossIds() {
        return Set.of(NORMAL_FACES[0], NORMAL_FACES[1], NORMAL_FACES[2],
                CHAOS_FACES[0], CHAOS_FACES[1], CHAOS_FACES[2]);
    }

    @Override
    public void onMobSpawn(Field field, Mob mob) {
        super.onMobSpawn(field, mob);
        if (bossField == null && getBossIds().contains(mob.getTemplateId())) {
            bossField = field;
        }
    }

    @Override
    protected void startMechanics() {
        every(FACE_CHANGE_MS, this::changeFace);
    }

    private static int indexOf(int[] faces, int templateId) {
        for (int i = 0; i < faces.length; i++) {
            if (faces[i] == templateId) {
                return i;
            }
        }
        return -1;
    }

    private void changeFace() {
        Mob boss = getBoss();
        if (boss == null || boss.getHp() <= 0) {
            return;
        }
        int[] faces = indexOf(CHAOS_FACES, boss.getTemplateId()) >= 0 ? CHAOS_FACES : NORMAL_FACES;
        int current = indexOf(faces, boss.getTemplateId());
        java.util.List<Integer> options = new java.util.ArrayList<>();
        for (int i = 0; i < faces.length; i++) {
            if (i != current) {
                options.add(i);
            }
        }
        if (options.isEmpty()) {
            return;
        }
        int next = options.get(Util.getRandom(options.size() - 1));
        long hp = boss.getHp();
        long maxHp = boss.getMaxHp();
        Position pos = boss.getPosition();
        Field field = getField();
        Mob queen = field.spawnMob(faces[next], pos.getX(), pos.getY(), false, maxHp);
        if (queen != null) {
            queen.setHp(hp);
        }
        if (faces == CHAOS_FACES) {
            FaceLine line = CHAOS_FACE_LINES[next];
            field.broadcastBlowWeather(line.weatherItem(), line.text(), FACE_LINE_SECONDS, false);
        }
        field.broadcastPacket(MobPool.leaveField(boss.getObjectId(), DeathType.STAY));
        field.removeLife(boss.getObjectId());
    }
}
