package net.swordie.ms.constants

import net.swordie.ms.client.jobs.Zero
import net.swordie.ms.client.jobs.adventurer.BeastTamer
import net.swordie.ms.client.jobs.adventurer.Kinesis
import net.swordie.ms.client.jobs.adventurer.archer.BowMaster
import net.swordie.ms.client.jobs.adventurer.archer.Marksman
import net.swordie.ms.client.jobs.adventurer.archer.Pathfinder
import net.swordie.ms.client.jobs.adventurer.magician.Bishop
import net.swordie.ms.client.jobs.adventurer.magician.FirePoison
import net.swordie.ms.client.jobs.adventurer.magician.IceLightning
import net.swordie.ms.client.jobs.adventurer.pirate.Buccaneer
import net.swordie.ms.client.jobs.adventurer.pirate.Cannoneer
import net.swordie.ms.client.jobs.adventurer.pirate.Corsair
import net.swordie.ms.client.jobs.adventurer.pirate.Jett
import net.swordie.ms.client.jobs.adventurer.thief.BladeMaster
import net.swordie.ms.client.jobs.adventurer.thief.NightLord
import net.swordie.ms.client.jobs.adventurer.thief.Shadower
import net.swordie.ms.client.jobs.adventurer.warrior.DarkKnight
import net.swordie.ms.client.jobs.adventurer.warrior.Hero
import net.swordie.ms.client.jobs.adventurer.warrior.Paladin
import net.swordie.ms.client.jobs.anima.HoYoung
import net.swordie.ms.client.jobs.anima.Lara
import net.swordie.ms.client.jobs.anima.Ren
import net.swordie.ms.client.jobs.cygnus.BlazeWizard
import net.swordie.ms.client.jobs.cygnus.DawnWarrior
import net.swordie.ms.client.jobs.cygnus.Mihile
import net.swordie.ms.client.jobs.cygnus.NightWalker
import net.swordie.ms.client.jobs.cygnus.ThunderBreaker
import net.swordie.ms.client.jobs.cygnus.WindArcher
import net.swordie.ms.client.jobs.flora.Adele
import net.swordie.ms.client.jobs.flora.Ark
import net.swordie.ms.client.jobs.flora.Illium
import net.swordie.ms.client.jobs.flora.Khali
import net.swordie.ms.client.jobs.jianghu.Lynn
import net.swordie.ms.client.jobs.jianghu.MoXuan
import net.swordie.ms.client.jobs.legend.Aran
import net.swordie.ms.client.jobs.legend.Evan
import net.swordie.ms.client.jobs.legend.Luminous
import net.swordie.ms.client.jobs.legend.Mercedes
import net.swordie.ms.client.jobs.legend.Phantom
import net.swordie.ms.client.jobs.legend.Shade
import net.swordie.ms.client.jobs.nova.AngelicBuster
import net.swordie.ms.client.jobs.nova.Cadena
import net.swordie.ms.client.jobs.nova.Kain
import net.swordie.ms.client.jobs.nova.Kaiser
import net.swordie.ms.client.jobs.resistance.BattleMage
import net.swordie.ms.client.jobs.resistance.Blaster
import net.swordie.ms.client.jobs.resistance.Mechanic
import net.swordie.ms.client.jobs.resistance.WildHunter
import net.swordie.ms.client.jobs.resistance.Xenon
import net.swordie.ms.client.jobs.resistance.demon.DemonAvenger
import net.swordie.ms.client.jobs.resistance.demon.DemonSlayer
import net.swordie.ms.client.jobs.resistance.demon.Lethe
import net.swordie.ms.client.jobs.sengoku.Hayato
import net.swordie.ms.client.jobs.sengoku.Kanna
import net.swordie.ms.client.jobs.shine.SiaAstelle
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.enums.BaseStat
import net.swordie.ms.enums.WeaponType
import net.swordie.ms.util.Util
import net.swordie.ms.util.container.Tuple
import java.util.Arrays
import java.util.Locale
import java.util.stream.Collectors

/**
 * @author Itzik
 */
object JobConstants {

    const val enableJobs = true

    @JvmField
    var jobOrder = 103 // v265 value from the reference tree (v232: 0x23)

    private const val COLLAB_BEGINNER_NO_MP = 12006
    private const val COLLAB_NO_MP = 12200

    private const val INC_SP_FIRST_JOB: Short = 400
    private const val INC_SP_SECOND_JOB: Short = 430

    private const val LOGIN_JOB_COUNT = 39
    private const val LOGIN_PLAIN_RACES = 33
    private const val LOGIN_FIRST_HIGH_RACE = 1000

    private const val SIA_FIRST_JOB_SP = 3
    private val JOB_ADVANCEMENT_SP = intArrayOf(0, 5, 4, 4, 3)
    private val DUAL_BLADE_ADVANCEMENT_SP = intArrayOf(0, 5, 5, 20, 10, 0, 3)

    @JvmStatic
    fun isHero(job: Int): Boolean = job / 10 == 11

    @JvmStatic
    fun isPaladin(job: Int): Boolean = job / 10 == 12

    @JvmStatic
    fun isDarkKnight(job: Int): Boolean = job / 10 == 13

    @JvmStatic
    fun isFirePoison(job: Int): Boolean = job / 10 == 21

    @JvmStatic
    fun isIceLightning(job: Int): Boolean = job / 10 == 22

    @JvmStatic
    fun isBishop(job: Int): Boolean = job / 10 == 23

    @JvmStatic
    fun isBowMaster(job: Int): Boolean = job / 10 == 31

    @JvmStatic
    fun isMarksman(job: Int): Boolean = job / 10 == 32

    @JvmStatic
    fun isPathFinder(id: Int): Boolean = id == JobEnum.PATHFINDER_1.getJobId() || id == JobEnum.PATHFINDER_2.getJobId() || id == JobEnum.PATHFINDER_3.getJobId() || id == JobEnum.PATHFINDER_4.getJobId()

    @JvmStatic
    fun isNightLord(job: Int): Boolean = job / 10 == 41

    @JvmStatic
    fun isShadower(job: Int): Boolean = job / 10 == 42

    @JvmStatic
    fun isDualBlade(job: Int): Boolean = job / 10 == 43

    @JvmStatic
    fun isBuccaneer(job: Int): Boolean = job / 10 == 51

    @JvmStatic
    fun isCorsair(job: Int): Boolean = job / 10 == 52

    @JvmStatic
    fun isCannonShooter(jobId: Int): Boolean = jobId / 10 == 53 || jobId == 501

    @JvmStatic
    fun isJett(job: Int): Boolean = job / 10 == 57 || job == JobEnum.JETT_1.getJobId()

    @JvmStatic
    fun isDawnWarrior(job: Int): Boolean = job / 100 == 11

    @JvmStatic
    fun isBlazeWizard(job: Int): Boolean = job / 100 == 12

    @JvmStatic
    fun isWindArcher(id: Int): Boolean = id / 100 == 13

    @JvmStatic
    fun isNightWalker(id: Int): Boolean = id / 100 == 14

    @JvmStatic
    fun isThunderBreaker(id: Int): Boolean = id / 100 == 15

    @JvmStatic
    fun isMihile(id: Int): Boolean = id / 100 == 51 || id == 5000

    @JvmStatic
    fun isAran(jobId: Int): Boolean = jobId / 100 == 21 || jobId == 2000

    @JvmStatic
    fun isEvan(jobId: Int): Boolean = jobId / 100 == 22 || jobId == 2001

    @JvmStatic
    fun isMercedes(jobId: Int): Boolean = jobId / 100 == 23 || jobId == 2002

    @JvmStatic
    fun isPhantom(jobId: Int): Boolean = jobId / 100 == 24 || jobId == 2003

    @JvmStatic
    fun isShade(id: Int): Boolean = id == JobEnum.SHADE.getJobId() || id / 100 == 25

    @JvmStatic
    fun isHidden(jobId: Int): Boolean = jobId / 100 == 25 || jobId == 2005

    @JvmStatic
    fun isLuminous(jobId: Int): Boolean = jobId / 100 == 27 || jobId == 2004

    @JvmStatic
    fun isDemonSlayer(job: Int): Boolean = job == 3100 || job / 10 == 311

    @JvmStatic
    fun isDemonAvenger(job: Int): Boolean = job / 10 == 312 || job == 3101

    @JvmStatic
    fun isBattleMage(id: Int): Boolean = id >= JobEnum.BATTLE_MAGE_1.getJobId() && id <= JobEnum.BATTLE_MAGE_4.getJobId()

    @JvmStatic
    fun isWildHunter(job: Int): Boolean = job / 100 == 33

    @JvmStatic
    fun isMechanic(id: Int): Boolean = id >= JobEnum.MECHANIC_1.getJobId() && id <= JobEnum.MECHANIC_4.getJobId()

    @JvmStatic
    fun isXenon(jobId: Int): Boolean = jobId / 100 == 36 || jobId == 3002

    @JvmStatic
    fun isBlaster(id: Int): Boolean = id / 100 == 37

    @JvmStatic
    fun isHayato(id: Int): Boolean = id == JobEnum.HAYATO.getJobId() || id / 100 == 41

    @JvmStatic
    fun isKanna(id: Int): Boolean = id == JobEnum.KANNA.getJobId() || id / 100 == 42

    @JvmStatic
    fun isKaiser(jobId: Int): Boolean = jobId == JobEnum.KAISER.getJobId() || jobId / 100 == 61

    @JvmStatic
    fun isKain(jobId: Int): Boolean = jobId == JobEnum.KAIN.getJobId() || jobId == JobEnum.KAIN_1.getJobId() || jobId == JobEnum.KAIN_2.getJobId() || jobId == JobEnum.KAIN_3.getJobId() || jobId == JobEnum.KAIN_4.getJobId()

    @JvmStatic
    fun isCadena(jobId: Int): Boolean = jobId == 6002 || (jobId >= 6400 && jobId <= 6412)

    @JvmStatic
    fun isAngelicBuster(id: Int): Boolean = id == JobEnum.ANGELIC_BUSTER.getJobId() || id / 100 == 65

    @JvmStatic
    fun isAdele(id: Int): Boolean = id == JobEnum.ADELE.getJobId() || id >= JobEnum.ADELE_1.getJobId() && id <= JobEnum.ADELE_4.getJobId()

    @JvmStatic
    fun isIllium(jobId: Int): Boolean = jobId == 15000 || (jobId >= 15200 && jobId <= 15212)

    @JvmStatic
    fun isArk(jobId: Int): Boolean = jobId == 15001 || (jobId >= 15500 && jobId <= 15512)

    @JvmStatic
    fun isKhali(jobId: Int): Boolean = jobId == 15003 || (jobId >= 15400 && jobId <= 15412)

    @JvmStatic
    fun isHoYoung(id: Int): Boolean = id == JobEnum.HO_YOUNG.getJobId() || (id >= JobEnum.HO_YOUNG_1.getJobId() && id <= JobEnum.HO_YOUNG_4.getJobId())

    @JvmStatic
    fun isLara(id: Int): Boolean = id == JobEnum.LARA.getJobId() || (id >= JobEnum.LARA_1.getJobId() && id <= JobEnum.LARA_4.getJobId())

    @JvmStatic
    fun isRen(jobId: Int): Boolean = jobId == 16002 || (jobId >= 16100 && jobId <= 16112)

    @JvmStatic
    fun isMoXuan(jobId: Int): Boolean = jobId == 17000 || (jobId >= 17500 && jobId <= 17512)

    @JvmStatic
    fun isLynn(jobId: Int): Boolean = jobId == 17001 || (jobId >= 17200 && jobId <= 17212)

    @JvmStatic
    fun isJianghu(jobId: Int): Boolean = jobId / 1000 == 17

    @JvmStatic
    fun isSiaAstelle(jobId: Int): Boolean = jobId == 18000 || (jobId >= 18200 && jobId <= 18212)

    @JvmStatic
    fun isErelLight(jobId: Int): Boolean = jobId == 18001 || (jobId >= 18100 && jobId <= 18112)

    @JvmStatic
    fun isLethe(jobId: Int): Boolean = jobId == JobEnum.LETHE.getJobId() || (jobId >= JobEnum.LETHE_1.getJobId() && jobId <= JobEnum.LETHE_4.getJobId())

    @JvmStatic
    fun isGmJob(id: Int): Boolean = isGm(id) || isSuperGm(id)

    @JvmStatic
    fun isGm(id: Int): Boolean = id == JobEnum.GM.getJobId()

    @JvmStatic
    fun isSuperGm(id: Int): Boolean = id == JobEnum.SUPER_GM.getJobId()

    @JvmStatic
    fun isZero(jobId: Int): Boolean = jobId == JobEnum.ZERO.getJobId() || jobId == JobEnum.ZERO_1.getJobId() || jobId == JobEnum.ZERO_2.getJobId() || jobId == JobEnum.ZERO_3.getJobId() || jobId == JobEnum.ZERO_4.getJobId()

    @JvmStatic
    fun isBeastTamer(job: Int): Boolean = job == 11000 || (job >= 11200 && job <= 11212)

    @JvmStatic
    fun isKinesis(jobId: Int): Boolean = jobId == JobEnum.KINESIS_0.getJobId() || jobId == JobEnum.KINESIS_1.getJobId() || jobId == JobEnum.KINESIS_2.getJobId() || jobId == JobEnum.KINESIS_3.getJobId() || jobId == JobEnum.KINESIS_4.getJobId()

    @JvmStatic
    fun isPinkBean(job: Int): Boolean = job == JobEnum.PINK_BEAN_0.getJobId() || job == JobEnum.PINK_BEAN_1.getJobId()

    @JvmStatic
    fun isYeti(job: Int): Boolean = job == JobEnum.YETI_0.getJobId() || job == JobEnum.YETI.getJobId()

    @JvmStatic
    fun isBeforeFourthJob(job: Int): Boolean {
        if (isPinkBean(job) || isYeti(job)) {
            return false
        }
        return getAdvancementTier(job) < (if (isDualBlade(job)) 6 else 4)
    }

    @JvmStatic
    fun isExplorer(job: Int): Boolean = job >= 0 && job < 600 // good enough to catch them all

    @JvmStatic
    fun isAdventurerWarrior(jobId: Int): Boolean = jobId == JobEnum.WARRIOR.getJobId() || isHero(jobId) || isPaladin(jobId) || isDarkKnight(jobId)

    @JvmStatic
    fun isAdventurerMage(jobId: Int): Boolean = jobId == JobEnum.MAGICIAN.getJobId() || isFirePoison(jobId) || isIceLightning(jobId) || isBishop(jobId)

    @JvmStatic
    fun isAdventurerArcher(jobId: Int): Boolean = jobId == JobEnum.BOWMAN.getJobId() || isBowMaster(jobId) || isMarksman(jobId) || isPathFinder(jobId)

    @JvmStatic
    fun isAdventurerThief(jobId: Int): Boolean = jobId == JobEnum.THIEF.getJobId() || isNightLord(jobId) || isShadower(jobId) || isDualBlade(jobId)

    @JvmStatic
    fun isAdventurerPirate(jobId: Int): Boolean = jobId == JobEnum.PIRATE.getJobId() || isBuccaneer(jobId) || isCorsair(jobId) || isCannonShooter(jobId)

    @JvmStatic
    fun isCygnusKnight(jobId: Int): Boolean = jobId / 1000 == 1

    @JvmStatic
    fun isLegends(jobId: Int): Boolean = jobId / 1000 == 2

    @JvmStatic
    fun isResistance(jobId: Int): Boolean = jobId / 1000 == 3

    @JvmStatic
    fun isDemon(jobId: Int): Boolean = jobId / 100 == 31 || jobId == 3001

    @JvmStatic
    fun isSengoku(jobId: Int): Boolean = jobId / 1000 == 4

    @JvmStatic
    fun isLeader(jobId: Int): Boolean = jobId / 1000 == 5

    @JvmStatic
    fun isNova(jobId: Int): Boolean = jobId / 1000 == 6

    @JvmStatic
    fun isFlora(jobId: Int): Boolean = jobId / 1000 == 15

    @JvmStatic
    fun isAnima(jobId: Int): Boolean = jobId / 1000 == 16

    @JvmStatic
    fun getMainStatByJob(job: Int): BaseStat? {
        if (isWarriorEquipJob(job)) {
            if (isDemonAvenger(job)) {
                return BaseStat.mhp
            }
            return BaseStat.str
        } else if (isMageEquipJob(job)) {
            return BaseStat.inte
        } else if (isArcherEquipJob(job)) {
            return BaseStat.dex
        } else if (isThiefEquipJob(job)) {
            return BaseStat.luk
        } else if (isPirateEquipJob(job)) {
            return if (isBuccaneer(job) || isCannonShooter(job) || isThunderBreaker(job) ||
                    isShade(job) || isArk(job) || isYeti(job)) {
                BaseStat.str
            } else {
                BaseStat.dex
            }
        }
        return null
    }

    /** Extra Skill from Loaded Dice, for those jobs that don't have Throw Die skill. */
    @JvmStatic
    fun requiresLuckyDice(jobId: Int): Boolean =
        isXenon(jobId) || isJett(jobId) || isThunderBreaker(jobId) || isShade(jobId) || isAngelicBuster(jobId) || isArk(jobId)

    @JvmStatic
    fun isNoMpJob(job: Int): Boolean = isDemon(job) || job == JobEnum.ZERO.getJobId() || job / 100 == JobEnum.ZERO_1.getJobId() / 100 || job == COLLAB_BEGINNER_NO_MP || job == COLLAB_NO_MP

    @JvmStatic
    fun isNoManaJob(job: Int): Boolean = // v271: Kanna (v266 rewrite) and Kinesis (v270 Redux) use MP
        isDemon(job) || isAngelicBuster(job) || isZero(job)

    @JvmStatic
    fun isWarriorEquipJob(jobId: Int): Boolean = isAdventurerWarrior(jobId) || isPinkBean(jobId) || isDawnWarrior(jobId) || isMihile(jobId) || isAran(jobId) || isKaiser(jobId) || isBlaster(jobId) || isDemon(jobId) || isHayato(jobId) || isZero(jobId) || isAdele(jobId) || isRen(jobId) || isErelLight(jobId)

    @JvmStatic
    fun isMageEquipJob(jobId: Int): Boolean = isBeastTamer(jobId) || isKinesis(jobId) || isAdventurerMage(jobId) || isBlazeWizard(jobId) || isEvan(jobId) || isLuminous(jobId) || isBattleMage(jobId) || isKanna(jobId) || isIllium(jobId) || isLara(jobId) || isLynn(jobId) || isSiaAstelle(jobId) || isLethe(jobId)

    @JvmStatic
    fun isArcherEquipJob(jobId: Int): Boolean = isAdventurerArcher(jobId) || isWindArcher(jobId) || isMercedes(jobId) || isWildHunter(jobId) || isKain(jobId)

    @JvmStatic
    fun isThiefEquipJob(jobId: Int): Boolean = isAdventurerThief(jobId) || isNightWalker(jobId) || isPhantom(jobId) || isXenon(jobId) || isCadena(jobId) || isHoYoung(jobId) || isKhali(jobId)

    @JvmStatic
    fun isPirateEquipJob(jobId: Int): Boolean =
        isAdventurerPirate(jobId) || isThunderBreaker(jobId) || isShade(jobId) || isAngelicBuster(jobId) ||
                isXenon(jobId) || isMechanic(jobId) || isJett(jobId) || isArk(jobId) || isMoXuan(jobId) ||
                isYeti(jobId) // Yeti All Soft Now!: every Pirate equip

    @JvmStatic
    fun getBranchIdByJob(job: Int): Int {
        if (isLuminous(job)) {
            return 2 // Mage
        } else if (isXenon(job)) {
            return 4 // Thief
        } else if (isBlaster(job)) {
            return 1 // Warrior
        }
        return (job % 1000) / 100
    }

    /** The job number GMS puts in the "SP gained" message: 400 at a 1st job, 430 at a 2nd, whatever the class. */
    @JvmStatic
    fun getIncSpMessageJob(jobId: Int): Short = when (getAdvancementTier(jobId)) {
        1 -> INC_SP_FIRST_JOB
        2 -> INC_SP_SECOND_JOB
        else -> jobId.toShort()
    }

    @JvmStatic
    fun isExtendSpJob(jobId: Int): Boolean = // the client's list (0x14061f130) has neither Pink Bean nor Yeti: their stat block carries a short SP
        !isBeastTamer(jobId) && !isPinkBean(jobId) && !isYeti(jobId) && !isGmJob(jobId) && jobId != 800

    @JvmStatic
    fun getJobEnumById(jobId: Int): JobEnum? = JobEnum.values().firstOrNull { it.getJobId() == jobId }

    @JvmStatic
    fun getDamageConstant(job: Int): Double { // get_job_damage_const
        if (job > 222) {
            if (job > 1200) {
                if (job >= 1210 && job <= 1212)
                    return 0.2
            } else if (job == 1200 || job >= 230 && job <= 232) {
                return 0.2
            }
            return 0.0
        }
        if (job < 220) {
            return when (job) {
                110, 111, 112 -> 0.1
                200, 210, 211, 212 -> 0.2
                else -> 0.0
            }
        }
        return 0.2
    }

    @JvmStatic
    fun getJobCategory(job: Int): Int {
        return when (job / 100) {
            27, 140, 142 -> 2
            36 -> 4
            37 -> 1
            else -> job % 1000 / 100
        }
    }

    @JvmStatic
    fun getJobLevelByZeroSkillID(skillID: Int): Byte {
        val prefix = (skillID % 1000) / 100
        return (if (prefix == 1) 2 else if (prefix == 2) 1 else 3).toByte()
    }

    @JvmStatic
    fun isMatchingForBeginnerjob(job: Int, beginnerJob: Int): Boolean = when (beginnerJob) {
        0 -> isExplorer(job)
        2000 -> isAran(job)
        2001 -> isEvan(job)
        2002 -> isMercedes(job)
        2003 -> isPhantom(job)
        2004 -> isLuminous(job)
        2005 -> isShade(job)
        3000 -> isResistance(job)
        3001 -> isDemon(job)
        3002 -> isXenon(job)
        4001 -> isHayato(job)
        4002 -> isKanna(job)
        6000 -> isKaiser(job)
        6001 -> isAngelicBuster(job)
        6002 -> isCadena(job)
        10000 -> isZero(job)
        11000 -> isBeastTamer(job)
        14000 -> isKinesis(job)
        15000 -> isIllium(job)
        15001 -> isArk(job)
        15002 -> isAdele(job)
        16000 -> isHoYoung(job)
        16001 -> isLara(job)
        1000 -> isCygnusKnight(job)
        5000 -> isMihile(job)
        6003 -> isKain(job)
        15003 -> isKhali(job)
        16002 -> isRen(job)
        17000 -> isMoXuan(job)
        17001 -> isLynn(job)
        18000 -> isSiaAstelle(job)
        18001 -> isErelLight(job)
        19000 -> isLethe(job)
        else -> false
    }

    @JvmStatic
    fun raceOfLoginIndex(index: Int): Int = // The race of a v272 login job list index (client: index = race below 33, else race - 967).
        if (index < LOGIN_PLAIN_RACES) index else index - LOGIN_PLAIN_RACES + LOGIN_FIRST_HIGH_RACE

    @JvmStatic
    fun isBeginnerJob(jobId: Int): Boolean {
        if (jobId == 7000 || jobId == 7100 || jobId == 7200) {
            return false
        }
        return when (jobId) {
            8001, 15001, 15002, 15000, 6001, 6002, 6003, // Kain
            4001, 4002, 3001, 3002, 2001, 2002, 2003, 2004, 2005,
            16001, 16002, // Ren
            15003, // Khali
            17001, // Lynn
            18001, // Erel Light
            13001 -> // Yeti
                true
            else -> jobId % 1000 == 0 || jobId / 100 == 8000 || jobId / 100 == 8001
        }
    }

    @JvmStatic
    fun getJobLevel(jobId: Int): Int {
        if (isBeginnerJob(jobId) || (jobId % 100 == 0) || jobId == 301 || jobId == 501 || jobId == 3101 || jobId == 508) {
            return 1
        }
        if (isEvan(jobId)) {
            return getEvanJobLevel(jobId)
        }
        if (isDualBlade(jobId)) {
            val prefix = jobId - 430
            return if (prefix <= 4) prefix + 2 else prefix
        }
        val prefix = jobId % 10
        return if (prefix <= 2) prefix + 2 else 0
    }

    /**
     * @return the advancement tier of a job: 0 for beginners, then 1-4 (1-6 for Dual Blades), which is also the job's
     * ExtendSP slot
     */
    @JvmStatic
    fun getAdvancementTier(jobId: Int): Int {
        if (isBeginnerJob(jobId) || isGmJob(jobId)) {
            return 0
        }
        return getJobLevel(jobId)
    }

    /**
     * @return the SP the advancement to the given tier of the given job's class gives (0 for classes that don't get
     * any: Zero, Pink Bean, Yeti and Beast Tamer, which have no job advancements, and beginners)
     */
    @JvmStatic
    fun getJobAdvancementSpByTier(jobId: Int, tier: Int): Int {
        if (isZero(jobId) || isPinkBean(jobId) || isYeti(jobId) || isBeastTamer(jobId) || isGmJob(jobId) || tier <= 0) {
            return 0
        }
        if (isSiaAstelle(jobId) && tier == 1) {
            return SIA_FIRST_JOB_SP
        }
        val table = if (isDualBlade(jobId)) DUAL_BLADE_ADVANCEMENT_SP else JOB_ADVANCEMENT_SP
        return if (tier < table.size) table[tier] else 0
    }

    /**
     * @return the SP the advancement to this job gives on live servers
     */
    @JvmStatic
    fun getJobAdvancementSp(jobId: Int): Int = getJobAdvancementSpByTier(jobId, getAdvancementTier(jobId))

    @JvmStatic
    fun getJobLevelForMasterSkillCheck(jobId: Int): Int {
        if (isBeginnerJob(jobId) || (jobId % 100 == 0) || jobId == 501 || jobId == 3101 || jobId == 301 || jobId == 508) {
            return 1
        }
        if (isEvan(jobId)) {
            return getEvanJobLevel(jobId)
        }
        if (isDualBlade(jobId)) {
            val prefix = (jobId - 430) / 2
            return if (prefix <= 2) prefix + 2 else prefix
        }
        val prefix = jobId % 10
        return if (prefix <= 2) prefix + 2 else 0
    }

    @JvmStatic
    fun getJobLevelByCharLevel(job: Int, subJob: Int, charLevel: Int): Int {
        if (isDualBlade(job) || (job == 400 && subJob == 1)) {
            return when {
                charLevel <= 10 -> 0
                charLevel <= 20 -> 1
                charLevel <= 30 -> 2
                charLevel <= 45 -> 3
                charLevel <= 60 -> 4
                charLevel <= 100 -> 5
                else -> 6
            }
        }
        return when {
            charLevel <= 10 -> 0
            charLevel <= 30 -> 1
            charLevel <= 60 -> 2
            charLevel <= 100 -> 3
            else -> 4
        }
    }

    private fun getEvanJobLevel(jobId: Int): Int = when (jobId) {
        2200, 2210 -> 1
        2211, 2212, 2213 -> 2
        2214, 2215, 2216 -> 3
        2217, 2218 -> 4
        else -> 0
    }

    @JvmStatic
    fun getJobByJobLevel(job: Int, jobLevel: Byte): Int {
        if (jobLevel.toInt() == 0) {
            return JobEnum.getJobById(job)!!.getBeginnerJobId().toInt()
        }
        val baseJob = job / 100
        val path = (job / 10) % 10
        return baseJob * 100 + path * 10 + (jobLevel - 1)
    }

    @JvmField
    val CLASS_RANKING_MAP: List<Tuple<String, Int>> = listOf(
        Tuple("Hero", JobEnum.HERO.getJobId()),
        Tuple("Paladin", JobEnum.PALADIN.getJobId()),
        Tuple("Dark Knight", JobEnum.DARK_KNIGHT.getJobId()),
        Tuple("Mage Fire Poison", JobEnum.FP_ARCHMAGE.getJobId()),
        Tuple("Mage Ice Lightning", JobEnum.IL_ARCHMAGE.getJobId()),
        Tuple("Bishop", JobEnum.BISHOP.getJobId()),
        Tuple("Bow Master", JobEnum.BOWMASTER.getJobId()),
        Tuple("Marksman", JobEnum.MARKSMAN.getJobId()),
        Tuple("Pathfinder", JobEnum.PATHFINDER_4.getJobId()),
        Tuple("Night Lord", JobEnum.NIGHT_LORD.getJobId()),
        Tuple("Shadower", JobEnum.SHADOWER.getJobId()),
        Tuple("Blade Master", JobEnum.BLADE_MASTER.getJobId()),
        Tuple("Buccaneer", JobEnum.BUCCANEER.getJobId()),
        Tuple("Corsair", JobEnum.CORSAIR.getJobId()),
        Tuple("Cannon Master", JobEnum.CANNON_MASTER.getJobId()),
        Tuple("Jett", JobEnum.JETT_4.getJobId()),
        Tuple("Dawn Warrior", JobEnum.DAWN_WARRIOR_4.getJobId()),
        Tuple("Blaze Wizard", JobEnum.BLAZE_WIZARD_4.getJobId()),
        Tuple("Wind Archer", JobEnum.WIND_ARCHER_4.getJobId()),
        Tuple("Night Walker", JobEnum.NIGHT_WALKER_4.getJobId()),
        Tuple("Thunder Breaker", JobEnum.THUNDER_BREAKER_4.getJobId()),
        Tuple("Aran", JobEnum.ARAN_4.getJobId()),
        Tuple("Evan", JobEnum.EVAN_4.getJobId()),
        Tuple("Mercedes", JobEnum.MERCEDES_4.getJobId()),
        Tuple("Phantom", JobEnum.PHANTOM_4.getJobId()),
        Tuple("Shade", JobEnum.SHADE_4.getJobId()),
        Tuple("Luminous", JobEnum.LUMINOUS_4.getJobId()),
        Tuple("Demon Slayer", JobEnum.DEMON_SLAYER_4.getJobId()),
        Tuple("Demon Avenger", JobEnum.DEMON_AVENGER_4.getJobId()),
        Tuple("Battle Mage", JobEnum.BATTLE_MAGE_4.getJobId()),
        Tuple("Wild Hunter", JobEnum.WILD_HUNTER_4.getJobId()),
        Tuple("Mechanic", JobEnum.MECHANIC_4.getJobId()),
        Tuple("Blaster", JobEnum.BLASTER_4.getJobId()),
        Tuple("Xenon", JobEnum.XENON_4.getJobId()),
        Tuple("Hayato", JobEnum.HAYATO_4.getJobId()),
        Tuple("Kanna", JobEnum.KANNA_4.getJobId()),
        Tuple("Mihile", JobEnum.MIHILE_4.getJobId()),
        Tuple("Kaiser", JobEnum.KAISER_4.getJobId()),
        Tuple("Kain", JobEnum.KAIN_4.getJobId()),
        Tuple("Cadena", JobEnum.CADENA_4.getJobId()),
        Tuple("Angelic buster", JobEnum.ANGELIC_BUSTER_4.getJobId()),
        Tuple("Zero", JobEnum.ZERO_4.getJobId()),
        Tuple("Beast Tamer", JobEnum.BEAST_TAMER_4.getJobId()),
        Tuple("Kinesis", JobEnum.KINESIS_4.getJobId()),
        Tuple("Adele", JobEnum.ADELE_4.getJobId()),
        Tuple("Illium", JobEnum.ILLIUM_4.getJobId()),
        Tuple("Ark", JobEnum.ARK_4.getJobId()),
        Tuple("Ho Young", JobEnum.HO_YOUNG_4.getJobId()),
        Tuple("Lara", JobEnum.LARA_4.getJobId()),
        Tuple("Khali", JobEnum.KHALI_4.getJobId()),
        Tuple("Ren", JobEnum.REN_4.getJobId()),
        Tuple("Mo Xuan", JobEnum.MO_XUAN_4.getJobId()),
        Tuple("Lynn", JobEnum.LYNN_4.getJobId()),
        Tuple("Sia Astelle", JobEnum.SIA_ASTELLE_4.getJobId()),
        Tuple("Erel Light", JobEnum.EREL_LIGHT_4.getJobId()),
        Tuple("Lethe", JobEnum.LETHE_4.getJobId()),
    )

    @JvmStatic
    fun getNameByJobId(jobId: Int): String =
        CLASS_RANKING_MAP.stream().filter { t -> t.right == jobId }.findFirst().orElse(null)!!.left

    private val VSkillsToGiveUponReachingV: Map<Int, List<Int>> = mapOf(
        JobEnum.EREL_LIGHT_4.getJobId() to listOf(400011165, 400011167, 400011168, 400011176),
        JobEnum.LETHE_4.getJobId() to listOf(Lethe.DOMINUS_DREAD_ONSLAUGHT, Lethe.DOMINUS_PACK_UNITED, Lethe.DOMINUS_AZRATH, Lethe.CHAINS_OF_COMMAND),
        JobEnum.HERO.getJobId() to listOf(Hero.BURNING_SOUL_BLADE, Hero.WORLDREAVER, Hero.COMBO_INSTINCT, Hero.SWORD_ILLUSION),
        JobEnum.PALADIN.getJobId() to listOf(Paladin.DIVINE_ECHO, Paladin.HAMMERS_OF_THE_RIGHTEOUS, Paladin.GRAND_GUARDIAN, Paladin.MIGHTY_MJOLNIR),
        JobEnum.DARK_KNIGHT.getJobId() to listOf(DarkKnight.SPEAR_OF_DARKNESS, DarkKnight.RADIANT_EVIL, DarkKnight.CALAMITOUS_CYCLONE, DarkKnight.DARKNESS_AURA),
        JobEnum.BOWMASTER.getJobId() to listOf(BowMaster.STORM_OF_ARROWS, BowMaster.INHUMAN_SPEED, BowMaster.QUIVER_BARRAGE, BowMaster.SILHOUETTE_MIRAGE),
        JobEnum.MARKSMAN.getJobId() to listOf(Marksman.PERFECT_SHOT, Marksman.SPLIT_SHOT, Marksman.SURGE_BOLT, Marksman.REPEATING_CROSSBOW_CARTRIDGE),
        JobEnum.PATHFINDER_4.getJobId() to listOf(Pathfinder.NOVA_BLAST, Pathfinder.ANCIENT_TEMPEST, Pathfinder.OBSIDIAN_BARRIER_NONE, Pathfinder.RELIC_UNBOUND),
        JobEnum.BISHOP.getJobId() to listOf(Bishop.BENEDICTION, Bishop.ANGEL_OF_BALANCE_BENEVOLENCE, Bishop.PEACEMAKER_TRAVEL, Bishop.DIVINE_PUNIHSMENT),
        JobEnum.FP_ARCHMAGE.getJobId() to listOf(FirePoison.DOT_PUNISHER, FirePoison.POISON_NOVA, FirePoison.ELEMENTAL_FURY, FirePoison.POISON_CHAIN_1),
        JobEnum.IL_ARCHMAGE.getJobId() to listOf(IceLightning.FROST_ARK, IceLightning.BOLT_BARRAGE, IceLightning.SPIRIT_OF_SNOW, IceLightning.JUPITER_THUNDER),
        JobEnum.NIGHT_LORD.getJobId() to listOf(NightLord.THROWING_STAR_BARRAGE, NightLord.SHURRIKANE, NightLord.DARK_LORDS_OMEN, NightLord.THROW_BLASTING_BUFF),
        JobEnum.SHADOWER.getJobId() to listOf(Shadower.SHADOW_ASSAULT, Shadower.TRICKBLADE, Shadower.SONIC_BLOW, Shadower.SLASH_SHADOW_FORMATION),
        JobEnum.BLADE_MASTER.getJobId() to listOf(BladeMaster.BLADE_TEMPEST, BladeMaster.BLADES_OF_DESTINY, BladeMaster.BLADE_TORNADO, BladeMaster.HAUNTED_EDGE),
        JobEnum.BUCCANEER.getJobId() to listOf(Buccaneer.MELTDOWN, Buccaneer.LORD_OF_THE_DEEP, Buccaneer.SERPENT_VORTEX, Buccaneer.HOWLING_FIST),
        JobEnum.CORSAIR.getJobId() to listOf(Corsair.BULLET_BARRAGE, Corsair.TARGET_LOCK, Corsair.NAUTILUS_ASSAULT, Corsair.DEATH_TRIGGER),
        JobEnum.CANNON_MASTER.getJobId() to listOf(Cannoneer.BIG_HUGE_GIGANTIC_ROCKET, Cannoneer.NUCLEAR_OPTION, Cannoneer.SPECIAL_MONKEY_SIDEKICK, Cannoneer.POOLMAKER_BUFF),
        JobEnum.JETT_4.getJobId() to listOf(Jett.GRAVITY_CRUSH, Jett.SUBORBITAL_SUMMON_BIG, Jett.ALLIED_FURY, Jett.ANTI_GRAVITY_CYCLE_SUMMON),
        JobEnum.DAWN_WARRIOR_4.getJobId() to listOf(DawnWarrior.COSMOS, DawnWarrior.RIFT_OF_DAMNATION, DawnWarrior.SOUL_ECLIPSE, DawnWarrior.FLARE_SLASH_SUN),
        JobEnum.BLAZE_WIZARD_4.getJobId() to listOf(BlazeWizard.ORBITAL_INFERNO, BlazeWizard.SAVAGE_FLAME, BlazeWizard.INFERNO_SPHERE, BlazeWizard.SALAMANDER_MISCHIEF),
        JobEnum.WIND_ARCHER_4.getJobId() to listOf(WindArcher.HOWLING_GALE_1, WindArcher.MERCILESS_WINDS, WindArcher.GALE_BARRIER, WindArcher.VORTEX_SPHERE),
        JobEnum.NIGHT_WALKER_4.getJobId() to listOf(NightWalker.SHADOW_SPEAR, NightWalker.GREATER_DARK_SERVANT, NightWalker.SHADOW_BITE, NightWalker.RAPID_THROW),
        JobEnum.THUNDER_BREAKER_4.getJobId() to listOf(ThunderBreaker.LIGHTNING_CASCADE, ThunderBreaker.SHARK_TORPEDO, ThunderBreaker.TRIDENT_STRIKE, ThunderBreaker.LIGHTNING_SPEAR_MULTISTRIKE_SKILL),
        JobEnum.ARAN_4.getJobId() to listOf(Aran.ADRENALINE_SURGE, Aran.MAHAS_CARNAGE, Aran.FENRIR_CRASH, Aran.BLIZZARD_TEMPEST),
        JobEnum.EVAN_4.getJobId() to listOf(Evan.ELEMENTAL_BARRAGE, Evan.DRAGON_SLAM, Evan.ELEMENTAL_RADIANCE, Evan.SPIRAL_OF_MANA),
        JobEnum.MERCEDES_4.getJobId() to listOf(Mercedes.SPIRIT_OF_ELLUEL, Mercedes.SYLVIDIAS_FLIGHT, Mercedes.IRKILLAS_WRATH, Mercedes.ROYAL_KNIGHTS),
        JobEnum.PHANTOM_4.getJobId() to listOf(Phantom.LUCK_OF_THE_DRAW, Phantom.ACE_IN_THE_HOLE, Phantom.PHANTOMS_MARK, Phantom.RIFT_BREAK_TELEPORT),
        JobEnum.SHADE_4.getJobId() to listOf(Shade.SPIRIT_FLOW, Shade.SPIRITGATE_SUMMONER, Shade.TRUE_SPIRIT_CLAW, Shade.SMASHING_MULTIPUNCH_KEYDOWN),
        JobEnum.LUMINOUS_4.getJobId() to listOf(Luminous.DOOR_OF_LIGHT, Luminous.AETHER_CONDUIT_L, Luminous.BAPTISM_OF_LIGHT_AND_DARKNESS, Luminous.LIBERATION_ORB),
        JobEnum.DEMON_SLAYER_4.getJobId() to listOf(DemonSlayer.DEMON_AWAKENING, DemonSlayer.SPIRIT_OF_RAGE, DemonSlayer.ORTHRUS, DemonSlayer.DEMON_BANE),
        JobEnum.DEMON_AVENGER_4.getJobId() to listOf(DemonAvenger.DEMONIC_FRENZY, DemonAvenger.DEMONIC_BLAST_HOLDDOWN, DemonAvenger.DIMENSIONAL_SWORD_SUMMON, DemonAvenger.REVENANT),
        JobEnum.BATTLE_MAGE_4.getJobId() to listOf(BattleMage.AURA_SCYTHE, BattleMage.ALTAR_OF_ANNIHILATION, BattleMage.GRIM_HARVEST, BattleMage.ABYSSAL_LIGHTNING),
        JobEnum.WILD_HUNTER_4.getJobId() to listOf(WildHunter.COMMAND_PREDATORS_EYE, WildHunter.WILD_ARROW_BLAST_OVERDRIVE, WildHunter.PRIMAL_BLOOM, WildHunter.OVERBITE),
        JobEnum.MECHANIC_4.getJobId() to listOf(Mechanic.DOOMSDAY_DEVICE, Mechanic.MOBILE_MISSILE_BATTERY, Mechanic.FULL_METAL_BARRAGE, Mechanic.MECHA_CARRIER),
        JobEnum.XENON_4.getJobId() to listOf(Xenon.OMEGA_BLASTER, Xenon.CORE_OVERLOAD_BUFF, Xenon.HYPOGRAM_FIELD_FUSION, Xenon.PHOTON_RAY),
        JobEnum.BLASTER_4.getJobId() to listOf(Blaster.ROCKET_PUNCH, Blaster.GATLING_PUNCH, Blaster.BULLET_BLAST, Blaster.AFTERIMAGE_SHOCK_1),
        JobEnum.HAYATO_4.getJobId() to listOf(Hayato.SHOGETSU_FORM, Hayato.CRASHING_TIDE, Hayato.LIGHT_CUTTER, Hayato.WAILING_HEAVENS),
        JobEnum.KANNA_4.getJobId() to listOf(Kanna.YUKI_MUSUME_SHOUKAN, Kanna.SPIRITS_DOMAIN, Kanna.LIBERATED_SPIRIT_CIRCLE_SMALL, Kanna.UNLEASH_SOUL_SEARING_VENOM),
        JobEnum.MIHILE_4.getJobId() to listOf(Mihile.SHIELD_OF_LIGHT, Mihile.SWORD_OF_LIGHT, Mihile.RADIANT_SOUL, Mihile.LIGHT_OF_COURAGE_BUFF),
        JobEnum.KAISER_4.getJobId() to listOf(Kaiser.NOVA_GUARDIANS, Kaiser.BLADEFALL_ATTACK, Kaiser.DRACO_SURGE_ATTACK, Kaiser.DRAGON_BLAZE),
        JobEnum.KAIN_4.getJobId() to listOf(Kain.DRAGON_BURST, Kain.FATAL_BLITZ, Kain.THANATOS_DESCENT, Kain.GRIP_OF_AGONY),
        JobEnum.CADENA_4.getJobId() to listOf(Cadena.APOCALYPSE_CANNON_SUMMON, Cadena.CHAIN_ARTS_VOID_STRIKE_BUFF, Cadena.CHAIN_ARTS_MAELSTROM, Cadena.MUSCLE_MEMORY_FINALE),
        JobEnum.ANGELIC_BUSTER_4.getJobId() to listOf(AngelicBuster.SPARKLE_BURST, AngelicBuster.SUPER_STAR_SPOTLIGHT, AngelicBuster.MIGHTY_MASCOT, AngelicBuster.TRINITY_FUSION),
        JobEnum.ZERO_4.getJobId() to listOf(Zero.CHRONO_BREAK, Zero.TWIN_BLADES_OF_TIME_START, Zero.SHADOW_FLASH_ALPHA_TILE, Zero.EGO_WEAPON_ALPHA),
        JobEnum.BEAST_TAMER_4.getJobId() to listOf(BeastTamer.CHAMP_CHARGE, BeastTamer.CUB_CAVALRY, BeastTamer.AERIAL_RELIEF, BeastTamer.THE_GREATEST_SHOW_ON_MAPLE_WORLD_IS_COMING),
        JobEnum.KINESIS_4.getJobId() to listOf(Kinesis.PSYCHIC_SHOCKWAVE, Kinesis.PSYCHIC_NOVA, Kinesis.ULTIMATE_CHECKMATE, Kinesis.PSYCHIC_CASTLE),
        JobEnum.ADELE_4.getJobId() to listOf(Adele.RUIN, Adele.INFINITE, Adele.LEGACY_RESTORATION, Adele.STORM),
        JobEnum.ILLIUM_4.getJobId() to listOf(Illium.CRYSTAL_IGNITION, Illium.TEMPLAR_KNIGHT, Illium.CRYSTALLINE_SPIRIT, Illium.CRYSTAL_GATE),
        JobEnum.ARK_4.getJobId() to listOf(Ark.INFINITY_SPELL, Ark.ABYSSAL_RECALL, Ark.NIGHTMARES_ESCAPE, Ark.ENDLESSLY_STARVING_BEAST),
        JobEnum.LARA_4.getJobId() to listOf(Lara.BIG_STRETCH, Lara.LANDS_CONNECTION, Lara.SURGING_ESSENCE, Lara.WINDING_MOUNTAIN_RIDGE_1),
        JobEnum.HO_YOUNG_4.getJobId() to listOf(HoYoung.HYPER_CLONE_RAMPAGE_BUFF, HoYoung.MOUNTAIN_SPIRIT, HoYoung.GODS_COMING, HoYoung.THREE_PATHS_APPARITION_BUFF),
        JobEnum.KHALI_4.getJobId() to listOf(Khali.HEX_PANDEMONIUM, Khali.VOID_BURST, Khali.ARTS_ASTRA, Khali.RESONATE_ULTIMATUM),
        JobEnum.REN_4.getJobId() to listOf(Ren.THOUSAND_BLOSSOM_FLURRY, Ren.SOUL_IMMEASURABLE, Ren.DANCING_ANNIHILATION, Ren.BLADE_OF_THE_UNBOUND_HEART_CORE),
        JobEnum.MO_XUAN_4.getJobId() to listOf(MoXuan.SOUL_ART_BENEATH_HEAVEN, MoXuan.SOUL_ART_THE_CONQUERED_SELF, MoXuan.SOUL_ART_THE_OPENED_GATE, MoXuan.DIVINE_ART_CRASHING_EARTH),
        JobEnum.LYNN_4.getJobId() to listOf(Lynn.BEAST_RAGE, Lynn.BEAK_STRIKE, Lynn.FOCUS_AWAKEN, Lynn.NATURE_GRACE),
        JobEnum.SIA_ASTELLE_4.getJobId() to listOf(SiaAstelle.SHINE, SiaAstelle.STELLAR_XI_SIRIUS, SiaAstelle.STELLAR_XII_SADALSUUD, SiaAstelle.SAVIOR_CIRCLE),
    )

    @JvmStatic
    fun GetVSkillsToGiveUponReachingV(jobId: Int): List<Int>? = VSkillsToGiveUponReachingV[jobId]

    @JvmStatic
    fun encode(outPacket: OutPacket) {
        outPacket.encodeByte(enableJobs)

        if (enableJobs) {
            outPacket.encodeByte(jobOrder)
            // v272: 39 entries indexed by race (0..32, then 1000..1005 at 33..38); races not in LoginJob are off
            for (i in 0 until LOGIN_JOB_COUNT) {
                val race = raceOfLoginIndex(i)
                // GMS also turns slot 31 on (Erel Light's new-class slot on the class screen)
                val job = LoginJob.getLoginJobById(if (race == 31) LoginJob.EREL_LIGHT.getJobType() else race)
                val flag = job?.getFlag() ?: 0
                outPacket.encodeByte(flag)
                outPacket.encodeShort(flag)
            }
        }
    }

    enum class JobEnum(jobId: Int, beginnerJobId: Int) {
        BEGINNER(0, 0),
        WARRIOR(100, 0),
        FIGHTER(110, 0),
        CRUSADER(111, 0),
        HERO(112, 0),
        PAGE(120, 0),
        WHITE_KNIGHT(121, 0),
        PALADIN(122, 0),
        SPEARMAN(130, 0),
        DRAGON_KNIGHT(131, 0),
        DARK_KNIGHT(132, 0),
        MAGICIAN(200, 0),
        FP_WIZARD(210, 0),
        FP_MAGE(211, 0),
        FP_ARCHMAGE(212, 0),
        IL_WIZARD(220, 0),
        IL_MAGE(221, 0),
        IL_ARCHMAGE(222, 0),
        CLERIC(230, 0),
        PRIEST(231, 0),
        BISHOP(232, 0),
        BOWMAN(300, 0),
        HUNTER(310, 0),
        RANGER(311, 0),
        BOWMASTER(312, 0),
        CROSSBOWMAN(320, 0),
        SNIPER(321, 0),
        MARKSMAN(322, 0),
        PATHFINDER_1(301, 0),
        PATHFINDER_2(330, 0),
        PATHFINDER_3(331, 0),
        PATHFINDER_4(332, 0),
        THIEF(400, 0),
        ASSASSIN(410, 0),
        HERMIT(411, 0),
        NIGHT_LORD(412, 0),
        BANDIT(420, 0),
        CHIEF_BANDIT(421, 0),
        SHADOWER(422, 0),
        BLADE_RECRUIT(430, 0),
        BLADE_ACOLYTE(431, 0),
        BLADE_SPECIALIST(432, 0),
        BLADE_LORD(433, 0),
        BLADE_MASTER(434, 0),
        PIRATE(500, 0),
        PIRATE_CANNONEER(501, 0),
        JETT_1(508, 0),
        BRAWLER(510, 0),
        MARAUDER(511, 0),
        BUCCANEER(512, 0),
        GUNSLINGER(520, 0),
        OUTLAW(521, 0),
        CORSAIR(522, 0),
        CANNONEER(530, 0),
        CANNON_BLASTER(531, 0),
        CANNON_MASTER(532, 0),
        JETT_2(570, 0),
        JETT_3(571, 0),
        JETT_4(572, 0),
        MANAGER(800, 0),
        GM(900, 0),
        SUPER_GM(910, 0),
        NOBLESSE(1000, 1000),
        DAWN_WARRIOR_1(1100, 1000),
        DAWN_WARRIOR_2(1110, 1000),
        DAWN_WARRIOR_3(1111, 1000),
        DAWN_WARRIOR_4(1112, 1000),
        BLAZE_WIZARD_1(1200, 1000),
        BLAZE_WIZARD_2(1210, 1000),
        BLAZE_WIZARD_3(1211, 1000),
        BLAZE_WIZARD_4(1212, 1000),
        WIND_ARCHER_1(1300, 1000),
        WIND_ARCHER_2(1310, 1000),
        WIND_ARCHER_3(1311, 1000),
        WIND_ARCHER_4(1312, 1000),
        NIGHT_WALKER_1(1400, 1000),
        NIGHT_WALKER_2(1410, 1000),
        NIGHT_WALKER_3(1411, 1000),
        NIGHT_WALKER_4(1412, 1000),
        THUNDER_BREAKER_1(1500, 1000),
        THUNDER_BREAKER_2(1510, 1000),
        THUNDER_BREAKER_3(1511, 1000),
        THUNDER_BREAKER_4(1512, 1000),
        LEGEND(2000, 2000),
        EVAN_NOOB(2001, 2001),
        ARAN_1(2100, 2000),
        ARAN_2(2110, 2000),
        ARAN_3(2111, 2000),
        ARAN_4(2112, 2000),
        EVAN_1(2200, 2001), // v232 Evan job ids (the skills are on 2200/2211/2214/2217)
        EVAN_2(2211, 2001),
        EVAN_3(2214, 2001),
        EVAN_4(2217, 2001),
        EVAN_1_OLD(2210, 2001), // older Evan job ids, kept so existing characters still load
        EVAN_2_OLD(2212, 2001),
        MERCEDES(2002, 2002),
        MERCEDES_1(2300, 2002),
        MERCEDES_2(2310, 2002),
        MERCEDES_3(2311, 2002),
        MERCEDES_4(2312, 2002),
        PHANTOM(2003, 2003),
        PHANTOM_1(2400, 2003),
        PHANTOM_2(2410, 2003),
        PHANTOM_3(2411, 2003),
        PHANTOM_4(2412, 2003),
        SHADE(2005, 2005),
        SHADE_1(2500, 2005),
        SHADE_2(2510, 2005),
        SHADE_3(2511, 2005),
        SHADE_4(2512, 2005),
        LUMINOUS(2004, 2004),
        LUMINOUS_1(2700, 2004),
        LUMINOUS_2(2710, 2004),
        LUMINOUS_3(2711, 2004),
        LUMINOUS_4(2712, 2004),
        CITIZEN(3000, 3000),
        DEMON(3001, 3001),
        XENON(3002, 3002),
        DEMON_SLAYER_1(3100, 3001),
        DEMON_SLAYER_2(3110, 3001),
        DEMON_SLAYER_3(3111, 3001),
        DEMON_SLAYER_4(3112, 3001),
        DEMON_AVENGER_1(3101, 3001),
        DEMON_AVENGER_2(3120, 3001),
        DEMON_AVENGER_3(3121, 3001),
        DEMON_AVENGER_4(3122, 3001),
        BATTLE_MAGE_1(3200, 3000),
        BATTLE_MAGE_2(3210, 3000),
        BATTLE_MAGE_3(3211, 3000),
        BATTLE_MAGE_4(3212, 3000),
        WILD_HUNTER_1(3300, 3000),
        WILD_HUNTER_2(3310, 3000),
        WILD_HUNTER_3(3311, 3000),
        WILD_HUNTER_4(3312, 3000),
        MECHANIC_1(3500, 3000),
        MECHANIC_2(3510, 3000),
        MECHANIC_3(3511, 3000),
        MECHANIC_4(3512, 3000),
        BLASTER_1(3700, 3000),
        BLASTER_2(3710, 3000),
        BLASTER_3(3711, 3000),
        BLASTER_4(3712, 3000),
        XENON_1(3600, 3002),
        XENON_2(3610, 3002),
        XENON_3(3611, 3002),
        XENON_4(3612, 3002),
        HAYATO(4001, 4001),
        KANNA(4002, 4002),
        HAYATO_1(4100, 4001),
        HAYATO_2(4110, 4001),
        HAYATO_3(4111, 4001),
        HAYATO_4(4112, 4001),
        KANNA_1(4200, 4002),
        KANNA_2(4210, 4002),
        KANNA_3(4211, 4002),
        KANNA_4(4212, 4002),
        NAMELESS_WARDEN(5000, 5000),
        MIHILE_1(5100, 5000),
        MIHILE_2(5110, 5000),
        MIHILE_3(5111, 5000),
        MIHILE_4(5112, 5000),
        KAISER(6000, 6000),
        ANGELIC_BUSTER(6001, 6001),
        CADENA(6002, 6002),
        KAIN(6003, 6003),
        KAISER_1(6100, 6000),
        KAISER_2(6110, 6000),
        KAISER_3(6111, 6000),
        KAISER_4(6112, 6000),
        KAIN_1(6300, 6003),
        KAIN_2(6310, 6003),
        KAIN_3(6311, 6003),
        KAIN_4(6312, 6003),
        CADENA_1(6400, 6002),
        CADENA_2(6410, 6002),
        CADENA_3(6411, 6002),
        CADENA_4(6412, 6002),
        ANGELIC_BUSTER_1(6500, 6001),
        ANGELIC_BUSTER_2(6510, 6001),
        ANGELIC_BUSTER_3(6511, 6001),
        ANGELIC_BUSTER_4(6512, 6001),
        ADDITIONAL_SKILLS(9000, 0),
        ZERO(10000, 10000),
        ZERO_1(10100, 10000),
        ZERO_2(10110, 10000),
        ZERO_3(10111, 10000),
        ZERO_4(10112, 10000),
        BEAST_TAMER(11000, 11000),
        BEAST_TAMER_1(11200, 11000),
        BEAST_TAMER_2(11210, 11000),
        BEAST_TAMER_3(11211, 11000),
        BEAST_TAMER_4(11212, 11000),
        PINK_BEAN_0(13000, 13000),
        PINK_BEAN_1(13100, 13000),
        YETI_0(13001, 13001),
        YETI(13500, 13001),
        KINESIS_0(14000, 14000),
        KINESIS_1(14200, 14000),
        KINESIS_2(14210, 14000),
        KINESIS_3(14211, 14000),
        KINESIS_4(14212, 14000),
        ILLIUM(15000, 15000),
        ARK(15001, 15001),
        ADELE(15002, 15002),
        ADELE_1(15100, 15002),
        ADELE_2(15110, 15002),
        ADELE_3(15111, 15002),
        ADELE_4(15112, 15002),
        ILLIUM_1(15200, 15000),
        ILLIUM_2(15210, 15000),
        ILLIUM_3(15211, 15000),
        ILLIUM_4(15212, 15000),
        ARK_1(15500, 15001),
        ARK_2(15510, 15001),
        ARK_3(15511, 15001),
        ARK_4(15512, 15001),
        LARA(16001, 16001),
        LARA_1(16200, 16001),
        LARA_2(16210, 16001),
        LARA_3(16211, 16001),
        LARA_4(16212, 16001),
        HO_YOUNG(16000, 16000),
        HO_YOUNG_1(16400, 16000),
        HO_YOUNG_2(16410, 16000),
        HO_YOUNG_3(16411, 16000),
        HO_YOUNG_4(16412, 16000),
        KHALI(15003, 15003),
        KHALI_1(15400, 15003),
        KHALI_2(15410, 15003),
        KHALI_3(15411, 15003),
        KHALI_4(15412, 15003),
        REN(16002, 16002),
        REN_1(16100, 16002),
        REN_2(16110, 16002),
        REN_3(16111, 16002),
        REN_4(16112, 16002),
        MO_XUAN(17000, 17000),
        MO_XUAN_1(17500, 17000),
        MO_XUAN_2(17510, 17000),
        MO_XUAN_3(17511, 17000),
        MO_XUAN_4(17512, 17000),
        LYNN(17001, 17001),
        LYNN_1(17200, 17001),
        LYNN_2(17210, 17001),
        LYNN_3(17211, 17001),
        LYNN_4(17212, 17001),
        SIA_ASTELLE(18000, 18000),
        SIA_ASTELLE_1(18200, 18000),
        SIA_ASTELLE_2(18210, 18000),
        SIA_ASTELLE_3(18211, 18000),
        SIA_ASTELLE_4(18212, 18000),
        EREL_LIGHT(18001, 18001),
        EREL_LIGHT_1(18100, 18001),
        EREL_LIGHT_2(18110, 18001),
        EREL_LIGHT_3(18111, 18001),
        EREL_LIGHT_4(18112, 18001),
        LETHE(19000, 19000),
        LETHE_1(19200, 19000),
        LETHE_2(19210, 19000),
        LETHE_3(19211, 19000),
        LETHE_4(19212, 19000),
        EMPTY_0(30000, 0),
        V_SKILLS_COMMON(40000, 0),
        V_SKILLS_WARRIOR(40001, 0),
        V_SKILLS_MAGE(40002, 0),
        V_SKILLS_ARCHER(40003, 0),
        V_SKILLS_THIEF(40004, 0),
        V_SKILLS_PIRATE(40005, 0),
        PINK_BEAN_EMPTY_0(800000, 13000),
        PINK_BEAN_EMPTY_1(800001, 13000),
        PINK_BEAN_EMPTY_2(800002, 13000),
        PINK_BEAN_EMPTY_3(800003, 13000),
        PINK_BEAN_EMPTY_4(800004, 13000),
        PINK_BEAN_EMPTY_5(800010, 13000),
        PINK_BEAN_EMPTY_6(800011, 13000),
        PINK_BEAN_EMPTY_7(800012, 13000),
        PINK_BEAN_EMPTY_8(800013, 13000),
        PINK_BEAN_EMPTY_9(800014, 13000),
        PINK_BEAN_EMPTY_10(800015, 13000),
        PINK_BEAN_EMPTY_11(800016, 13000),
        PINK_BEAN_EMPTY_12(800017, 13000),
        PINK_BEAN_EMPTY_13(800018, 13000),
        PINK_BEAN_EMPTY_14(800019, 13000),
        PINK_BEAN_EMPTY_15(800022, 13000);

        private val jobId: Int = jobId
        private val beginnerJobId: Short = beginnerJobId.toShort()

        fun getJobId(): Int = jobId

        fun getBeginnerJobId(): Short = beginnerJobId

        fun toPrettyString(): String {
            val lowerCases = toString().replace("_", "").lowercase(Locale.ROOT)
            return Arrays.stream(lowerCases.split(" ").toTypedArray())
                .map { word -> word.substring(0, 1).uppercase() + word.substring(1).lowercase() }
                .collect(Collectors.joining(" "))
        }

        fun getUsingWeapons(): Set<WeaponType> = when (this) {
            BEGINNER, WARRIOR, NOBLESSE, LEGEND, CITIZEN -> setOf(WeaponType.OneHandedSword, WeaponType.OneHandedAxe, WeaponType.OneHandedMace, WeaponType.TwoHandedSword, WeaponType.TwoHandedAxe, WeaponType.TwoHandedMace)
            FIGHTER, CRUSADER, HERO -> setOf(WeaponType.OneHandedSword, WeaponType.OneHandedAxe, WeaponType.TwoHandedSword, WeaponType.TwoHandedAxe)
            PAGE, WHITE_KNIGHT, PALADIN -> setOf(WeaponType.OneHandedSword, WeaponType.OneHandedMace, WeaponType.TwoHandedSword, WeaponType.TwoHandedMace)
            SPEARMAN, DRAGON_KNIGHT, DARK_KNIGHT -> setOf(WeaponType.Spear, WeaponType.Polearm)
            MAGICIAN, FP_WIZARD, FP_MAGE, FP_ARCHMAGE, IL_WIZARD, IL_MAGE, IL_ARCHMAGE, CLERIC, PRIEST, BISHOP, EVAN_NOOB, EVAN_1, EVAN_2, EVAN_3, EVAN_4, EVAN_1_OLD, EVAN_2_OLD, BLAZE_WIZARD_1, BLAZE_WIZARD_2, BLAZE_WIZARD_3, BLAZE_WIZARD_4 -> setOf(WeaponType.Wand, WeaponType.Staff)
            BOWMAN, HUNTER, RANGER, BOWMASTER, WIND_ARCHER_1, WIND_ARCHER_2, WIND_ARCHER_3, WIND_ARCHER_4 -> setOf(WeaponType.Bow)
            CROSSBOWMAN, SNIPER, MARKSMAN, WILD_HUNTER_1, WILD_HUNTER_2, WILD_HUNTER_3, WILD_HUNTER_4 -> setOf(WeaponType.Crossbow)
            THIEF -> setOf(WeaponType.Dagger, WeaponType.Claw)
            ASSASSIN, HERMIT, NIGHT_LORD, NIGHT_WALKER_1, NIGHT_WALKER_2, NIGHT_WALKER_3, NIGHT_WALKER_4 -> setOf(WeaponType.Claw)
            BANDIT, CHIEF_BANDIT, SHADOWER, BLADE_RECRUIT, BLADE_ACOLYTE, BLADE_SPECIALIST, BLADE_LORD, BLADE_MASTER -> setOf(WeaponType.Dagger)
            PIRATE -> setOf(WeaponType.Knuckle, WeaponType.Gun)
            // Yeti Power: Knuckle and Hand Cannon mastery
            YETI_0, YETI -> setOf(WeaponType.Knuckle, WeaponType.HandCannon)
            BRAWLER, MARAUDER, BUCCANEER, SHADE, SHADE_1, SHADE_2, SHADE_3, SHADE_4, THUNDER_BREAKER_1, THUNDER_BREAKER_2, THUNDER_BREAKER_3, THUNDER_BREAKER_4 -> setOf(WeaponType.Knuckle)
            GUNSLINGER, OUTLAW, CORSAIR, JETT_1, JETT_2, JETT_3, JETT_4, MECHANIC_1, MECHANIC_2, MECHANIC_3, MECHANIC_4 -> setOf(WeaponType.Gun)
            PIRATE_CANNONEER, CANNONEER, CANNON_BLASTER, CANNON_MASTER -> setOf(WeaponType.HandCannon)
            DAWN_WARRIOR_1, DAWN_WARRIOR_2, DAWN_WARRIOR_3, DAWN_WARRIOR_4, KAISER, KAISER_1, KAISER_2, KAISER_3, KAISER_4 -> setOf(WeaponType.TwoHandedSword)
            ARAN_1, ARAN_2, ARAN_3, ARAN_4 -> setOf(WeaponType.Polearm)
            MERCEDES, MERCEDES_1, MERCEDES_2, MERCEDES_3, MERCEDES_4 -> setOf(WeaponType.DualBowgun)
            PHANTOM, PHANTOM_1, PHANTOM_2, PHANTOM_3, PHANTOM_4 -> setOf(WeaponType.Cane)
            LUMINOUS, LUMINOUS_1, LUMINOUS_2, LUMINOUS_3, LUMINOUS_4 -> setOf(WeaponType.ShiningRod)
            DEMON -> setOf(WeaponType.OneHandedAxe, WeaponType.OneHandedMace, WeaponType.Desperado)
            DEMON_SLAYER_1, DEMON_SLAYER_2, DEMON_SLAYER_3, DEMON_SLAYER_4 -> setOf(WeaponType.OneHandedAxe, WeaponType.OneHandedMace)
            DEMON_AVENGER_1, DEMON_AVENGER_2, DEMON_AVENGER_3, DEMON_AVENGER_4 -> setOf(WeaponType.Desperado)
            BATTLE_MAGE_1, BATTLE_MAGE_2, BATTLE_MAGE_3, BATTLE_MAGE_4 -> setOf(WeaponType.Staff)
            BLASTER_1, BLASTER_2, BLASTER_3, BLASTER_4 -> setOf(WeaponType.ArmCannon)
            XENON, XENON_1, XENON_2, XENON_3, XENON_4 -> setOf(WeaponType.ChainSword)
            HAYATO, HAYATO_1, HAYATO_2, HAYATO_3, HAYATO_4 -> setOf(WeaponType.Katana)
            KANNA, KANNA_1, KANNA_2, KANNA_3, KANNA_4 -> setOf(WeaponType.Fan)
            NAMELESS_WARDEN, MIHILE_1, MIHILE_2, MIHILE_3, MIHILE_4 -> setOf(WeaponType.OneHandedSword)
            ANGELIC_BUSTER, ANGELIC_BUSTER_1, ANGELIC_BUSTER_2, ANGELIC_BUSTER_3, ANGELIC_BUSTER_4 -> setOf(WeaponType.SoulShooter)
            ZERO, ZERO_1, ZERO_2, ZERO_3, ZERO_4 -> setOf(WeaponType.LongSword, WeaponType.BigSword)
            BEAST_TAMER, BEAST_TAMER_1, BEAST_TAMER_2, BEAST_TAMER_3, BEAST_TAMER_4 -> setOf(WeaponType.Scepter)
            KINESIS_0, KINESIS_1, KINESIS_2, KINESIS_3, KINESIS_4 -> setOf(WeaponType.PsyLimiter)
            PATHFINDER_1, PATHFINDER_2, PATHFINDER_3, PATHFINDER_4 -> setOf(WeaponType.AncientBow)
            HO_YOUNG, HO_YOUNG_1, HO_YOUNG_2, HO_YOUNG_3, HO_YOUNG_4 -> setOf(WeaponType.RitualFan)
            ADELE, ADELE_1, ADELE_2, ADELE_3, ADELE_4 -> setOf(WeaponType.Bladecaster)
            KAIN, KAIN_1, KAIN_2, KAIN_3, KAIN_4 -> setOf(WeaponType.Whispershot)
            else -> setOf()
        }

        companion object {
            @JvmStatic
            fun getJobsByName(name: String): List<String> {
                val lower = name.replace(" ".toRegex(), "_").lowercase()

                val list = ArrayList<String>()
                for (job in values()) {
                    if (job.toString().lowercase().contains(lower)) {
                        list.add(job.toString() + ": " + job.getJobId())
                    }
                }

                return list
            }

            @JvmStatic
            fun getJobById(id: Int): JobEnum? = values().firstOrNull { j -> j.getJobId() == id }
        }
    }

    enum class LoginJob(jobType: Int, flag: JobFlag, beginJob: JobEnum) {
        RESISTANCE(0, JobFlag.ENABLED, JobEnum.CITIZEN),
        EXPLORER(1, JobFlag.ENABLED, JobEnum.BEGINNER),
        CYGNUS(2, JobFlag.ENABLED, JobEnum.NOBLESSE),
        ARAN(3, JobFlag.ENABLED, JobEnum.LEGEND),
        EVAN(4, JobFlag.ENABLED, JobEnum.EVAN_NOOB),
        MERCEDES(5, JobFlag.ENABLED, JobEnum.MERCEDES),
        DEMON(6, JobFlag.ENABLED, JobEnum.DEMON),
        PHANTOM(7, JobFlag.ENABLED, JobEnum.PHANTOM),
        DUAL_BLADE(8, JobFlag.ENABLED, JobEnum.BEGINNER),
        MIHILE(9, JobFlag.ENABLED, JobEnum.NAMELESS_WARDEN),
        LUMINOUS(10, JobFlag.ENABLED, JobEnum.LUMINOUS),
        KAISER(11, JobFlag.ENABLED, JobEnum.KAISER),
        ANGELIC(12, JobFlag.ENABLED, JobEnum.ANGELIC_BUSTER),
        CANNONER(13, JobFlag.ENABLED, JobEnum.BEGINNER),
        XENON(14, JobFlag.ENABLED, JobEnum.XENON),
        ZERO(15, JobFlag.ENABLED, JobEnum.ZERO),
        SHADE(16, JobFlag.ENABLED, JobEnum.SHADE),
        PINK_BEAN(17, JobFlag.ENABLED, JobEnum.PINK_BEAN_1), // its skills are all job 13100's
        KINESIS(18, JobFlag.ENABLED, JobEnum.KINESIS_0),
        CADENA(19, JobFlag.ENABLED, JobEnum.CADENA),
        ILLIUM(20, JobFlag.ENABLED, JobEnum.ILLIUM),
        ARK(21, JobFlag.ENABLED, JobEnum.ARK),
        PATHFINDER(22, JobFlag.ENABLED, JobEnum.PATHFINDER_1),
        HO_YOUNG(23, JobFlag.ENABLED, JobEnum.HO_YOUNG),
        ADELE(24, JobFlag.ENABLED, JobEnum.ADELE),
        KAIN(25, JobFlag.ENABLED, JobEnum.KAIN),
        // v265 order and count (the client reads one entry per race it knows); races we have no job for are off
        YETI(26, JobFlag.ENABLED, JobEnum.YETI), // the client's race 26 starts at job 13500
        LARA(27, JobFlag.ENABLED, JobEnum.LARA),
        KHALI(28, JobFlag.ENABLED, JobEnum.KHALI),
        JETT(29, JobFlag.DISABLED, JobEnum.BEGINNER), // no longer creatable
        REN(30, JobFlag.ENABLED, JobEnum.REN),
        MO_XUAN(1000, JobFlag.ENABLED, JobEnum.MO_XUAN),
        HAYATO(1001, JobFlag.ENABLED, JobEnum.HAYATO),
        KANNA(1002, JobFlag.ENABLED, JobEnum.KANNA),
        // GMS v271 create packets: 1003 Lynn, 1004 Sia Astelle, 1005 Erel Light (Beast Tamer has no race any more)
        LYNN(1003, JobFlag.ENABLED, JobEnum.LYNN),
        SIA(1004, JobFlag.ENABLED, JobEnum.SIA_ASTELLE),
        EREL_LIGHT(1005, JobFlag.ENABLED, JobEnum.EREL_LIGHT),
        LETHE(32, JobFlag.ENABLED, JobEnum.LETHE);
        private val jobType: Int = jobType
        private val flag: Int = flag.getFlag()
        private val beginJob: JobEnum = beginJob

        fun getJobType(): Int = jobType

        fun getFlag(): Int = flag

        fun getBeginJob(): JobEnum = beginJob

        /** @return the sub job the creation screen makes this class with */
        fun getCreationSubJob(): Short =
            if (this == DUAL_BLADE) DUAL_BLADE_SUB_JOB else if (this == CANNONER) CANNONEER_SUB_JOB else 0

        enum class JobFlag(private val flag: Int) {
            DISABLED(0),
            ENABLED(1);

            fun getFlag(): Int = flag
        }

        companion object {
            /** The old name of the race-26 slot: the bot class lists leave it out, so bots don't play Yeti */
            @JvmField
            val LARA_PREEVENT = YETI

            /** Dual Blade and Cannoneer are both made as job 0; the sub job tells them apart. */
            const val DUAL_BLADE_SUB_JOB: Short = 1
            const val CANNONEER_SUB_JOB: Short = 2

            @JvmStatic
            fun getLoginJobById(id: Int): LoginJob? =
                LoginJob.values().firstOrNull { j -> j.getJobType() == id }
        }
    }
}
