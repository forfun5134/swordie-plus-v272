package net.swordie.ms.client.guild

/** The bits a guild rank's permission mask is made of. */
enum class GuildPermission(private val v: Int) {
    Invite(0x1),
    EditGreeting(0x2),
    SetMemberGrade(0x4),
    EditMark(0x8),
    Kick(0x10),
    ManageBBS(0x20),
    Accept(0x40),

    ManageSkills(0x100),
    UseSkills(0x400),
    ManageAdmission(0x4000);

    fun getVal(): Int = v

    companion object {
        @JvmField
        val OFFICER_DEFAULT: Int = 0x67F

        @JvmField
        val MEMBER_DEFAULT: Int = UseSkills.getVal()
    }
}
