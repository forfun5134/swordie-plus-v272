package net.swordie.ms.enums

/**
 * Created on 1/2/2018.
 */
enum class ChatType(
    internal var v: Short
) {

    Normal(0),
    Whisper(1),
    GroupParty(2),
    GroupFriend(3),
    GroupGuild(4),
    GroupAlliance(5),
    GameDesc(6),
    Tip(7),
    Notice(8),
    Notice2(9),
    AdminChat(10),
    SystemNotice(11),
    SpeakerChannel(12),
    SpeakerWorld(13),
    SpeakerWorldGuildSkill(14),
    ItemSpeaker(15),
    ItemSpeakerItem(16),
    DarkPurple(17),
    YellowWhite(18),
    SpeakerBridge(19),
    SpeakerWorldExPreview(20),
    Mob(21),
    Expedition(22),
    ItemMessage(23),
    MiracleTime(24),
    LotteryItemSpeaker(25),
    LotteryItemSpeakerWorld(26),
    AvatarMegaphone(27),
    PickupSpeakerWorld(28),
    WorldName(29),
    BossArenaNotice(30),
    Claim(31),
    AfreecaTv(32),
    GachaReward(33),
    GachaRed(34),
    GachaRed2(35),
    DarkBlue2(36),
    ItemNoItemSmegaDarkText(37),
    WhiteOnGreen(38),
    CakeSpeaker(39),
    PieSpeaker(40),
    BlackOnWhite(41);

    fun getVal(): Short = v
}
