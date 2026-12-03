package net.swordie.ms.client.character.items

class ItemSkill(skill: Int, slv: Int) {

    private var skill: Int = skill
    private var slv: Int = slv

    fun getSlv(): Int = slv

    fun setSlv(slv: Int) {
        this.slv = slv
    }

    fun getSkill(): Int = skill

    fun setSkill(skill: Int) {
        this.skill = skill
    }
}
