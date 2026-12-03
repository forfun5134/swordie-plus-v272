package net.swordie.ms.loaders.containerclasses

/**
 * Created on 07/05/2021.
 *
 * @author Asura
 */
class StolenSkillInfo(skillId: Int, tabPos: Int, impeccableSkillId: Int) {
    private var skillId: Int = skillId
    private var tabPos: Int = tabPos
    private var impeccableSkillId: Int = impeccableSkillId

    fun getSkillId(): Int = skillId

    fun setSkillId(skillId: Int) {
        this.skillId = skillId
    }

    fun getTabPos(): Int = tabPos

    fun setTabPos(tabPos: Int) {
        this.tabPos = tabPos
    }

    fun getImpeccableSkillId(): Int = impeccableSkillId

    fun setImpeccableSkillId(impeccableSkillId: Int) {
        this.impeccableSkillId = impeccableSkillId
    }
}
