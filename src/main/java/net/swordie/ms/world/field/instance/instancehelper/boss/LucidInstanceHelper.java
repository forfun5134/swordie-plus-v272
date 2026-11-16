package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.enums.WeatherEffNoticeType;
import java.util.stream.Collectors;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.field.LucidFieldPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.boss.lucid.ButterflyType;
import net.swordie.ms.life.mob.boss.lucid.LucidHardPhase3;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import net.swordie.ms.world.field.MapDynamicObjects;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lucid (maplestorywiki.net, GMS).
 * <ul>
 *     <li>Butterflies keep appearing at fixed points (sooner as her HP drops); in phase 1 the 40th sends them all at
 *     the players (Butterfly Swarm). The Trumpet Statues clear them: each life bar (10% of her HP) she loses gives
 *     them one use, up to 3.</li>
 *     <li>Phase 2: every ~10 s a Nightmare Golem falls on the next stained-glass platform in turn and breaks it for a
 *     few seconds. Her Welcome Barrage takes all the glass away while the players fly; the client ends it.</li>
 *     <li>Her golems and mushrooms get their GMS HP (the v265 data has old or hidden values).</li>
 * </ul>
 * Her attacks (flowers, fairy dust, teleport, dragon, bomb) are her skills in the game data.
 */
public class LucidInstanceHelper extends BossMechanicsHelper {
    private static final long TICK_MS = 1100;
    private static final int SWARM_AT = 40;
    private static final int SWARM_SHOTS = 3;
    private static final int NOTICE_MS = 2000; // GMS
    private static final int[] NOTICE_AT = {75, 50, 25};
    private static final String[] NOTICES = {"Lucid is calling on her true power!",
            "Lucid is about to unleash her power!", "Lucid is enraged!"};
    private static final int MAX_STATUE_USES = 3;
    private static final ButterflyType[] BUTTERFLY_TYPES = ButterflyType.values();
    private static final Map<Integer, List<Position>> BUTTERFLY_POINTS = DataTable.read("lucid-butterflies").rows()
            .stream().collect(Collectors.groupingBy(r -> r.i("phase"),
                    Collectors.mapping(r -> new Position(r.i("x"), r.i("y")), Collectors.toList())));
    private static final String[] GLASS = {"Bblue1", "Bblue2", "Bblue3", "Bred1", "Bred2", "Bred3", "Mred2", "Mred3",
            "Myellow1", "Myellow2", "Myellow3"};
    private static final long GLASS_FIRST_MS = 11_100;
    private static final long GLASS_MS = 10_360;
    private static final long GLASS_BACK_MS = 3_450;
    private static final String[] GLASS_EXTRA = {"except1", "except2", "except3", "except4"};
    private static final Position BARRAGE_BUTTERFLY_SPOT = new Position(600, -500);
    private static final int[] BARRAGE_3 = {50, 20, 100_000, 8};
    private static final int[] BARRAGE_4 = {190, 270, 13, 3, 3500, 10, 10, 1};
    private static final int[] BARRAGE_5 = {10, 15, 20, 40, 4000, 13, 0, 0};
    /** the falling golems of phase 2 (Easy, Normal, Hard); Mob.wz revives each into a standing one */
    private static final int[] FALLING_GOLEMS = {8880188, 8880170, 8880182};

    /** maplestorywiki.net Nightmare Golem / Nightmare Mushroom HP (Easy, Normal, Hard). */
    private static final Map<Integer, Long> ADD_HP = DataTable.read("lucid-add-hp").rows().stream()
            .collect(Collectors.toUnmodifiableMap(r -> r.i("mob"), r -> r.l("hp")));

    private volatile int butterflies = 0;
    private volatile int statueUses = 0;
    private volatile int barsLost = 0;
    private volatile int noticesShown = 0;
    private volatile int noticeMobId = 0;
    private volatile int butterflyField = 0;
    private int ticksSinceButterfly = 0;
    private int nextGlass = 0;
    private volatile int glassRun = 0;
    private volatile boolean barrage = false;

    @Override
    public void onMobDamaged(Char attacker, Mob mob, long damage, long oldHp, long newHp) {
        super.onMobDamaged(attacker, mob, damage, oldHp, newHp);
        if (mob.getTemplateId() == BossConstants.LUCID_HARD_TEMPLATE_ID_3) {
            LucidHardPhase3.onDamaged(mob, newHp);
        }
    }

    private int mode() {
        int enter = getInstance() == null ? 0 : getInstance().getEnterFieldId();
        return enter == BossConstants.LUCID_EASY_FIELD ? 0 : enter == BossConstants.LUCID_HARD_FIELD ? 2 : 1;
    }

    private int p1Field() {
        int enter = getInstance().getEnterFieldId();
        return enter + BossConstants.lucidStep(enter);
    }

    private int p2Field() {
        int enter = getInstance().getEnterFieldId();
        return enter + 3 * BossConstants.lucidStep(enter);
    }

    @Override
    protected Field getField() {
        if (getInstance() == null) {
            return null;
        }
        Field p2 = getInstance().getField(p2Field());
        if (p2 != null && !p2.getChars().isEmpty()) {
            return p2;
        }
        return getInstance().getField(p1Field());
    }

    @Override
    protected Set<Integer> getBossIds() {
        // the fight's last Lucid (phase 2, Hard phase 3): the mechanics run until she falls
        return Set.of(BossConstants.LUCID_TEMPLATE_ID_2, BossConstants.LUCID_EASY_TEMPLATE_ID_2,
                BossConstants.LUCID_HARD_TEMPLATE_ID_3);
    }

    private Mob p1Lucid(Field field) {
        for (Mob mob : new ArrayList<>(field.getMobs())) {
            int id = mob.getTemplateId();
            if (!mob.isDead() && (id == BossConstants.LUCID_TEMPLATE_ID_1 || id == BossConstants.LUCID_HARD_TEMPLATE_ID_1
                    || id == BossConstants.LUCID_EASY_TEMPLATE_ID_1)) {
                return mob;
            }
        }
        return null;
    }

    @Override
    protected void startMechanics() {
        every(TICK_MS, this::tick);
    }

    private int phase(Field field) {
        return field == null || getInstance() == null ? 0
                : field.getId() == p1Field() ? 1 : field.getId() == p2Field() ? 2 : 0;
    }

    @Override
    public void onWarp(Char chr, Field oldField, Field newField) {
        super.onWarp(chr, oldField, newField);
        int phase = phase(newField);
        if (phase == 0) {
            return;
        }
        if (butterflyField != newField.getId()) {
            butterflyField = newField.getId();
            ticksSinceButterfly = 0;
            butterflies = 0;
            statueUses = 0;
            barsLost = 0;
            if (phase == 2) {
                startGlass();
            }
        }
        chr.write(LucidFieldPacket.lucidButterflyCreated(phase, List.of()));
        if (phase == 1) {
            chr.write(LucidFieldPacket.lucidStatueStateChange(false, statueUses, false));
        }
    }

    private void tick() {
        Field field = getField();
        int phase = phase(field);
        if (phase == 0 || field.getChars().isEmpty()) {
            return;
        }
        Mob lucid = phase == 1 ? p1Lucid(field) : getBoss();
        if (lucid == null || lucid.getField() != field || lucid.getMaxHp() <= 0) {
            return;
        }
        double hp = lucid.getHp() / (double) lucid.getMaxHp();
        int bars = (int) ((1 - hp) * 10);
        if (bars > barsLost) {
            int uses = Math.min(MAX_STATUE_USES, statueUses + (bars - barsLost));
            barsLost = bars;
            if (uses != statueUses) {
                statueUses = uses;
                field.broadcastPacket(LucidFieldPacket.lucidStatueStateChange(false, statueUses, false));
            }
        }
        warn(lucid, hp);
        if (++ticksSinceButterfly >= butterflyTicks(hp)) {
            ticksSinceButterfly = 0;
            addButterfly(field, phase);
        }
    }

    /** Ticks between two butterflies, by her HP left. */
    private static int butterflyTicks(double hp) {
        return hp > 2 / 3.0 ? 5 : hp > 0.5 ? 4 : hp >= 0.2 ? 3 : 2;
    }

    private void addButterfly(Field field, int phase) {
        List<Position> points = BUTTERFLY_POINTS.get(phase);
        ButterflyType type = BUTTERFLY_TYPES[Util.getRandom(BUTTERFLY_TYPES.length - 1)];
        field.broadcastPacket(LucidFieldPacket.lucidButterflyActionAdd(phase, type,
                points.get(Util.getRandom(points.size() - 1))));
        if (phase == 1 && ++butterflies >= SWARM_AT) {
            List<Char> targets = getLivingChars();
            if (!targets.isEmpty()) {
                List<Integer> targetIds = new ArrayList<>();
                for (int i = 0; i < butterflies; i++) {
                    targetIds.add(targets.get(Util.getRandom(targets.size() - 1)).getId());
                }
                field.broadcastPacket(LucidFieldPacket.lucidButterflyActionAttack(SWARM_SHOTS, targetIds));
            }
            butterflies = 0;
        }
    }

    /** Her warnings at 75%, 50% and 25% of each phase's HP. */
    private void warn(Mob lucid, double hp) {
        if (lucid.getObjectId() != noticeMobId) {
            noticeMobId = lucid.getObjectId();
            noticesShown = 0;
        }
        while (noticesShown < NOTICE_AT.length && hp * 100 <= NOTICE_AT[noticesShown]) {
            bossNotice(WeatherEffNoticeType.BossLucid, NOTICES[noticesShown], NOTICE_MS);
            notice(NOTICES[noticesShown]);
            noticesShown++;
        }
    }

    private void startGlass() {
        nextGlass = Util.getRandom(GLASS.length - 1);
        barrage = false;
        scheduleGlass(GLASS_FIRST_MS);
    }

    private void scheduleGlass(long delayMs) {
        int run = glassRun;
        later(delayMs, () -> {
            if (run == glassRun && !barrage) {
                breakGlass();
                scheduleGlass(GLASS_MS);
            }
        });
    }

    private void breakGlass() {
        Field field = getField();
        if (phase(field) != 2 || field.getChars().isEmpty()) {
            return;
        }
        String glass = GLASS[nextGlass];
        nextGlass = (nextGlass + 1) % GLASS.length;
        Position spot = golemSpot(field, glass);
        if (spot != null) {
            spawnAdd(FALLING_GOLEMS[mode()], spot, 0);
        }
        field.broadcastPacket(LucidFieldPacket.lucidStainedGlassBreak(List.of(glass)));
        later(GLASS_BACK_MS, () -> {
            if (!barrage) {
                field.broadcastPacket(LucidFieldPacket.lucidStainedGlassOnOff(true, List.of(glass)));
            }
        });
    }

    /** All the glass, from the next one to break, then the platforms that never break. */
    private List<String> allGlass() {
        List<String> res = new ArrayList<>();
        for (int i = 0; i < GLASS.length; i++) {
            res.add(GLASS[(nextGlass + i) % GLASS.length]);
        }
        res.addAll(List.of(GLASS_EXTRA));
        return res;
    }

    /** Lucid's Welcome Barrage: the glass goes, the butterflies gather, the statues hide and the players fly. */
    public void onWelcomeBarrage(Field field) {
        barrage = true;
        glassRun++;
        field.broadcastPacket(LucidFieldPacket.lucidStainedGlassOnOff(false, allGlass()));
        field.broadcastPacket(LucidFieldPacket.lucidButterflyActionMove(BARRAGE_BUTTERFLY_SPOT));
        field.broadcastPacket(LucidFieldPacket.lucidStatueStateChange(true, 0, false));
        field.broadcastPacket(LucidFieldPacket.lucidFlyingMode(true));
        field.broadcastPacket(LucidFieldPacket.lucidWelcomeBarrage(3, BARRAGE_3));
        field.broadcastPacket(LucidFieldPacket.lucidWelcomeBarrage(4, BARRAGE_4));
        field.broadcastPacket(LucidFieldPacket.lucidWelcomeBarrage(5, BARRAGE_5));
        field.broadcastPacket(LucidFieldPacket.lucidWelcomeBarrage(2));
    }

    /** The client's barrage is over (LUCID_WELCOME_BARRAGE_END_REQUEST): the glass and the statues come back. */
    public void onWelcomeBarrageEnd(Char chr) {
        chr.write(LucidFieldPacket.lucidStainedGlassOnOff(true, allGlass()));
        chr.write(LucidFieldPacket.lucidStatueStateChange(true, 0, true));
        chr.write(LucidFieldPacket.lucidFlyingMode(false));
        if (barrage) {
            barrage = false;
            scheduleGlass(GLASS_MS);
        }
    }

    @Override
    protected void onBossDeath(Mob boss) {
        Field field = boss.getField();
        if (phase(field) == 2) {
            field.broadcastPacket(LucidFieldPacket.lucidButterflyActionRemove());
            field.broadcastPacket(LucidFieldPacket.lucidWelcomeBarrage(6));
        }
    }

    /** A random spot on the platform the glass carries (Map.wz object of that name). */
    private Position golemSpot(Field field, String glass) {
        for (MapDynamicObjects.DynamicObject obj : MapDynamicObjects.of(field.getId())) {
            if (obj.name().equals(glass)) {
                Foothold fh = field.findFootHoldBelow(new Position(obj.x(), obj.y() - 20));
                return fh == null ? null : fh.getRandomPosition();
            }
        }
        return null;
    }

    @Override
    public void onMobSpawn(Field field, Mob mob) {
        super.onMobSpawn(field, mob);
        Long hp = ADD_HP.get(mob.getTemplateId());
        if (hp != null && mob.getMaxHp() != hp) {
            mob.getForcedMobStat().setMaxHP(hp);
            mob.setMaxHp(hp);
            mob.setHp(hp);
        }
    }

    /** Bots sound a statue once the butterflies are three quarters of the way to a swarm. */
    @Override
    public BotHint botHint(Char chr) {
        Field field = getField();
        if (field == null || chr.getField() != field || phase(field) != 1 || statueUses <= 0
                || butterflies < SWARM_AT * 3 / 4 || chr.getPosition() == null) {
            return null;
        }
        return new BotHint(chr.getPosition().getX(), chr.getPosition().getY(), () -> onStatueUse(chr),
                "sounds a Trumpet Statue");
    }

    /** A player sounded a Trumpet Statue (LUCID_STATUE_USE_REQUEST): the butterflies go. */
    public void onStatueUse(Char chr) {
        Field field = getField();
        if (field == null || chr.getField() != field || phase(field) == 0 || statueUses <= 0) {
            return;
        }
        statueUses--;
        butterflies = 0;
        field.broadcastPacket(LucidFieldPacket.lucidStatueStateChange(false, statueUses, true));
        field.broadcastPacket(LucidFieldPacket.lucidButterflyActionRemove());
    }
}
