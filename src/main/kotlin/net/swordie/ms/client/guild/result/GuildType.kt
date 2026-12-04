package net.swordie.ms.client.guild.result

/**
 * GUILD_RESULT types (int). Values with a layout note are read by the client's GUILD_RESULT handler as written in
 * GuildResult; the rest are plain message cases placed by the old type order. A type the client has no case for
 * shows its generic guild error, so unsure errors use Res_Failed.
 */
enum class GuildType(private val value: Int) {
        Res_InputGuildName(0),
        Res_LoadGuild_Done(1),
        Res_FindGuild_Done(3),
        Res_CheckGuildName_Available(4),
        Res_CheckGuildName_AlreadyUsed(5),
        Res_Failed(6),
        Res_CreateNewGuild_Done(7),
        Res_JoinGuild_DoneSelf(13),
        Res_JoinGuild_Done(14),
        Res_JoinGuild_AlreadyJoined(15),
        Res_JoinGuild_AlreadyFull(17),
        Res_JoinGuild_LimitRequest(18),
        Res_JoinGuild_NotAcceptRequest(19),
        Res_JoinGuild_UnknownUser(20),
        Res_JoinGuild_Unknown(22),
        Res_JoinRequest_Done(24),
        Res_JoinRequest_AlreadyFull(28),
        Res_JoinRequest_LimitTime(29),
        Res_JoinRequest_AlreadyMade(30),
        Res_JoinRequest_Unknown(31),
        Res_JoinCancelRequest_Done(32),
        Res_WithdrawGuild_Done(33),
        Res_WithdrawGuild_Done2(34),
        Res_WithdrawGuild_NotJoined(35),
        Res_WithdrawGuild_Unknown(36),
        Res_KickGuild_Done(37),
        Res_KickGuild_NotJoined(38),
        Res_KickGuild_Unknown(39),
        Res_RemoveGuild_Done(40),
        Res_RemoveGuild_Unknown(42),
        Res_RemoveRequestGuild_Done(43),
        Res_InviteGuild_BlockedUser(44),
        Res_InviteGuild_BlockedRequests(45),
        Res_InviteGuild_Rejected(46),
        Res_InviteGuild_DoneUser(47),
        Res_InviteGuild_Done(48),
        Res_InviteGuild_Unknown(49),
        Res_InviteGuild_NotExist(50),
        Res_InviteGuild_NoGuild(51),
        Res_InviteGuild_AlreadyInGuild(52),
        Res_InviteGuild_LimitMembers(53),
        Res_AdminCannotCreate(54),
        Res_IncMaxMemberNum_Done(56),
        Res_IncMaxMemberNum_Unknown(57),
        Res_ChangeMemberName(58),
        Res_ChangeRequestUserName(59),
        Res_ChangeLevelOrJob(60),
        Res_NotifyLoginOrLogout(61),
        Res_SetEveryoneMemberGrade_Done(63),
        Res_SetGradeNameAndPermission_Done(68),
        Res_SetGradeNameAndPermission_Unknown(69),
        Res_AddGrade_Done(70),
        Res_AddGrade_Unknown(71),
        Res_DeleteGrade_Done(72),
        Res_DeleteGrade_Unknown(73),
        Res_SetMemberGrade_Done(74),
        Res_SetMemberGrade_Unknown(75),
        Res_SetMemberCommitment_Done(76),
        Res_SetMark_Done(78),
        Res_SetMark_Unknown(79),
        Res_SetCustomMark_Unknown(87),
        Res_SetNotice_Done(88),
        Res_SetNotice_Unkown(89),
        Res_SetAdmission_Done(90),
        Res_SetAdmission_Unknown(91),
        Res_Advertise_Unknown(93),
        Res_Advertise_NotEnoughGP(94),
        Res_IncPoint_Done(98),
        Res_SetGGP_Done(100),
        Res_ResetSkill_Done(105),
        Res_SetSkill_Done(106),
        Res_SetSkill_LevelSet_Unknown(107),
        Res_SetSkill_ResetBattleSkill_Done(108),
        Res_SetSkill_ResetBattleSkill_Unknown(6),
        Res_SetSkill_ResetBattleSkill_NotEnoughGP(111),
        Res_SetSkill_ResetBattleSkill_Unknown1(112),
        Res_UseSkill_Success(115),
        Res_ContentToken(104),
        Res_UseSkill_Err(116),
        Res_ChangeMaster_Done(118),
        Res_ChangeMaster_Unknown(133),
        Res_BlockedBehaviorCreate(121),
        Res_BlockedBehaviorJoin(122),
        Res_BattleSkillOpen(128),
        Res_SetMemberCheckIn(126),
        Res_CheckInRewards(129),
        Res_CheckIn_Failed(130),
        Res_CustomMark(136),
        Res_Rank_Refresh(6),
        Res_Alliance_Created(138),
        Res_Alliance_Withdraw(139),
        Res_Alliance_Joined(141),
        Res_Alliance_InviteBlocked(143),
        Res_Alliance_AlreadyInvited(144),
        Res_Alliance_InviteRejected(145),
        Res_Alliance_ChangeMaster(146),
        Res_Alliance_SetGradeName(147),
        Res_Alliance_SetGrade(148),
        Res_Alliance_Capacity(150),
        Res_Alliance_Destroy(151),
        Res_Alliance_SetNotice(152),
        Res_Alliance_Rename(168);

    fun getVal(): Int = value

    companion object {

        /** v271 53 in v272: no client case, the generic guild error. */
        private const val V272_NO_CASE: Int = 76
        private const val V272_JOINED: Int = 36

        /**
         * v272 123 (v271 100, v265 SetAdmission_Done): the join settings changed (see GuildResult.joinSettingsDone). The
         * client's switch goes through a byte table (0x1460aeaec): 123 reaches case label 0x48, while 72 reaches label
         * 0x28, "'%s' is taking care of another invitation."
         */
        const val V272_JOIN_SETTINGS_DONE: Int = 123

        /** The v271 number of a v265 type (client 0x145b260b0, cases aligned by reads and StringPool ids with v265
         * 0x14551f110): 0-39 same, 40-48 +4, 49-54 by message, 56-63 +4, 64-104 +10, 106-109 +10/+11, 111-120 +12,
         * 121-164 +13, the rename block 168+ at 249+. v265 105 (skill reset) has no case: the reset sends v271 118
         * (the guild's skill list) instead.
         */
        @JvmStatic
        fun v271(v: Int): Int {
            if (v <= 39) return v
            if (v <= 48) return v + 4
            when (v) {
                49, 53 -> return 53 // no v271 case: the client's generic error
                50 -> return 54
                51 -> return 55
                52 -> return 56
                54 -> return 57
                55 -> return 59
                105 -> return 118
                106 -> return 116
                107 -> return 117
                108 -> return 119
                109 -> return 120
                110 -> return 121
            }
            if (v <= 63) return v + 4
            if (v <= 104) return v + 10
            if (v <= 120) return v + 12
            if (v <= 167) return v + 13
            return v + 81
        }

        /**
         * The v272 number of a v271 number (client 0x1460a8fa0 against 271.5 0x145b260c0, all 253 cases paired by reads,
         * messages and callees; GMS v272 packets confirm 1, 3, 14, 16, 17, 36, 87, 88, 109, 128, 131, 156, 158, 160 and 165):
         * 0-3 same, 4-13 +1, 14 at 36, 15 and 26-31 same, 17-19 -1, 24 at 25, 33-104 +23, 108-110 +20, 114-141 +17, 143-248 +16, 249-252 +19. v271 105-107,
         * 111-113 (guild quest queue) and 142 (check-in reward steps) have no v272 case, and the join block 16, 20-23, 25
         * and 32 was rebuilt (v272 19-24 and 32-55) and is not paired yet: those get the client's generic error.
         */
        @JvmStatic
        fun v272(v271: Int): Int {
            if (v271 <= 3) return v271
            if (v271 <= 13) return v271 + 1
            if (v271 <= 32) {
                return when (v271) {
                    14 -> V272_JOINED
                    15, 26, 27, 28, 29, 30, 31 -> v271
                    17, 18, 19 -> v271 - 1
                    24 -> 25
                    else -> V272_NO_CASE
                }
            }
            if (v271 <= 104) return v271 + 23
            if (v271 <= 107) return V272_NO_CASE
            if (v271 <= 110) return v271 + 20
            if (v271 <= 113) return V272_NO_CASE
            if (v271 <= 141) return v271 + 17
            if (v271 == 142) return V272_NO_CASE
            if (v271 <= 248) return v271 + 16
            return v271 + 19
        }

        /** The v265 type of a v271 number the client sends back (In GUILD_RESULT). */
        @JvmStatic
        fun fromV271(v271: Int): Int {
            for (v in 0 until 200) {
                if (v271(v) == v271 && v != 49) {
                    return v
                }
            }
            return -1
        }

        @JvmStatic
        fun getTypeByVal(`val`: Int): GuildType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
