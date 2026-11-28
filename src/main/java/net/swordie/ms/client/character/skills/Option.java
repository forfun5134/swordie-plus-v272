package net.swordie.ms.client.character.skills;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.life.Summon;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

/**
 * Created on 1/3/2018.
 */
public class Option {
    private static final Random keyRng = Util.random;
    public int nOption;
    public int rOption;
    public int tOption;
    public int xOption;
    public int mOption;
    public int wOption;
    public int uOption;
    public int zOption;
    public int bOption;
    public int sOption;
    public int ssOption;
    public int cOption;
    public int yOption;
    public int nKey = keyRng.nextInt();
    public int tStart = Util.getCurrentTime();
    public long tStartLong = System.currentTimeMillis();
    public int pOption;
    public int slv;
    public int[] dOption;
    public Summon summon;
    public List<Summon> summons = new ArrayList<>();
    public Char chr;
    public List<Option> extraOpts = new ArrayList<>();
    /** An Indie entry's first value map (key, value), in the order the client gets it. */
    public Map<Integer, Integer> indieValues = new LinkedHashMap<>();
    /** An Indie entry's second value map (key, value), in the order the client gets it. */
    public Map<Integer, Integer> indieValues2 = new LinkedHashMap<>();
    /** An Indie entry's keyed list (key, then the ints GMS sends for it), in the order the client gets it. */
    public Map<Integer, int[]> indieKeyedValues = new LinkedHashMap<>();
    public Object oOption;
    public int mobStunSkillCooldown;
    public boolean byMob = false;
    public boolean isInMillis = false;
    /** tOption after buff duration was applied to it; an option put for several stats is stretched only once */
    public int stretchedTime = -1;

    public Option(int skillID) {
        this.rOption = skillID;
    }

    public Option(int itemID, long duration) {
        // hack to have a constructor for items
        this.tOption = (int) duration;
        this.rOption = itemID;
    }

    public Option(int nOption, int rOption, int tOption) {
        this.nOption = nOption;
        this.rOption = rOption;
        this.tOption = tOption;
    }

    public Option(int nOption, int mobSkillId, int slv, int tOption) {
        this.nOption = nOption;
        this.rOption = mobSkillId;
        this.slv = slv;
        this.tOption = tOption;
    }

    public Option(int skillID, int slv) {
        SkillInfo si = SkillData.getSkillInfoOrLog(skillID, "buff option");
        rOption = skillID;
        tOption = si == null ? 0 : si.getValue(SkillStat.time, slv);
    }

    public Option() {
    }

    public Option deepCopy() {
        Option copy = new Option();
        copy.nOption = nOption;
        copy.rOption = rOption;
        copy.tOption = tOption;
        copy.xOption = xOption;
        copy.mOption = mOption;
        copy.wOption = wOption;
        copy.uOption = uOption;
        copy.zOption = zOption;
        copy.bOption = bOption;
        copy.sOption = sOption;
        copy.ssOption = ssOption;
        copy.cOption = cOption;
        copy.pOption = pOption;
        copy.yOption = yOption;
        copy.nKey = nKey;
        copy.tStart = tStart;
        copy.slv = slv;
        copy.summon = summon;
        summons.forEach(o -> copy.summons.add((Summon) o.deepCopy()));
        extraOpts.forEach(o -> copy.extraOpts.add(o.deepCopy()));
        copy.indieValues.putAll(indieValues);
        copy.indieValues2.putAll(indieValues2);
        copy.indieKeyedValues.putAll(indieKeyedValues);
        copy.setInMillis(isInMillis());
        copy.stretchedTime = stretchedTime;
        return copy;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Option option = (Option) o;
        return rOption == option.rOption;
    }

    @Override
    public int hashCode() {
        return Objects.hash(rOption);
    }

    @Override
    public String toString() {
        return "skill: " + rOption + ", val: " + nOption + ", time: " + tOption;
    }

    public boolean isInMillis() {
        return isInMillis;
    }

    public void setInMillis(boolean inMillis) {
        isInMillis = inMillis;
    }

    /**
     * Sets the time options of this Option to milliseconds, if they currently aren't. By default, an Option's time
     * is in seconds.
     */
    public void setTimeToMillis() {
        if (!isInMillis) {
            tOption *= 1000;
            isInMillis = true;
        }
    }


    /** Starts this option's time again from now (an Indie entry's key is its start). */
    public void restart() {
        tStart = Util.getCurrentTime();
        tStartLong = System.currentTimeMillis();
    }

    /**
     * A copy that lasts only what is left of this option, for a client that has to show the timer from now. A negative
     * time is a clock the stat counts up (the Continuous Ring once ready), not an end, and stays as it is.
     */
    public Option withRemainingTime() {
        Option copy = deepCopy();
        if (tOption > 0) {
            copy.tOption = (int) Math.max(1, getRemainingTime());
            copy.setInMillis(true);
        }
        return copy;
    }

    public long getRemainingTime() {
        if (tOption == 0) {
            return 0;
        }
        return tStartLong + (isInMillis ? tOption : tOption * 1000) - System.currentTimeMillis();
    }

}
