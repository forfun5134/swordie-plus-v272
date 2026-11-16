package net.swordie.ms.life;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.familiar.FamiliarModifiedMask;
import net.swordie.ms.client.character.familiar.FamiliarPolicy;
import net.swordie.ms.client.character.items.ItemOption;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.db.Saveable;
import net.swordie.ms.connection.db.TrackedObject;
import net.swordie.ms.connection.db.UnitOfWork;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.EnterType;
import net.swordie.ms.loaders.FamiliarData;
import net.swordie.ms.loaders.FamiliarOptionData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.Util;
import net.swordie.ms.util.container.Tuple;

import javax.persistence.*;
import java.util.*;

/**
 * @author Sjonnie
 * Created on 6/9/2018.
 */
@Entity
@Table(name = "familiars")
public class Familiar extends Life implements Saveable {
    /** The client's familiar name field, in bytes, its terminating zero included. */
    public static final int NAME_BYTES = 13;
    private static IdAssigner<Familiar> idAssigner;

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    private int familiarID; // template Id
    private Char chr;
    private String name;
    private boolean locked;

    private int level;
    private int capLevel = GameConstants.MAX_FAMILIAR_LEVEL_C_R_E;
    private int lvExp;
    private int grade; // Common = 0 ; Rare = 1 ; Epic = 2 ; Unique = 3 ; Legendary = 4 ;
    private int gradeExp; // 50 ; 100 ; 150 ; 1 ? ; 1 ? ;

    private int attack;
    private int defense;

    private int[] options;

    // transient
    private boolean init;
    private int skillID;
    private int idx;

    private int lastSavedHash;
    private long heroicRevision;

    public long getHeroicRevision() { return heroicRevision; }
    public void setHeroicRevision(long revision) { heroicRevision=revision; }

    public Familiar() {
        super(0);
    }

    public Familiar(int templateId) {
        super(templateId);
        if (idAssigner != null) {
            init = true;
            idAssigner.assignId(this);
        }
    }

    public Familiar(int familiarID, String name, Char chr, int grade) {
        super(0);
        if (idAssigner != null) {
            init = true;
            idAssigner.assignId(this);
        }
        this.familiarID = familiarID;
        this.name = name;
        this.chr = chr;
        this.level = 1;
        this.grade = grade;
        this.options = new int[]{0, 0};
        levelToCap();
    }

    /**
     * Levels the familiar up to its current level cap at
     * once, with the same attack and defense rolls each level up gives. @return whether it gained a level
     */
    public boolean levelToCap() {
        if (FamiliarPolicy.officialLike(getChr())) return false;
        boolean gained = false;
        while (getLevel() < getCapLevel()) {
            Tuple<Integer, Integer> tuple = FamiliarData.getMinMaxByGradeAndLevel(getGrade(), getLevel());
            if (tuple == null) {
                break;
            }
            int min = tuple.getLeft();
            int max = tuple.getRight() + 1;
            incAttack(Util.getRandom(min, max));
            incDefense(Util.getRandom(min, max));
            int before = getLevel();
            incLevel();
            if (getLevel() == before) {
                break;
            }
            gained = true;
        }
        resetLvExp();
        return gained;
    }

    public boolean isInit() {
        return init;
    }

    public void setInit(boolean init) {
        this.init = init;
    }

    public static <T extends TrackedObject> void setIdAssigner(IdAssigner<Familiar> idAssigner) {
        Familiar.idAssigner = idAssigner;
    }

    public void encode(OutPacket outPacket, int mask) {
        outPacket.encodeInt(mask);

        if (mask == FamiliarModifiedMask.All.getVal()) {
            encodeRecord(outPacket);
        } else {
            encodeMasked(outPacket, mask);
        }
    }

    /**
     * GW_Familiar, 56 bytes read raw (field names from the client's own debug dump strings; v271 0x143564e60 uses the
     * same offsets). v271 sends it alone, without the key and mask.
     */
    public void encodeRecord(OutPacket outPacket) {
        {
            String name = getName() == null ? "" : getName();
            outPacket.encodeInt(getChr().getId()); // CID
            outPacket.encodeInt((int) getId()); // SN, the record key
            outPacket.encodeInt(getFamiliarID()); // FID
            outPacket.encodeFixedString(name, NAME_BYTES);
            outPacket.encodeInt(isLocked() ? 1 : 0); // Lock
            outPacket.encodeByte(getLevel()); // Level
            outPacket.encodeByte(getCapLevel()); // MaxLevel
            outPacket.encodeShort(getLvExp()); // Exp
            outPacket.encodeByte(getGrade()); // Grade
            outPacket.encodeShort(getGradeExp()); // GradeExp
            outPacket.encodeByte(getAttack()); // AddPAD
            outPacket.encodeByte(getDefense()); // AddPDD
            outPacket.encodeShort(getOptions()[0]); // Option1
            outPacket.encodeShort(getOptions()[1]); // Option2
            outPacket.encodeShort(0); // mask bits 12-14, unknown
            outPacket.encodeShort(0);
            outPacket.encodeShort(0);
            outPacket.encodeLong(0); // unknown 8 bytes
        }
    }

    private void encodeMasked(OutPacket outPacket, int mask) {
        {
            if ((mask & FamiliarModifiedMask.FamiliarId.getVal()) != 0) {
                outPacket.encodeInt(getFamiliarID());
            }
            if ((mask & FamiliarModifiedMask.Name.getVal()) != 0) {
                outPacket.encodeString(getName(), 12);
            }
            if ((mask & FamiliarModifiedMask.Locked.getVal()) != 0) {
                outPacket.encodeByte(isLocked());
            }
            if ((mask & FamiliarModifiedMask.Level.getVal()) != 0) {
                outPacket.encodeByte(getLevel());
            }
            // the client names bit 0x10 MaxLevel (byte) and bit 0x20 Exp (short)
            if ((mask & FamiliarModifiedMask.LvExp.getVal()) != 0) {
                outPacket.encodeByte(getCapLevel());
            }
            if ((mask & FamiliarModifiedMask.LvMaxExp.getVal()) != 0) {
                outPacket.encodeShort(getLvExp());
            }
            if ((mask & FamiliarModifiedMask.Grade.getVal()) != 0) {
                outPacket.encodeByte(getGrade());
            }
            if ((mask & FamiliarModifiedMask.GradeExp.getVal()) != 0) {
                outPacket.encodeShort(getGradeExp());
            }
            if ((mask & FamiliarModifiedMask.Attack.getVal()) != 0) {
                outPacket.encodeByte(getAttack());
            }
            if ((mask & FamiliarModifiedMask.Defense.getVal()) != 0) {
                outPacket.encodeByte(getDefense());
            }
            if ((mask & FamiliarModifiedMask.PotLines0.getVal()) != 0) {
                outPacket.encodeShort(getOptions()[0]);
            }
            if ((mask & FamiliarModifiedMask.PotLines1.getVal()) != 0) {
                outPacket.encodeShort(getOptions()[1]);
            }
        }
    }

    public void encodeForRemote(OutPacket outPacket) {
        outPacket.encodeInt(getFamiliarID());
        outPacket.encodeInt((int) getId());
        outPacket.encodeString(getName());
        outPacket.encodePosition(getPosition());
        outPacket.encodeByte(getMoveAction());
        outPacket.encodeShort(getFh());
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public Char getChr() {
        return chr;
    }

    public void setChr(Char chr) {
        this.chr = chr;
    }

    public int getFamiliarID() {
        return familiarID;
    }

    public void setFamiliarID(int familiarID) {
        this.familiarID = familiarID;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    public int getSkillID() {
        return skillID;
    }

    public void setSkillID(int skillID) {
        this.skillID = skillID;
    }

    public int getAttack() {
        return attack;
    }

    public void setAttack(int attack) {
        this.attack = attack;
    }

    public void incAttack(int incAttack) {
        setAttack(getAttack() + incAttack);
    }

    public int getDefense() {
        return defense;
    }

    public void setDefense(int defense) {
        this.defense = defense;
    }

    public void incDefense(int incDef) {
        setDefense(getDefense() + incDef);
    }

    public int[] getOptions() {
        if (options == null) {
            options = new int[]{0, 0};
        }
        return options;
    }

    public void setOptions(int[] options) {
        this.options = options;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = Math.min(getCapLevel(), level);
    }

    public void incLevel() {
        setLevel(getLevel() + 1);
    }

    public void resetLevel() {
        setLevel(1);
    }

    public int getCapLevel() {
        return capLevel;
    }

    public void setCapLevel(int capLevel) {
        this.capLevel = Math.min(getMaxCapLevel(), capLevel);
    }

    public void incCapLevel() {
        setCapLevel(getCapLevel() + 1);
    }

    public int getMaxCapLevel() {
        return getGrade() == 3 || getGrade() == 4 ? GameConstants.MAX_FAMILIAR_LEVEL_U_L : GameConstants.MAX_FAMILIAR_LEVEL_C_R_E;
    }

    public int getLvExp() {
        return lvExp;
    }

    public void setLvExp(int lvExp) {
        this.lvExp = lvExp;
    }

    public void incLvExp(int inc) {
        setLvExp(getLvExp() + inc);
    }

    public void resetLvExp() {
        setLvExp(0);
    }

    public int getLvMaxExp() {
        if (FamiliarPolicy.officialLike(getChr()))
            return isMaxLv() ? Integer.MAX_VALUE : FamiliarPolicy.experienceRequired(getLevel());
        return FamiliarData.getExpReqByLevel(getLevel());
    }

    public int getGrade() {
        return grade;
    }

    public void setGrade(int grade) {
        this.grade = grade==100 || grade==101 ? grade : Math.min(4, grade);
    }

    public void incGrade() {
        setGrade(getGrade() + 1);
    }

    public int getGradeExp() {
        return gradeExp;
    }

    public void setGradeExp(int gradeExp) {
        this.gradeExp = gradeExp;
    }

    public void addGradeExp(int inc) {
        setGradeExp(getGradeExp() + inc);
    }

    public void resetGradeExp() {
        setGradeExp(0);
    }

    public boolean canLevelUp() {
        return getLvExp() >= getLvMaxExp() && getLevel() < getCapLevel();
    }

    public boolean isMaxLv() {
        return getLevel() >= getCapLevel();
    }

    public boolean doLevelUp(Char chr) {
        if (!canLevelUp()) {
            return false;
        }

        Tuple<Integer, Integer> tuple = FamiliarData.getMinMaxByGradeAndLevel(getGrade(), getLevel());
        int min = tuple.getLeft();
        int max = tuple.getRight() + 1;

        int incPAD = Util.getRandom(min, max);
        int incPDD = Util.getRandom(min, max);

        incAttack(incPAD);
        incDefense(incPDD);

        incLevel();
        resetLvExp();

        int mask = FamiliarModifiedMask.Level.getVal()
                + FamiliarModifiedMask.LvExp.getVal()
                + FamiliarModifiedMask.LvMaxExp.getVal()
                + FamiliarModifiedMask.Attack.getVal()
                + FamiliarModifiedMask.Defense.getVal();
        chr.write(UserLocal.familiarAddResult(this, mask));
        return true;
    }

    public int getReqGradeExp() {
        switch (getGrade()) {
            case 0: // Common
                return 50;
            case 1: // Rare
                return 100;
            case 2: // Epic
                return 150;
            case 3: // Unique
                return 1;
            case 4:
                return 1;
        }
        return 500; // default val
    }

    public boolean canGradeUp() {
        return getGradeExp() >= getReqGradeExp() &&
                getLevel() >= GameConstants.MAX_FAMILIAR_LEVEL_C_R_E &&
                getGrade() < 3; // Legendary only through a Red Familiar Card
    }

    /** Grades the familiar up; its owner's world settings are read before anything changes. */
    public boolean doGradeUp(Char chr) {
        return doGradeUp(chr, ServerFeatures.forCharacter(chr));
    }

    /** @param settings the game settings of the owner's world, which the new lines are rolled with */
    public boolean doGradeUp(Char chr, FeatureValues settings) {
        incGrade();
        resetLevel();
        resetLvExp();
        resetGradeExp();
        levelToCap(); // straight back to its level cap

        rerollPotentialLines(chr, settings);

        int mask = FamiliarModifiedMask.Grade.getVal()
                + FamiliarModifiedMask.GradeExp.getVal()
                + FamiliarModifiedMask.Level.getVal()
                + FamiliarModifiedMask.LvExp.getVal()
                + FamiliarModifiedMask.LvMaxExp.getVal()
                + FamiliarModifiedMask.Attack.getVal()
                + FamiliarModifiedMask.Defense.getVal();
        chr.write(UserLocal.familiarAddResult(this, mask));
        return true;
    }

    public int getFusionValue() {
        return getGrade() + 1;
    }

    public int getFamPointsValue() {
        /*
            Common: 10 Familiar Points
            Rare: 15 Familiar Points
            Epic: 30 Familiar Points
            Unique: 40 Familiar Points
            Legendary: 50 Familiar Points
        */
        if (getGrade() == 1) { // if Rare -> return 15;
            return 15;
        }
        return 10 * getFusionValue(); // other grades follow same formula (grade + 1) * 10
    }

    /** @param settings the game settings of the owner's world */
    public void rerollPotentialLines(Char chr, FeatureValues settings) {
        rollPotentialLines(settings);
        int mask = FamiliarModifiedMask.PotLines0.getVal() + FamiliarModifiedMask.PotLines1.getVal();
        chr.write(UserLocal.familiarAddResult(this, mask));
    }

    /**
     * Rolls both lines from the v265 table: the first from its own rank, the second from its own rank or (by
     * SECONDARY_LINE_PRIME_CHANCE, with the owner's world's luck_boost) the rank below.
     */
    public void rollPotentialLines(FeatureValues settings) {
        if (getChr() != null) {
            removeCurFamiliarBuffs();
        }
        int grade = getGrade();
        List<ItemOption> prime = FamiliarOptionData.getByGrade(grade);
        if (prime.isEmpty()) {
            return;
        }
        getOptions()[0] = Util.getRandomFromCollection(prime).getId();
        List<ItemOption> second = Util.succeedProp(GameConstants.boosted(GameConstants.SECONDARY_LINE_PRIME_CHANCE,
                settings)) || grade == 0
                ? prime : FamiliarOptionData.getByGrade(grade - 1);
        if (second.isEmpty()) {
            second = prime;
        }
        getOptions()[1] = Util.getRandomFromCollection(second).getId();
    }

    public boolean hasReleasedPotential() {
        return getOptions()[0] != 0 || getOptions()[1] != 0;
    }

    public void removeCurFamiliarBuffs() {
        for (int buffItemId : getBuffItemIds()) {
            TemporaryStatManager tsm = getChr().getTemporaryStatManager();
            tsm.removeStatsBySkill(-buffItemId);
        }
    }

    public List<Integer> getBuffItemIds() {
        List<Integer> buffItemIds = new ArrayList<>();
        for (int option : getOptions()) {
            ItemOption famOpt = FamiliarOptionData.getOption(option);
            if (famOpt == null) {
                continue;
            }
            if (famOpt.isFamiliarBuffOption()) {
                int buffItemId = famOpt.getMiscValuesByLevel(1).getOrDefault(ItemOption.ItemOptionType.familiarBuff, 0);
                if (buffItemId > 0) {
                    buffItemIds.add(buffItemId);
                }
            }
        }
        return buffItemIds;
    }

    public void deactivateOptions() {
        removeCurFamiliarBuffs();
    }

    public double getBaseStat(BaseStat bs) {
        double res = 0;
        if (bs == null) {
            return res;
        }
        for (int option : getOptions()) {
            ItemOption familiarOption = FamiliarOptionData.getOption(option);
            if (familiarOption != null) {
                Map<BaseStat, Double> valMap = familiarOption.getStatValuesByLevel(1);
                res += valMap.getOrDefault(bs, 0D);
            }
        }
        return res;
    }

    public boolean checkFamiliarCon(ItemInfo ii) {
        if (ii.getFamiliarCons().size() == 0) {
            return true;
        }

        var fieldId = getField().getId();
        for (Tuple<Integer, Integer> conTuple : ii.getFamiliarCons()) {
            var sMap = conTuple.getLeft();
            var eMap = conTuple.getRight();
            if (fieldId >= sMap && fieldId <= eMap) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void broadcastSpawnPacket(Char onlyChar, EnterType enterType) {
        // Done through char
    }

    @Override
    public void broadcastLeavePacket() {
        // Done through char
    }

    public boolean hasChrAsOwner(Char chr) {
        return chr != null && chr.equals(getChr());
    }

    @Override
    public void reenterFieldAfterWarp(Char chr) {
        var fcm = chr.getFamiliarCodexManager();
        // one call brings every summoned familiar back, so the others are already in the field
        if (fcm != null && fcm.isFamiliarsSummoned() && chr.getField().getLifeByObjectID(getObjectId()) != this) {
            fcm.summonFamiliars(EnterType.NoAnimation);
        }
    }

    public int getLastSavedHash() {
        return lastSavedHash;
    }

    public void setLastSavedHash() {
        int hash = getTransactionalHash();
        UnitOfWork.afterCommit(() -> this.lastSavedHash = hash);
    }

    public int getTransactionalHash() {
        int result = Objects.hash(familiarID, name, locked, level, capLevel, lvExp, grade, gradeExp, attack, defense);
        result = 31 * result + Arrays.hashCode(options);
        return result;
    }

    public boolean isClean() {
        return getLastSavedHash() == getTransactionalHash();
    }

    public int getIdx() {
        return idx;
    }

    public void setIdx(int idx) {
        this.idx = idx;
    }
}
