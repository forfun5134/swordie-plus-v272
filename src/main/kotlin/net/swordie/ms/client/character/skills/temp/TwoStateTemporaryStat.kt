package net.swordie.ms.client.character.skills.temp

/** A temporary stat that is either on or off, so it carries no value. */
class TwoStateTemporaryStat(dynamicTermSet: Boolean) : TemporaryStatBase(dynamicTermSet) {

    override fun getMaxValue(): Int = 0

    override fun isActive(): Boolean = getNOption() != 0
}
