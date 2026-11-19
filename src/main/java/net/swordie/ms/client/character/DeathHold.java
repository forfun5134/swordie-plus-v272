package net.swordie.ms.client.character;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.enums.LeaveType;
import net.swordie.ms.life.Summon;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieBuffIcon;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.SoulMP;

/**
 * What a death takes off the character until the revive. GMS v272 keeps the buffs through a death and its revive
 * (Quanah Lethe.txt 18:05:51.150, 272 End Bosses.txt 18:36:30.546, Bowmaster 1355 Channel 1.txt 15:15:48.734): the
 * death takes only the summons off the field, with the IndieBuffIcon each one shows, and the revive brings them back
 * at the character with the time they had left. A revive into another map takes them as a map change does: the ones
 * that follow their owner come along (Quanah Lethe.txt 18:05:52.671, all 7 vassals back in 693100010), the rest end.
 */
public class DeathHold {

    private record Held(Field field, List<Summon> summons, List<Option> icons) {
    }

    private final AtomicReference<Held> held = new AtomicReference<>();
    private final AtomicBoolean down = new AtomicBoolean();

    /** HP went above 0, by a heal or any other way: the next death is a new one. */
    void onAlive() {
        down.set(false);
    }

    /** True for a death that starts now; false while the character is still down from the last one. */
    boolean beginDeath() {
        return down.compareAndSet(false, true);
    }

    public void onDeath(Char chr) {
        held.set(null); // a hold no revive took back belongs to an older death
        Field field = chr.getField();
        Set<Integer> summonSkills = field == null ? Set.of() : field.getSummons().stream()
                .filter(s -> s.hasChrAsOwner(chr))
                .map(Summon::getSkillID)
                .collect(Collectors.toSet());
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        List<Option> icons = new ArrayList<>();
        for (Option icon : new ArrayList<>(tsm.getOptions(IndieBuffIcon))) {
            if (summonSkills.contains(icon.rOption)) {
                tsm.removeIndieStat(IndieBuffIcon, icon, false);
                icons.add(icon);
            }
        }
        if (chr.getJobHandler() != null) {
            chr.getJobHandler().handleDeath();
        }
        if (field == null || summonSkills.isEmpty()) {
            return;
        }
        List<Summon> summons = new ArrayList<>(chr.removeSummons(LeaveType.OWNER_DEAD));
        held.set(new Held(field, summons, icons));
    }

    /**
     * The revive without a Buff Freezer: every buff stays (GMS sends SET_BUFF_PROTECTOR 0 on all 50 revives in the
     * v272 logs and resets none of them); a Soul Weapon's gauge starts over.
     */
    public void reviveKeepingBuffs(Char chr) {
        chr.write(UserLocal.setBuffProtector(0, false));
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (tsm.hasStat(SoulMP)) {
            tsm.removeStat(SoulMP);
        }
        chr.initSoulMP();
    }

    /** The character is alive again: the held summons and their icons come back, once per death. */
    public void returnAfterRevive(Char chr) {
        Held hold = held.getAndSet(null);
        Field field = chr.getField();
        if (hold == null || field == null) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        List<Option> icons = new ArrayList<>(hold.icons());
        for (Summon summon : hold.summons()) {
            if (field == hold.field()) {
                summon.returnAfterRevive(chr);
            } else {
                summon.reenterFieldAfterWarp(chr);
            }
            if (field.getSummons().stream().noneMatch(s -> s == summon)) {
                continue; // ran out while the character was down
            }
            for (Option icon : icons) {
                if (icon.rOption == summon.getSkillID() && (icon.tOption == 0 || icon.getRemainingTime() > 0)) {
                    tsm.putCharacterStatValue(IndieBuffIcon, icon, true);
                    tsm.sendSetStatPacket();
                }
            }
            icons.removeIf(icon -> icon.rOption == summon.getSkillID());
        }
    }

    boolean isHolding() {
        return held.get() != null;
    }
}
