package net.swordie.ms.constants

import net.swordie.ms.client.jobs.common.SoulSkillHandler
import net.swordie.ms.client.soulcollection.BossSoulType
import net.swordie.ms.loaders.SoulCollectionData

/**
 * The soul ids of every boss whose soul can drop, the boss a soul belongs to and the skill it casts.
 *
 * A boss has a group of ordinary souls (its own monsters) and one Magnificent soul; ids 46 and up belong to the
 * bosses' soul collection pages, and [getSoulSkillFromSoulID] falls back to [SoulCollectionData] for the bosses added
 * after Darknell, whose pages the client data names.
 */
object SoulCollectionConstants {


    // region Soul Ids
    private val balrogSoulIds: IntArray = intArrayOf(46, 47, 48, 49, 50, 51, 52, 53, 54, 55, 125, 126, 127, 128, 129, 130, 131, 132)
    private val balrogMagniSoulIds: IntArray = intArrayOf(86)

    private val vonLeonSoulIds: IntArray = intArrayOf(66, 67, 68, 69, 70, 71, 72, 73, 74, 75, 133, 134, 135, 136, 137, 138, 139, 140)
    private val vonLeonMagniSoulIds: IntArray = intArrayOf(87)

    private val spiritOfRockSoulIds: IntArray = intArrayOf(11, 12, 13, 14, 15, 16, 17, 90, 91, 92, 93, 94, 95, 96)
    private val spiritOfRockMagniSoulIds: IntArray = intArrayOf()

    private val prisonGuardAniSoulIds: IntArray = intArrayOf(18, 19, 20, 21, 22, 23, 24, 97, 98, 99, 100, 101, 102, 103)
    private val prisonGuardAniMagniSoulIds: IntArray = intArrayOf()

    private val dragonRiderSoulIds: IntArray = intArrayOf(25, 26, 27, 28, 29, 30, 31, 104, 105, 106, 107, 108, 109, 110)
    private val dragonRiderMagniSoulIds: IntArray = intArrayOf()

    private val rexSoulIds: IntArray = intArrayOf(32, 33, 34, 35, 36, 37, 38, 111, 112, 113, 114, 115, 116, 117)
    private val rexMagniSoulIds: IntArray = intArrayOf()

    private val muGongSoulIds: IntArray = intArrayOf(39, 40, 41, 42, 43, 44, 45, 118, 119, 120, 121, 122, 123, 124)
    private val muGongMagniSoulIds: IntArray = intArrayOf()

    private val cygnusSoulIds: IntArray = intArrayOf(76, 77, 78, 79, 80, 81, 82, 83, 180, 181, 182, 183, 184, 185, 186, 187)
    private val cygnusMagniSoulIds: IntArray = intArrayOf(89)

    private val xerxesSoulIds: IntArray = intArrayOf(149, 150, 151, 152, 153, 154, 155, 165, 166, 167, 168, 169, 170, 171)
    private val xerxesMagniSoulIds: IntArray = intArrayOf()

    private val zakumSoulIds: IntArray = intArrayOf(156, 157, 158, 159, 160, 161, 162, 163, 172, 173, 174, 175, 176, 177, 178, 179)
    private val zakumMagniSoulIds: IntArray = intArrayOf(164)

    private val epheniaSoulIds: IntArray = intArrayOf(188, 189, 190, 191, 192, 193, 194, 204, 205, 206, 207, 208, 209, 210)
    private val epheniaMagniSoulIds: IntArray = intArrayOf()

    private val arkariumSoulIds: IntArray = intArrayOf(195, 196, 197, 198, 199, 200, 201, 202, 211, 212, 213, 214, 215, 216, 217, 218)
    private val arkariumMagniSoulIds: IntArray = intArrayOf(203)

    private val pianusSoulIds: IntArray = intArrayOf(219, 220, 221, 222, 223, 224, 225, 235, 236, 237, 238, 239, 240, 241)
    private val pianusMagniSoulIds: IntArray = intArrayOf()

    private val hillaSoulIds: IntArray = intArrayOf(242, 243, 244, 245, 246, 247, 248, 249, 226, 227, 228, 229, 230, 231, 232, 233)
    private val hillaMagniSoulIds: IntArray = intArrayOf(234)

    private val pinkbeanSoulIds: IntArray = intArrayOf(56, 57, 58, 59, 60, 61, 62, 63, 64, 65, 141, 142, 143, 144, 145, 146, 147, 148)
    private val pinkbeanMagniSoulIds: IntArray = intArrayOf(88, 487)

    private val magnusSoulIds: IntArray = intArrayOf(257, 258, 259, 260, 261, 262, 263, 264, 273, 274, 275, 276, 277, 278, 279, 280)
    private val magnusMagniSoulIds: IntArray = intArrayOf(265)

    private val blackSlimeSoulIds: IntArray = intArrayOf(250, 251, 252, 253, 254, 255, 256, 266, 267, 268, 269, 270, 271, 272)
    private val blackSlimeMagniSoulIds: IntArray = intArrayOf()

    private val murgothSoulIds: IntArray = intArrayOf(289, 290, 291, 292, 293, 294, 295, 296)
    private val murgothMagniSoulIds: IntArray = intArrayOf(297)

    private val blackKnightSoulIds: IntArray = intArrayOf(343, 344, 345, 346, 347, 348, 349, 350, 298, 299, 300, 301, 302, 303, 304, 305)
    private val blackKnightMagniSoulIds: IntArray = intArrayOf(306)

    private val madMageSoulIds: IntArray = intArrayOf(351, 352, 353, 354, 355, 356, 357, 358, 307, 308, 309, 310, 311, 312, 313, 314)
    private val madMageMagniSoulIds: IntArray = intArrayOf(315)

    private val rampantCyborgSoulIds: IntArray = intArrayOf(359, 360, 361, 362, 363, 364, 365, 366, 316, 317, 318, 319, 320, 321, 322, 323)
    private val rampantCyborgMagniSoulIds: IntArray = intArrayOf(324)

    private val viciousHunterSoulIds: IntArray = intArrayOf(367, 368, 369, 370, 371, 372, 373, 374, 325, 326, 327, 328, 329, 330, 331, 332)
    private val viciousHunterMagniSoulIds: IntArray = intArrayOf(333)

    private val badBrawlerSoulIds: IntArray = intArrayOf(375, 376, 377, 378, 379, 380, 381, 382, 334, 335, 336, 337, 338, 339, 340, 341)
    private val badBrawlerMagniSoulIds: IntArray = intArrayOf(342)

    private val pierreSoulIds: IntArray = intArrayOf(384, 385, 386, 387, 388, 389, 390, 391, 429, 430, 431, 432, 433, 434, 435, 436)
    private val pierreMagniSoulIds: IntArray = intArrayOf(392)

    private val vonBonSoulIds: IntArray = intArrayOf(393, 394, 395, 396, 397, 398, 399, 400, 437, 438, 439, 440, 441, 442, 443, 444)
    private val vonBonMagniSoulIds: IntArray = intArrayOf(401)

    private val crimsonQueenSoulIds: IntArray = intArrayOf(445, 446, 447, 448, 449, 450, 451, 452, 402, 403, 404, 405, 406, 407, 408, 409)
    private val crimsonQueenMagniSoulIds: IntArray = intArrayOf(410)

    private val vellumSoulIds: IntArray = intArrayOf(453, 454, 455, 456, 457, 458, 459, 460, 411, 412, 413, 414, 415, 416, 417, 418)
    private val vellumMagniSoulIds: IntArray = intArrayOf(419)

    private val lotusSoulIds: IntArray = intArrayOf(461, 462, 463, 464, 465, 466, 467, 468, 420, 421, 422, 423, 424, 425, 426, 427)
    private val lotusMagniSoulIds: IntArray = intArrayOf(428)

    private val goldDragonSoulIds: IntArray = intArrayOf(469, 470, 471, 472, 473, 474, 475, 476, 485)
    private val goldDragonMagniSoulIds: IntArray = intArrayOf()

    private val redTigerSoulIds: IntArray = intArrayOf(477, 478, 479, 480, 481, 482, 483, 484, 486)
    private val redTigerMagniSoulIds: IntArray = intArrayOf()

    private val ursusSoulIds: IntArray = intArrayOf(519, 520, 521, 522, 523, 524, 525, 526, 510, 511, 512, 513, 514, 515, 516, 517)
    private val ursusMagniSoulIds: IntArray = intArrayOf(518)

    private val pinkMongSoulIds: IntArray = intArrayOf(529, 530, 531, 532, 533, 534, 535)
    private val pinkMongMagniSoulIds: IntArray = intArrayOf()

    private val tutuSoulIds: IntArray = intArrayOf(545, 546, 547, 548, 549, 550, 551, 552, 553)
    private val tutuMagniSoulIds: IntArray = intArrayOf()

    private val neneSoulIds: IntArray = intArrayOf(554, 555, 556, 557, 558, 559, 560, 561, 562)
    private val neneMagniSoulIds: IntArray = intArrayOf()

    private val damienSoulIds: IntArray = intArrayOf(565, 566, 567, 568, 569, 570, 571, 572, 574, 575, 576, 577, 578, 579, 580, 581)
    private val damienMagniSoulIds: IntArray = intArrayOf(582, 573)

    private val lucidSoulIds: IntArray = intArrayOf(583, 584, 585, 586, 587, 588, 589, 590, 592, 593, 594, 595, 596, 597, 598, 599)
    private val lucidMagniSoulIds: IntArray = intArrayOf(591)

    private val eluniteElementalSoulIds: IntArray = intArrayOf(603, 604, 605, 606, 607, 608, 609, 610)
    private val eluniteElementalMagniSoulIds: IntArray = intArrayOf(611)

    private val papulatusSoulIds: IntArray = intArrayOf(621, 622, 623, 624, 625, 626, 627, 628, 612, 613, 614, 615, 616, 617, 618, 619)
    private val papulatusMagniSoulIds: IntArray = intArrayOf(620)

    private val willSoulIds: IntArray = intArrayOf(642, 643, 644, 645, 646, 647, 648, 649, 633, 634, 635, 636, 637, 638, 639, 640)
    private val willMagniSoulIds: IntArray = intArrayOf(641)

    private val verusHillaSoulIds: IntArray = intArrayOf(661, 662, 663, 664, 665, 666, 667, 668, 652, 653, 654, 655, 656, 657, 658, 659)
    private val verusHillaMagniSoulIds: IntArray = intArrayOf(660)

    private val darknellSoulIds: IntArray = intArrayOf(678, 679, 680, 681, 682, 683, 684, 685, 669, 670, 671, 672, 673, 674, 675, 676)
    private val darknellMagniSoulIds: IntArray = intArrayOf(677)
    // endregion Soul Ids

    // region isSouldId Methods
    @JvmStatic
    fun isBalrogSoulId(soulId: Int): Boolean {
        return balrogSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isBalrogMagniSoulId(soulId: Int): Boolean {
        return balrogMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isVonLeonSoulId(soulId: Int): Boolean {
        return vonLeonSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isVonLeonMagniSoulId(soulId: Int): Boolean {
        return vonLeonMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isSpiritOfRockSoulId(soulId: Int): Boolean {
        return spiritOfRockSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isSpiritOfRockMagniSoulId(soulId: Int): Boolean {
        return spiritOfRockMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isPrisonGuardAniSoulId(soulId: Int): Boolean {
        return prisonGuardAniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isPrisonGuardAniMagniSoulId(soulId: Int): Boolean {
        return prisonGuardAniMagniSoulIds.any { it == soulId }
    }


    @JvmStatic
    fun isDragonRiderSoulId(soulId: Int): Boolean {
        return dragonRiderSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isDragonRiderMagniSoulId(soulId: Int): Boolean {
        return dragonRiderMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isRexSoulId(soulId: Int): Boolean {
        return rexSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isRexMagniSoulId(soulId: Int): Boolean {
        return rexMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isMuGongSoulId(soulId: Int): Boolean {
        return muGongSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isMuGongMagniSoulId(soulId: Int): Boolean {
        return muGongMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isCygnusSoulId(soulId: Int): Boolean {
        return cygnusSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isCygnusMagniSoulId(soulId: Int): Boolean {
        return cygnusMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isXerxesSoulId(soulId: Int): Boolean {
        return xerxesSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isXerxesMagniSoulId(soulId: Int): Boolean {
        return xerxesMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isZakumSoulId(soulId: Int): Boolean {
        return zakumSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isZakumMagniSoulId(soulId: Int): Boolean {
        return zakumMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isEpheniaSoulId(soulId: Int): Boolean {
        return epheniaSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isEpheniaMagniSoulId(soulId: Int): Boolean {
        return epheniaMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isArkariumSoulId(soulId: Int): Boolean {
        return arkariumSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isArkariumMagniSoulId(soulId: Int): Boolean {
        return arkariumMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isPianusSoulId(soulId: Int): Boolean {
        return pianusSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isPianusMagniSoulId(soulId: Int): Boolean {
        return pianusMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isHillaSoulId(soulId: Int): Boolean {
        return hillaSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isHillaMagniSoulId(soulId: Int): Boolean {
        return hillaMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isPinkBeanSoulId(soulId: Int): Boolean {
        return pinkbeanSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isPinkBeanMagniSoulId(soulId: Int): Boolean {
        return pinkbeanMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isMagnusSoulId(soulId: Int): Boolean {
        return magnusSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isMagnusMagniSoulId(soulId: Int): Boolean {
        return magnusMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isBlackSlimeSoulId(soulId: Int): Boolean {
        return blackSlimeSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isBlackSlimeMagniSoulId(soulId: Int): Boolean {
        return blackSlimeMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isMurgothSoulId(soulId: Int): Boolean {
        return murgothSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isMurgothMagniSoulId(soulId: Int): Boolean {
        return murgothMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isBlackKnightSoulId(soulId: Int): Boolean {
        return blackKnightSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isBlackKnightMagniSoulId(soulId: Int): Boolean {
        return blackKnightMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isMadMageSoulId(soulId: Int): Boolean {
        return madMageSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isMadMageMagniSoulId(soulId: Int): Boolean {
        return madMageMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isRampantCyborgSoulId(soulId: Int): Boolean {
        return rampantCyborgSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isRampantCyborgMagniSoulId(soulId: Int): Boolean {
        return rampantCyborgMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isViciousHunterSoulId(soulId: Int): Boolean {
        return viciousHunterSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isViciousHunterMagniSoulId(soulId: Int): Boolean {
        return viciousHunterMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isBadBrawlerSoulId(soulId: Int): Boolean {
        return badBrawlerSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isBadBrawlerMagniSoulId(soulId: Int): Boolean {
        return badBrawlerMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isPierreSoulId(soulId: Int): Boolean {
        return pierreSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isPierreMagniSoulId(soulId: Int): Boolean {
        return pierreMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isVonBonSoulId(soulId: Int): Boolean {
        return vonBonSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isVonBonMagniSoulId(soulId: Int): Boolean {
        return vonBonMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isCrimsonQueenSoulId(soulId: Int): Boolean {
        return crimsonQueenSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isCrimsonQueenMagniSoulId(soulId: Int): Boolean {
        return crimsonQueenMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isVellumSoulId(soulId: Int): Boolean {
        return vellumSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isVellumMagniSoulId(soulId: Int): Boolean {
        return vellumMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isLotusSoulId(soulId: Int): Boolean {
        return lotusSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isLotusMagniSoulId(soulId: Int): Boolean {
        return lotusMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isGoldDragonSoulId(soulId: Int): Boolean {
        return goldDragonSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isGoldDragonMagniSoulId(soulId: Int): Boolean {
        return goldDragonMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isRedTigerSoulId(soulId: Int): Boolean {
        return redTigerSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isRedTigerMagniSoulId(soulId: Int): Boolean {
        return redTigerMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isUrsusSoulId(soulId: Int): Boolean {
        return ursusSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isUrsusMagniSoulId(soulId: Int): Boolean {
        return ursusMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isPinkMongSoulId(soulId: Int): Boolean {
        return pinkMongSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isPinkMongMagniSoulId(soulId: Int): Boolean {
        return pinkMongMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isTutuSoulId(soulId: Int): Boolean {
        return tutuSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isTutuMagniSoulId(soulId: Int): Boolean {
        return tutuMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isNeneSoulId(soulId: Int): Boolean {
        return neneSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isNeneMagniSoulId(soulId: Int): Boolean {
        return neneMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isDamienSoulId(soulId: Int): Boolean {
        return damienSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isDamienMagniSoulId(soulId: Int): Boolean {
        return damienMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isLucidSoulId(soulId: Int): Boolean {
        return lucidSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isLucidMagniSoulId(soulId: Int): Boolean {
        return lucidMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isEluniteElementalSoulId(soulId: Int): Boolean {
        return eluniteElementalSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isEluniteElementalMagniSoulId(soulId: Int): Boolean {
        return eluniteElementalMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isPapulatusSoulId(soulId: Int): Boolean {
        return papulatusSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isPapulatusMagniSoulId(soulId: Int): Boolean {
        return papulatusMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isWillSoulId(soulId: Int): Boolean {
        return willSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isWillMagniSoulId(soulId: Int): Boolean {
        return willMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isVerusHillaSoulId(soulId: Int): Boolean {
        return verusHillaSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isVerusHillaMagniSoulId(soulId: Int): Boolean {
        return verusHillaMagniSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isDarknellSoulId(soulId: Int): Boolean {
        return darknellSoulIds.any { it == soulId }
    }

    @JvmStatic
    fun isDarknellMagniSoulId(soulId: Int): Boolean {
        return darknellMagniSoulIds.any { it == soulId }
    }
    // endregion

    @JvmStatic
    fun getBossSoulTypeBySoulId(soulID: Int): BossSoulType? {

        // Balrog
        return when {
            isBalrogSoulId(soulID) || isBalrogMagniSoulId(soulID) -> BossSoulType.Balrog
            isVonLeonSoulId(soulID) || isVonLeonMagniSoulId(soulID) -> BossSoulType.VonLeon
            isSpiritOfRockSoulId(soulID) || isSpiritOfRockMagniSoulId(soulID) -> BossSoulType.SpiritOfRock
            isPrisonGuardAniSoulId(soulID) || isPrisonGuardAniMagniSoulId(soulID) -> BossSoulType.PrisonGuardAni
            isDragonRiderSoulId(soulID) || isDragonRiderMagniSoulId(soulID) -> BossSoulType.DragonRider
            isRexSoulId(soulID) || isRexMagniSoulId(soulID) -> BossSoulType.Rex
            isMuGongSoulId(soulID) || isMuGongMagniSoulId(soulID) -> BossSoulType.MuGong
            isCygnusSoulId(soulID) || isCygnusMagniSoulId(soulID) -> BossSoulType.Cygnus
            isXerxesSoulId(soulID) || isXerxesMagniSoulId(soulID) -> BossSoulType.Xerxes
            isZakumSoulId(soulID) || isZakumMagniSoulId(soulID) -> BossSoulType.Zakum
            isEpheniaSoulId(soulID) || isEpheniaMagniSoulId(soulID) -> BossSoulType.Ephenia
            isArkariumSoulId(soulID) || isArkariumMagniSoulId(soulID) -> BossSoulType.Arkarium
            isPianusSoulId(soulID) || isPianusMagniSoulId(soulID) -> BossSoulType.Pianus
            isHillaSoulId(soulID) || isHillaMagniSoulId(soulID) -> BossSoulType.Hilla
            isPinkBeanSoulId(soulID) || isPinkBeanMagniSoulId(soulID) -> BossSoulType.PinkBean
            isMagnusSoulId(soulID) || isMagnusMagniSoulId(soulID) -> BossSoulType.Magnus
            isBlackSlimeSoulId(soulID) || isBlackSlimeMagniSoulId(soulID) -> BossSoulType.CaptainDarkgoo
            isMurgothSoulId(soulID) || isMurgothMagniSoulId(soulID) -> null
            isBlackKnightSoulId(soulID) || isBlackKnightMagniSoulId(soulID) -> BossSoulType.BlackKnight
            isMadMageSoulId(soulID) || isMadMageMagniSoulId(soulID) -> BossSoulType.MadMage
            isRampantCyborgSoulId(soulID) || isRampantCyborgMagniSoulId(soulID) -> BossSoulType.RampantCyborg
            isViciousHunterSoulId(soulID) || isViciousHunterMagniSoulId(soulID) -> BossSoulType.ViciousHunter
            isBadBrawlerSoulId(soulID) || isBadBrawlerMagniSoulId(soulID) -> BossSoulType.BadBrawler
            isPierreSoulId(soulID) || isPierreMagniSoulId(soulID) -> BossSoulType.Pierre
            isVonBonSoulId(soulID) || isVonBonMagniSoulId(soulID) -> BossSoulType.VonBon
            isCrimsonQueenSoulId(soulID) || isCrimsonQueenMagniSoulId(soulID) -> BossSoulType.CrimsonQueen
            isVellumSoulId(soulID) || isVellumMagniSoulId(soulID) -> BossSoulType.Vellum
            isLotusSoulId(soulID) || isLotusMagniSoulId(soulID) -> BossSoulType.Lotus
            isGoldDragonSoulId(soulID) || isGoldDragonMagniSoulId(soulID) -> null
            isRedTigerSoulId(soulID) || isRedTigerMagniSoulId(soulID) -> null
            isUrsusSoulId(soulID) || isUrsusMagniSoulId(soulID) -> BossSoulType.Ursus
            isPinkMongSoulId(soulID) || isPinkMongMagniSoulId(soulID) -> null
            isTutuSoulId(soulID) || isTutuMagniSoulId(soulID) -> null
            isNeneSoulId(soulID) || isNeneMagniSoulId(soulID) -> null
            isDamienSoulId(soulID) || isDamienMagniSoulId(soulID) -> BossSoulType.Damien
            isLucidSoulId(soulID) || isLucidMagniSoulId(soulID) -> BossSoulType.Lucid
            isEluniteElementalSoulId(soulID) || isEluniteElementalMagniSoulId(soulID) -> null
            isPapulatusSoulId(soulID) || isPapulatusMagniSoulId(soulID) -> BossSoulType.Papulatus
            isWillSoulId(soulID) || isWillMagniSoulId(soulID) -> BossSoulType.Will
            isVerusHillaSoulId(soulID) || isVerusHillaMagniSoulId(soulID) -> BossSoulType.VerusHilla
            isDarknellSoulId(soulID) || isDarknellMagniSoulId(soulID) -> BossSoulType.Darknell
            else -> null
        }
    }

    @JvmStatic
    fun getSoulSkillFromSoulID(soulID: Int): Int {

        // Balrog
        return when {
            isBalrogSoulId(soulID) -> SoulSkillHandler.HELLFIRE_BURP
            isBalrogMagniSoulId(soulID) -> SoulSkillHandler.HELLFIRE_SNEEZE
            isVonLeonSoulId(soulID) -> SoulSkillHandler.KITTY_CLAWS
            isVonLeonMagniSoulId(soulID) -> SoulSkillHandler.CAT_SMACK
            isSpiritOfRockSoulId(soulID) -> SoulSkillHandler.ROCK_AND_ROLL_BABY
            isSpiritOfRockMagniSoulId(soulID) -> 0 // No Magnificent Skill
            isPrisonGuardAniSoulId(soulID) -> SoulSkillHandler.THE_ONE_AND_ONLY
            isPrisonGuardAniMagniSoulId(soulID) -> 0 // No Magnificent Skill
            isDragonRiderSoulId(soulID) -> SoulSkillHandler.WIND_PALM
            isDragonRiderMagniSoulId(soulID) -> 0 // No Magnificent Skill
            isRexSoulId(soulID) -> SoulSkillHandler.GET_OUTTA_THE_WAY
            isRexMagniSoulId(soulID) -> 0 // No Magnificent Skill
            isMuGongSoulId(soulID) -> SoulSkillHandler.MEMORIES
            isMuGongMagniSoulId(soulID) -> 0 // No Magnificent Skill
            isCygnusSoulId(soulID) -> SoulSkillHandler.EMPRESS_OF_FLAMES
            isCygnusMagniSoulId(soulID) -> SoulSkillHandler.EMPRESS_OF_FURY
            isXerxesSoulId(soulID) -> SoulSkillHandler.BAAA_BAAA_ATTACK
            isXerxesMagniSoulId(soulID) -> 0 // No Magnificent Skill
            isZakumSoulId(soulID) -> SoulSkillHandler.HOT_TOTEM_DROP
            isZakumMagniSoulId(soulID) -> SoulSkillHandler.BURNING_TOTEM_DROP
            isEpheniaSoulId(soulID) -> SoulSkillHandler.A_QUEENLY_FRAGRANCE
            isEpheniaMagniSoulId(soulID) -> 0 // No Magnificent Skill
            isArkariumSoulId(soulID) -> SoulSkillHandler.SNAKE_EYE
            isArkariumMagniSoulId(soulID) -> SoulSkillHandler.SNAKE_BITE
            isPianusSoulId(soulID) -> SoulSkillHandler.TERRIBLE_PIANUS
            isPianusMagniSoulId(soulID) -> 0 // No Magnificent Skill
            isHillaSoulId(soulID) -> SoulSkillHandler.HILLA_FURY
            isHillaMagniSoulId(soulID) -> SoulSkillHandler.HILLA_THUNDER
            isPinkBeanSoulId(soulID) -> SoulSkillHandler.MORE_THAN_A_CUTIE
            isPinkBeanMagniSoulId(soulID) -> SoulSkillHandler.CUTE_OVERLOAD
            isMagnusSoulId(soulID) -> SoulSkillHandler.ADVANCE_OF_MAGNUS
            isMagnusMagniSoulId(soulID) -> SoulSkillHandler.WRATH_OF_MAGNUS
            isBlackSlimeSoulId(soulID) -> SoulSkillHandler.PINK_POISON_FOG
            isBlackSlimeMagniSoulId(soulID) -> 0 // No Magnificent Skill
            isMurgothSoulId(soulID) -> SoulSkillHandler.MURGOTH_STRANGE_COMPANY
            isMurgothMagniSoulId(soulID) -> SoulSkillHandler.MURGOTH_SUSPICIOUS_COMPANY
            isBlackKnightSoulId(soulID) -> SoulSkillHandler.BLACK_KNIGHT
            isBlackKnightMagniSoulId(soulID) -> SoulSkillHandler.PITCH_BLACK_KNIGHT
            isMadMageSoulId(soulID) -> SoulSkillHandler.MAD_MAGE
            isMadMageMagniSoulId(soulID) -> SoulSkillHandler.COMPLETELY_MAD_MAGE
            isRampantCyborgSoulId(soulID) -> SoulSkillHandler.RAMPANT_CYBORG
            isRampantCyborgMagniSoulId(soulID) -> SoulSkillHandler.FULLY_RAMPANT_CYBORG
            isViciousHunterSoulId(soulID) -> SoulSkillHandler.VICIOUS_HUNTER
            isViciousHunterMagniSoulId(soulID) -> SoulSkillHandler.UTTERLY_VICIOUS_HUNTER
            isBadBrawlerSoulId(soulID) -> SoulSkillHandler.BAD_BRAWLER
            isBadBrawlerMagniSoulId(soulID) -> SoulSkillHandler.REAL_BAD_BRAWLER
            isPierreSoulId(soulID) -> SoulSkillHandler.PIERRES_HAT_TRICK
            isPierreMagniSoulId(soulID) -> SoulSkillHandler.PIERRE_SURPRISE
            isVonBonSoulId(soulID) -> SoulSkillHandler.CHICKEN_LICKIN
            isVonBonMagniSoulId(soulID) -> SoulSkillHandler.CHICKEN_RISING
            isCrimsonQueenSoulId(soulID) -> SoulSkillHandler.FICKLE_QUEEN
            isCrimsonQueenMagniSoulId(soulID) -> SoulSkillHandler.LONG_LIVE_THE_QUEEN
            isVellumSoulId(soulID) -> SoulSkillHandler.VELLUM_RAGE
            isVellumMagniSoulId(soulID) -> SoulSkillHandler.JR_VELLUM
            isLotusSoulId(soulID) -> SoulSkillHandler.LOTUS_STRIKE
            isLotusMagniSoulId(soulID) -> SoulSkillHandler.LOTUS_ENRAGED
            isGoldDragonSoulId(soulID) -> SoulSkillHandler.BEAST_OF_FURY
            isGoldDragonMagniSoulId(soulID) -> 0 // No Magnificent Skill
            isRedTigerSoulId(soulID) -> SoulSkillHandler.TIGERS_TEETH
            isRedTigerMagniSoulId(soulID) -> 0 // No Magnificent Skill
            isUrsusSoulId(soulID) -> SoulSkillHandler.MIGHTY_ROAR
            isUrsusMagniSoulId(soulID) -> SoulSkillHandler.FEROCIOUS_ROAR
            isPinkMongSoulId(soulID) -> SoulSkillHandler.HAPPY_NEW_WEEK
            isPinkMongMagniSoulId(soulID) -> 0 // No Magnificent Skill
            isTutuSoulId(soulID) -> SoulSkillHandler.TUTUS_SOUL
            isTutuMagniSoulId(soulID) -> 0 // No Magnificent Skill
            isNeneSoulId(soulID) -> SoulSkillHandler.NENES_SOUL
            isNeneMagniSoulId(soulID) -> 0 // No Magnificent Skill
            isDamienSoulId(soulID) -> SoulSkillHandler.DARK_HUNT
            isDamienMagniSoulId(soulID) -> SoulSkillHandler.SWORD_OF_DESTRUCTION
            isLucidSoulId(soulID) -> SoulSkillHandler.NIGHTMARE_INVITE
            isLucidMagniSoulId(soulID) -> SoulSkillHandler.MASTER_OF_NIGHTMARES
            isEluniteElementalSoulId(soulID) -> SoulSkillHandler.WEIGHED_DOWN
            isEluniteElementalMagniSoulId(soulID) -> SoulSkillHandler.ELUNITE_VORTEX
            isPapulatusSoulId(soulID) -> SoulSkillHandler.RULER_OF_SPACE
            isPapulatusMagniSoulId(soulID) -> SoulSkillHandler.TIME_MASTER
            isWillSoulId(soulID) -> SoulSkillHandler.CRUSHING_LUNGE
            isWillMagniSoulId(soulID) -> SoulSkillHandler.KING_OF_SPIDERS
            isVerusHillaSoulId(soulID) -> SoulSkillHandler.SOUL_REND
            isVerusHillaMagniSoulId(soulID) -> SoulSkillHandler.RED_WITCH
            isDarknellSoulId(soulID) -> SoulSkillHandler.GROUND_SLASH
            isDarknellMagniSoulId(soulID) -> SoulSkillHandler.GROUND_SMASH
            // the bosses after Darknell (First Adversary, ...): the skill their Soul Collection page names
            else -> SoulCollectionData.getSoulSkill(soulID)
        }
    }
}
