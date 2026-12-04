package net.swordie.ms.client.character.skills.temp

import net.swordie.ms.enums.BaseStat

/** The stats a dice roll can raise, in the order the client's dice window names them. */
enum class DiceStat {
    MHPR,
    MMPR,
    CR,
    CR_MIN,
    CR_MAX,
    EVAR,
    AR,
    ER,
    PDDR,
    MDDR,
    PDR,
    MDR,
    PIDR,
    PDAMR,
    MDAMR,
    PADR,
    MADR,
    EXP,
    IED,
    ASRR,
    TERR,
    MESO,
    UNK;

    companion object {
        /**
         * @return the base stat this roll adds to, or null for the ones that add nothing (AR, ER, the damage rates
         *         without a base stat, UNK)
         *
         * CR_MIN and CR_MAX both land on crDmg: the client shows one critical damage figure.
         */
        @JvmStatic
        fun getBaseStatByDiceStat(diceStat: DiceStat?): BaseStat? = when (diceStat) {
            MHPR -> BaseStat.mhpR
            MMPR -> BaseStat.mmpR
            CR -> BaseStat.cr
            CR_MIN -> BaseStat.crDmg
            CR_MAX -> BaseStat.crDmg
            EVAR -> BaseStat.evaR
            PDDR -> BaseStat.pddR
            MDDR -> BaseStat.mddR
            PIDR -> BaseStat.damR
            PADR -> BaseStat.padR
            MADR -> BaseStat.madR
            EXP -> BaseStat.expR
            IED -> BaseStat.ied
            ASRR -> BaseStat.asr
            TERR -> BaseStat.ter
            MESO -> BaseStat.mesoR
            else -> null
        }

        /** @return the stat at this ordinal, or null when there is none */
        @JvmStatic
        fun getByOrdinal(`val`: Int): DiceStat? = entries.firstOrNull { it.ordinal == `val` }
    }
}
