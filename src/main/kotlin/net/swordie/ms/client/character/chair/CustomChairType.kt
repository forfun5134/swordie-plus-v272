package net.swordie.ms.client.character.chair

/**
 * Created on 12/07/2020.
 */
enum class CustomChairType(private val value: Int) {

    NullCustomChair(0),
    PortableChair(1),
    SaveTimeChair(2),
    PopularChair(3),
    StarForceChair(4),
    TrickOrTreatChair(5),
    CelebChair(6),
    RandomChair(7),
    TraitsChair(8),
    IdentityChair(9),
    MirrorChair(10),
    PopButtonChair(11),
    RollingHouseChair(12),
    AndroidChair(13),
    MannequinChair(14),
    RotatedSleepingBagChair(15),
    EventPointChair(16),
    HashTagChair(17),
    PetChair(18),
    CharLvChair(19),
    ScoreChair(20),
    ArcaneForceChair(21),
    ScaleAvatarChair(22),
    TowerChair(23),
    TextChair(24),
    MesoChair(25),
    TotalChair(26),
    WasteChair(27),
    RollingHouseChair2019(28),
    YetiChair(29),
    MapleGlobeChair(30),
    IdolChair(31),
    DummyAvatarChair(33),
    OutfitVoteChair(35),
    ShowcaseChair(38),
    FieldObjectChair(39),
    WsrChair(42),
    RandomTamingMobChair(45),
    RandomEffectChair(46),
    RandomBGMChair(47),
    RandomEffectBGMChair(48),
    EventPointTamingMobChair(49),
    NoDataChair(50),
    CollectionCardChair(51);

    fun getVal(): Int = value

    companion object {

        private val BY_VAL: List<CustomChairType> = entries

        @JvmStatic
        fun getByVal(`val`: Int): CustomChairType? = BY_VAL.firstOrNull { it.getVal() == `val` }

        @JvmStatic
        fun getByString(name: String?): CustomChairType? {
            return when (name!!.lowercase(java.util.Locale.getDefault())) {
            "timechair" -> SaveTimeChair
            "savetimechair" -> SaveTimeChair
            "popchair" -> PopularChair
            "popularchair" -> PopularChair
            "androidchair" -> AndroidChair
            "starforcechair" -> StarForceChair
            "trickortreatchair" -> TrickOrTreatChair
            "celebchair" -> CelebChair
            "randomchair" -> RandomChair
            "identitychair" -> IdentityChair
            "mirrorchair" -> MirrorChair
            "popbuttonchair" -> PopButtonChair
            "traitschair" -> TraitsChair
            "rollinghousechair" -> RollingHouseChair
            "rotatedsleepingbagchair" -> RotatedSleepingBagChair
            "hashtagchair" -> HashTagChair
            "eventpointchair" -> EventPointChair
            "eventpointgenderlychair" -> EventPointChair
            "eventpointclonechair" -> EventPointChair
            "mannequinchair" -> MannequinChair
            "petchair" -> PetChair
            "charlvchair" -> CharLvChair
            "scorechair" -> ScoreChair
            "scaleavatarchair" -> ScaleAvatarChair
            "wastechair" -> WasteChair
            "2019rollinghousechair" -> RollingHouseChair2019
            "yetichair" -> YetiChair
            "mapleglobechair" -> MapleGlobeChair
            "idolchair" -> IdolChair
            "arcaneforcechair" -> ArcaneForceChair
            "dummyavatarchair" -> DummyAvatarChair
            "outfitvotechair" -> OutfitVoteChair
            "showcasechair" -> ShowcaseChair
            "fieldobjectchair" -> FieldObjectChair
            "wsrchair" -> WsrChair
            "randomtamingmobchair" -> RandomTamingMobChair
            "randomeffectchair" -> RandomEffectChair
            "randombgmchair" -> RandomBGMChair
            "randomeffectbgmchair" -> RandomEffectBGMChair
            "eventpointtamingmobchair" -> EventPointTamingMobChair
            "collectioncardchair" -> CollectionCardChair
            "timeexpgifteventchair" -> NoDataChair
            "bgmselectionchair" -> NoDataChair
            "groupcustomchair" -> NoDataChair
            "flipxychair" -> NoDataChair
            "clipchair" -> NoDataChair
                else -> null
            }
        }
    }
}
