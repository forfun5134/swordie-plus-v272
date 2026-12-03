package net.swordie.ms.client.character.info

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.enums.ExpIncreaseInfoFlags.*

/**
 * Created on 1/25/2018.
 *
 * The EXP a character just gained and where it came from. [encode] writes a mask first and then only the fields that
 * mask names, so a zero bonus costs nothing on the wire.
 */
class ExpIncreaseInfo {

    @JvmField
    var isLastHit: Boolean = false

    @JvmField
    var incEXP: Long = 0L

    @JvmField
    var onQuest: Boolean = false

    @JvmField
    var selectedMobBonusExp: Int = 0

    @JvmField
    var partyBonusPercentage: Int = 0

    @JvmField
    var questBonusRate: Int = 0

    @JvmField
    var questBonusRemainCount: Int = 0

    @JvmField
    var weddingBonusExp: Int = 0

    @JvmField
    var partyBonusExp: Int = 0

    @JvmField
    var itemBonusExp: Int = 0

    @JvmField
    var premiumIPBonusExp: Int = 0

    @JvmField
    var rainbowWeekEventBonusExp: Int = 0

    @JvmField
    var boomupEventBonusExp: Int = 0

    @JvmField
    var plusExpBuffBonusExp: Int = 0

    @JvmField
    var psdBonusExpRate: Int = 0

    @JvmField
    var indieBonusExp: Int = 0

    @JvmField
    var relaxBonusExp: Int = 0

    @JvmField
    var installItemBonusExp: Int = 0

    @JvmField
    var aswanWinnerBonusExp: Int = 0

    @JvmField
    var expByIncExpR: Int = 0

    @JvmField
    var valuePackBonusExp: Int = 0

    @JvmField
    var expByIncPQExpR: Int = 0

    @JvmField
    var baseAddExp: Int = 0

    @JvmField
    var bloodAllianceBonusExp: Int = 0

    @JvmField
    var freezeHotEventBonusExp: Int = 0

    @JvmField
    var restFieldBonusExp: Int = 0

    @JvmField
    var restFieldExpRate: Int = 0

    @JvmField
    var userHPRateBonusExp: Int = 0

    @JvmField
    var fieldValueBonusExp: Int = 0

    @JvmField
    var mobKillBonusExp: Int = 0

    @JvmField
    var liveEventBonusExp: Int = 0

    /** The bits of every bonus that is actually set. */
    fun getMask(): Long {
        var mask = 0L
        if (selectedMobBonusExp > 0) {
            mask = mask or SelectedMobBonusExp.getVal()
        }
        if (partyBonusPercentage > 0) {
            mask = mask or PartyBonusPercentage.getVal()
        }
        if (weddingBonusExp > 0) {
            mask = mask or WeddingBonusExp.getVal()
        }
        if (partyBonusExp > 0) {
            mask = mask or PartyBonusExp.getVal()
        }
        if (itemBonusExp > 0) {
            mask = mask or ItemBonusExp.getVal()
        }
        if (premiumIPBonusExp > 0) {
            mask = mask or PremiumIPBonusExp.getVal()
        }
        if (rainbowWeekEventBonusExp > 0) {
            mask = mask or RainbowWeekEventBonusExp.getVal()
        }
        if (boomupEventBonusExp > 0) {
            mask = mask or BoomUpEventBonusExp.getVal()
        }
        if (plusExpBuffBonusExp > 0) {
            mask = mask or PlusExpBuffBonusExp.getVal()
        }
        if (psdBonusExpRate > 0) {
            mask = mask or PsdBonusExpRate.getVal()
        }
        if (indieBonusExp > 0) {
            mask = mask or IndieBonusExp.getVal()
        }
        if (relaxBonusExp > 0) {
            mask = mask or RelaxBonusExp.getVal()
        }
        if (installItemBonusExp > 0) {
            mask = mask or InstallItemBonusExp.getVal()
        }
        if (aswanWinnerBonusExp > 0) {
            mask = mask or AswanWinnerBonusExp.getVal()
        }
        if (expByIncExpR > 0) {
            mask = mask or ExpByIncExpR.getVal()
        }
        if (valuePackBonusExp > 0) {
            mask = mask or ValuePackBonusExp.getVal()
        }
        if (expByIncPQExpR > 0) {
            mask = mask or ExpByIncPQExpR.getVal()
        }
        if (baseAddExp > 0) {
            mask = mask or BaseAddExp.getVal()
        }
        if (bloodAllianceBonusExp > 0) {
            mask = mask or BloodAllianceBonusExp.getVal()
        }
        if (freezeHotEventBonusExp > 0) {
            mask = mask or FreezeHotEventBonusExp.getVal()
        }
        if (restFieldBonusExp > 0 || restFieldExpRate > 0) {
            mask = mask or RestField.getVal()
        }
        if (userHPRateBonusExp > 0) {
            mask = mask or UserHPRateBonusExp.getVal()
        }
        if (fieldValueBonusExp > 0) {
            mask = mask or FieldValueBonusExp.getVal()
        }
        if (mobKillBonusExp > 0) {
            mask = mask or MobKillBonusExp.getVal()
        }
        if (liveEventBonusExp > 0) {
            mask = mask or LiveEventBonusExp.getVal()
        }
        return mask
    }

    fun encode(outPacket: OutPacket) {
        outPacket.encodeByte(isLastHit)
        outPacket.encodeLong(incEXP)
        outPacket.encodeByte(onQuest)
        outPacket.encodeInt(0) // disease type: a long (exp lost) follows when set

        // bits above LiveEventBonusExp mean other things in v265
        val mask = getMask() and ((LiveEventBonusExp.getVal() shl 1) - 1) and ValuePackBonusExp.getVal().inv()
        outPacket.encodeLong(mask)
        if ((mask and SelectedMobBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(selectedMobBonusExp.toLong())
        }
        if ((mask and PartyBonusPercentage.getVal()) != 0L) {
            outPacket.encodeByte(partyBonusPercentage)
        }
        if (onQuest) {
            outPacket.encodeByte(questBonusRate)
        }
        if (onQuest && questBonusRate > 0) {
            outPacket.encodeByte(questBonusRemainCount)
        }
        if ((mask and WeddingBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(weddingBonusExp.toLong())
        }
        if ((mask and PartyBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(partyBonusExp.toLong())
        }
        if ((mask and ItemBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(itemBonusExp.toLong())
        }
        if ((mask and PremiumIPBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(premiumIPBonusExp.toLong())
        }
        if ((mask and RainbowWeekEventBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(rainbowWeekEventBonusExp.toLong())
        }
        if ((mask and BoomUpEventBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(boomupEventBonusExp.toLong())
        }
        if ((mask and PlusExpBuffBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(plusExpBuffBonusExp.toLong())
        }
        if ((mask and PsdBonusExpRate.getVal()) != 0L) {
            outPacket.encodeLong(psdBonusExpRate.toLong())
        }
        if ((mask and IndieBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(indieBonusExp.toLong())
        }
        if ((mask and RelaxBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(relaxBonusExp.toLong())
        }
        if ((mask and InstallItemBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(installItemBonusExp.toLong())
        }
        if ((mask and ExpByIncExpR.getVal()) != 0L) {
            outPacket.encodeLong(expByIncExpR.toLong())
        }
        if ((mask and ExpByIncPQExpR.getVal()) != 0L) {
            outPacket.encodeLong(expByIncPQExpR.toLong())
        }
        if ((mask and BaseAddExp.getVal()) != 0L) {
            outPacket.encodeLong(baseAddExp.toLong())
        }
        if ((mask and BloodAllianceBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(bloodAllianceBonusExp.toLong())
        }
        if ((mask and FreezeHotEventBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(freezeHotEventBonusExp.toLong())
        }
        if ((mask and RestField.getVal()) != 0L) {
            outPacket.encodeLong(restFieldBonusExp.toLong())
            outPacket.encodeInt(restFieldExpRate)
        }
        if ((mask and UserHPRateBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(userHPRateBonusExp.toLong())
        }
        if ((mask and FieldValueBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(fieldValueBonusExp.toLong())
        }
        if ((mask and MobKillBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(mobKillBonusExp.toLong())
        }
        if ((mask and LiveEventBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(liveEventBonusExp.toLong())
        }
        if ((mask and AswanWinnerBonusExp.getVal()) != 0L) {
            outPacket.encodeLong(aswanWinnerBonusExp.toLong())
            outPacket.encodeInt(0)
        }
        outPacket.encodeInt(0); // size
    }
}
