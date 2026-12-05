#!/bin/sh
# Checks the Kotlin packages under net.swordie.orm and net.swordie.webapi (plus whatever Java they still call) on
# their own.
#
# Same idea as dev/verify-constants.sh: no javac here, so the Kotlin is type-checked against the Java sources listed
# in JAVA_DEPS together with the Kotlin sources. Unlike the constants check this one only pulls in the packages it is
# asked about (API_PACKAGES), so a broken unrelated package cannot mask a regression in these.
#
# The jars the real build takes from Maven are not available in the sandbox, so dev/stubs/ carries signature-only
# stand-ins for jakarta.ws.rs and the Jackson annotations; they are compiled into "$JARS/webapi-stubs.jar" first and
# put on the classpath. They are for type checking only — nothing here is shipped, and the real ones win in the build.
# dev/stubs/ also holds stubs for the Kotlin helpers these packages call (UserUtil, Util, ServerConstants): the real
# files reach ServerHooks and the whole game tree, which this check is not about.
#
# Usage: JAVA_HOME=/path/to/jdk KOTLINC=/path/to/kotlinc JARS=/path/to/jars dev/verify-webapi.sh
#        JAVA_HOME=... KOTLINC=... JARS=... API_PACKAGES="net/swordie/orm/exception" dev/verify-webapi.sh
set -eu

cd "$(dirname "$0")/.."

# Packages ported so far; extend as the tree moves over. `net/swordie/webapi/dto` is partial: CharacterLook and
# AccountCharacters still read the database and the avatar model, so only UserDto is Kotlin there.
API_PACKAGES="${API_PACKAGES:-net/swordie/orm/exception net/swordie/orm/strategies net/swordie/webapi/protocol net/swordie/webapi/dto net/swordie/webapi/exceptions net/swordie/webapi/ApiConstants.kt}"

# The Java side of the tree still holds what these packages call: the ORM DAOs and entities behind the account/trade
# requests, and the DTOs the results hand back. Listed so the Kotlin is type-checked against them.
JAVA_DEPS="${JAVA_DEPS:-}
src/main/java/net/swordie/orm/dao/SworDaoFactory.java
src/main/java/net/swordie/orm/dao/UserDao.java
src/main/kotlin/net/swordie/orm/dao/SworDao.kt
src/main/java/net/swordie/ms/client/User.java
src/main/java/net/swordie/webapi/modules/UserModule.java
src/main/kotlin/net/swordie/ms/connection/ClientText.kt
src/main/kotlin/net/swordie/ms/connection/packet/ActorNote.kt
src/main/kotlin/net/swordie/ms/connection/api/ApiOutHeader.kt
src/main/kotlin/net/swordie/ms/loaders/DataTable.kt
src/main/kotlin/net/swordie/ms/client/partyquests/towerofoz/OzPillType.kt
src/main/java/net/swordie/ms/client/character/items/Equip.java
src/main/kotlin/net/swordie/ms/client/character/items/Item.kt
src/main/java/net/swordie/ms/client/character/Char.java
src/main/kotlin/net/swordie/ms/connection/netty/PacketMetrics.kt
src/main/kotlin/net/swordie/webapi/routes/BaseResource.kt
src/main/kotlin/net/swordie/ms/loaders/containerclasses/mobcollection/MobCollectionGroup.kt
src/main/kotlin/net/swordie/ms/client/character/chair/CustomChairType.kt
src/main/kotlin/net/swordie/ms/world/field/instance/instancehelper/boss/GuardianAngelSlimeData.kt
src/main/java/net/swordie/ms/connection/packet/field/kalos/KalosResult.java
src/main/java/net/swordie/ms/connection/packet/field/slime/GuardianSlimeResult.java
"

# Build the stand-in jar, redoing it whenever dev/stubs changes.
STUB_JAR="${JARS:-}/webapi-stubs.jar"
if [ -n "${JARS:-}" ] && [ ! -f "$STUB_JAR" -o -n "$(find dev/stubs -name '*.kt' -newer "$STUB_JAR" 2>/dev/null)" ]; then
    echo "building $STUB_JAR from dev/stubs"
    "$KOTLINC" -nowarn -jvm-target 21 dev/stubs/*.kt dev/stubs/constants/*.kt -d "$STUB_JAR" >/dev/null
fi

export JAVA_DEPS
# The packet and geometry helpers bring their own pre-existing gaps (OutPacket's netty side, FileTime's clock,
# Util's callers, and Util itself for its own netty/Life gaps); they are not part of this port, and the list
# matches dev/verify-constants.sh's.
KNOWN_NOISE="${KNOWN_NOISE:-ms/connection/OutPacket.kt ms/connection/Packet.kt ms/connection/InPacket.kt ms/connection/netty/ ms/util/Position.kt ms/util/Rect.kt ms/util/FileTime.kt ms/util/ResetClock.kt ms/enums/BaseStat.kt ms/util/Util.kt ms/Server.kt ms/eventlist/ ms/connection/db/IdAssigner.kt}"
export KNOWN_NOISE

# AccountType is already Kotlin and tiny; it travels with the dto package.
# The ported geometry-adjacent types: their checks live here too, since they are not constants-enums.
# shellcheck disable=SC2086
exec sh dev/verify-compile.sh \
    "net/swordie/ms/enums/AccountType.kt" \
    "net/swordie/webapi/interceptor/RequestInterceptor.kt:net/swordie/webapi/interceptor/CorsPreflightFilter.kt" \
    "net/swordie/webapi/routes/SSBRoute.kt:net/swordie/webapi/routes/SkillChangeRoute.kt:net/swordie/webapi/protocol/result/SsbResult.kt:net/swordie/webapi/protocol/result/SkillChangeResult.kt" \
    "net/swordie/webapi/http/HttpUtil.kt" \
    "net/swordie/ms/handlers/header/OutHeader.kt" \
    "net/swordie/ms/client/character/info/ExpIncreaseInfo.kt" \
    "net/swordie/ms/enums/ExpIncreaseInfoFlags.kt" \
    net/swordie/ms/client/character/union \
    "net/swordie/ms/life/mob/MobStat.kt" \
    "net/swordie/ms/life/mob/MobRequestResult.kt" \
    "net/swordie/ms/client/party/PartyType.kt" \
    "net/swordie/ms/world/field/Foothold.kt" \
    "net/swordie/ms/client/character/BeautyAlbum.kt" \
    "net/swordie/ms/client/character/ClassTestReport.kt" \
    "net/swordie/ms/client/character/ClientFieldLoad.kt" \
    "net/swordie/ms/client/character/CoupleRecord.kt" \
    "net/swordie/ms/client/character/EconomicTransaction.kt" \
    "net/swordie/ms/client/character/FarmPotential.kt" \
    "net/swordie/ms/client/character/HeroicGiftRewards.kt" \
    "net/swordie/ms/client/character/ItemPot.kt" \
    "net/swordie/ms/client/character/LastMap.kt" \
    "net/swordie/ms/client/character/LikePoint.kt" \
    "net/swordie/ms/client/character/Macro.kt" \
    "net/swordie/ms/client/character/MarriageRecord.kt" \
    "net/swordie/ms/client/character/MiniRoom.kt" \
    "net/swordie/ms/client/character/MonsterCollectionReward.kt" \
    "net/swordie/ms/client/character/NonCombatStatDayLimit.kt" \
    "net/swordie/ms/client/character/Ranking.kt" \
    "net/swordie/ms/client/character/RunnerGameRecord.kt" \
    "net/swordie/ms/client/character/SPSet.kt" \
    "net/swordie/ms/connection/db/converters/FileTimeConverter.kt" \
    "net/swordie/ms/client/character/TestClassRotation.kt" \
    net/swordie/ms/connection/packet/field \
    "net/swordie/ms/enums/ClockType.kt" \
    "net/swordie/ms/enums/DebuffObjectType.kt" \
    "net/swordie/ms/enums/FieldLightAction.kt" \
    "net/swordie/ms/enums/FieldLightType.kt" \
    "net/swordie/ms/ServerConstants.kt:net/swordie/ms/ServerSettings.kt:net/swordie/ms/EnvOverrides.kt" \
    net/swordie/ms/jwzlib \
    "net/swordie/ms/util/Util.kt" \
    "net/swordie/ms/life/npc/NpcMessageType.kt" \
    "net/swordie/ms/life/npc/PlacedNpcTemplate.kt" \
    "net/swordie/ms/life/npc/RemovedNpcTemplate.kt" \
    "net/swordie/ms/life/npc/ScreenInfo.kt" \
    "net/swordie/ms/client/friend/FriendRecord.kt" \
    "net/swordie/ms/client/friend/FriendType.kt" \
    "net/swordie/ms/client/friend/FriendshipPair.kt" \
    "net/swordie/ms/client/friend/FriendshipRingRecord.kt" \
    "net/swordie/ms/life/mob/skill/CallSkillWithData.kt" \
    "net/swordie/ms/life/mob/skill/ShootingMoveStat.kt" \
    "net/swordie/ms/life/mob/skill/FieldSkillID.kt" \
    "net/swordie/ms/life/mob/skill/MobSkillStat.kt" \
    "net/swordie/ms/world/field/obstacleatom/ObstacleInRowInfo.kt" \
    "net/swordie/ms/world/field/obstacleatom/ObstacleDiagonalInfo.kt" \
    "net/swordie/ms/world/field/obstacleatom/ObstacleRadianInfo.kt" \
    "net/swordie/ms/client/character/skills/info/SkillUseInfo.kt" \
    "net/swordie/ms/client/character/skills/info/SecondAtomInfo.kt" \
    "net/swordie/orm/util/ORMUtil.kt" \
    "net/swordie/orm/util/ScriptRunner.kt" \
    "net/swordie/webapi/site/SiteConfig.kt" \
    "net/swordie/webapi/site/LogTail.kt" \
    "net/swordie/webapi/site/News.kt" \
    "net/swordie/webapi/ServiceKey.kt:net/swordie/webapi/TrustedProxies.kt:net/swordie/webapi/WebTls.kt:net/swordie/ms/ServerConstants.kt" \
    "net/swordie/ms/connection/crypto/MapleCrypto.kt" \
    "net/swordie/ms/world/shop/cashshop/CashShopCategory.kt" \
    "net/swordie/ms/world/shop/cashshop/CashShopLists.kt" \
    "net/swordie/ms/client/character/events/EventBossEncounters.kt" \
    "net/swordie/ms/enums/BossCooldown.kt:net/swordie/ms/constants/BossConstants.kt:net/swordie/ms/constants/OzConstants.kt:net/swordie/ms/constants/BossHpCuts.kt" \
    "net/swordie/ms/client/character/events/TeraObjective.kt" \
    "net/swordie/ms/connection/Encodable.kt" \
    "net/swordie/ms/life/drop/DropInfo.kt" \
    "net/swordie/ms/world/field/ClockPacket.kt" \
    "net/swordie/ms/world/field/FieldLight.kt" \
    "net/swordie/ms/world/field/DebuffObject.kt" \
    "net/swordie/ms/world/field/FieldCustom.kt" \
    "net/swordie/ms/world/field/FieldInstanceType.kt" \
    "net/swordie/ms/world/field/MapDynamicObjects.kt" \
    net/swordie/ms/loaders/containerclasses \
    "net/swordie/ms/client/character/achievement/AchievementType.kt" \
    net/swordie/ms/util/container/Tuple.kt \
    net/swordie/ms/connection/crypto \
    net/swordie/ms/client/character/hexa \
    "net/swordie/ms/client/character/items/Item.kt:src/main/kotlin/net/swordie/ms/client/character/items/PowerCrystal.kt:src/main/java/net/swordie/ms/client/trunk/Trunk.java:net/swordie/ms/connection/db/TrackedObject.kt:net/swordie/ms/connection/db/Saveable.kt:net/swordie/ms/connection/db/UnitOfWork.kt:net/swordie/ms/connection/db/DatabaseException.kt:net/swordie/ms/connection/Encodable.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/netty/OutShapeLog.kt:src/main/java/net/swordie/ms/connection/packet/WvsContext.java:net/swordie/ms/enums/InvType.kt:net/swordie/ms/enums/InventoryOperation.kt:net/swordie/ms/handlers/header/OutHeader.kt:src/main/java/net/swordie/ms/loaders/ItemData.java:src/main/java/net/swordie/ms/loaders/containerclasses/ItemInfo.java:net/swordie/ms/util/FileTime.kt:net/swordie/ms/world/HeroicRules.kt:net/swordie/ms/world/WorldType.kt:net/swordie/ms/connection/db/IdAssigner.kt:src/main/java/net/swordie/ms/loaders/containerclasses/EquipItemInfo.java:net/swordie/ms/loaders/DataTable.kt:src/main/java/net/swordie/ms/client/character/items/Equip.java:src/main/java/net/swordie/ms/client/character/Char.java" \
    "net/swordie/ms/enums/ItemGrade.kt" \
    "net/swordie/ms/enums/FlameStat.kt" \
    "net/swordie/ms/enums/BaseStat.kt" \
    "net/swordie/ms/handlers/user/JupiterThunderRemoveRequest.kt:net/swordie/ms/handlers/user/JupiterThunderUpdateRequest.kt:net/swordie/ms/client/character/skills/jupiterthunder/JupiterThunderUpdateInfo.kt:net/swordie/ms/connection/InPacket.kt:net/swordie/ms/connection/Encodable.kt:net/swordie/ms/connection/Packet.kt:net/swordie/ms/connection/OutPacket.kt" \
    "net/swordie/ms/connection/packet/field/PapulatusFieldPacket.kt:net/swordie/ms/life/mob/boss/papulatus:src/main/java/net/swordie/ms/life/mob/boss/papulatus/PapulatusClock.java:src/main/java/net/swordie/ms/life/mob/boss/papulatus/PapulatusFieldObject.java:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Encodable.kt:net/swordie/ms/handlers/header/OutHeader.kt" \
    "net/swordie/ms/connection/packet/field/kaling:src/main/java/net/swordie/ms/connection/packet/field/kaling/SeasonPickResult.java:net/swordie/ms/connection/OutPacket.kt" \
    "net/swordie/ms/connection/packet/field/KalingFourSeasonsFieldPacket.kt:net/swordie/ms/connection/packet/model:net/swordie/ms/enums/MasterPieceFailReason.kt:net/swordie/ms/client/character/items/Item.kt" \
    "net/swordie/ms/connection/packet/field/VerusHillaFieldPacket.kt:net/swordie/ms/life/mob/boss/verushilla/VerusHillaFieldResult.kt:net/swordie/ms/life/mob/boss/verushilla/VerusHillaFieldType.kt:net/swordie/ms/life/mob/boss/verushilla/SkullDeathCountType.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Encodable.kt:net/swordie/ms/handlers/header/OutHeader.kt" \
    "net/swordie/ms/life/pet/PetSkillSettings.kt:net/swordie/ms/connection/packet/model/MessagePacket.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/quest/QuestManager.java:src/main/java/net/swordie/ms/connection/packet/WvsContext.java:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Encodable.kt:net/swordie/ms/enums/MessageType.kt:net/swordie/ms/enums/ChatType.kt:net/swordie/ms/enums/DropPickupMessageType.kt:net/swordie/ms/enums/QuestStatus.kt:net/swordie/ms/enums/StylishKillType.kt:net/swordie/ms/enums/Stat.kt:net/swordie/ms/enums/ExpIncreaseInfoFlags.kt:net/swordie/ms/client/character/info/ExpIncreaseInfo.kt:net/swordie/ms/util/FileTime.kt:net/swordie/ms/connection/ClientText.kt:net/swordie/ms/connection/packet/ActorNote.kt:src/main/java/net/swordie/ms/client/character/quest/Quest.java" \
    "net/swordie/ms/connection/packet/CastleColumn.kt:net/swordie/ms/client/minigames/castlecolumn:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/handlers/header/OutHeader.kt" \
    "net/swordie/ms/world/field/SpineEffect.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Encodable.kt" \
    "net/swordie/ms/connection/packet/CourtshipDancingPacket.kt:net/swordie/ms/client/quicktimeevent:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/handlers/header/OutHeader.kt" \
    "net/swordie/ms/connection/packet/GiantBossFieldPacket.kt:net/swordie/ms/world/field/bosses/gollux/GolluxMiniMapFieldClearType.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/handlers/header/OutHeader.kt" \
    "net/swordie/ms/handlers/user/BeautyAlbumRequest.kt:net/swordie/ms/handlers/user/GuideForceAtomRequest.kt:net/swordie/ms/connection/packet/beauty/BeautyAlbumMessage.kt:net/swordie/ms/client/character/skills/atom/forceatom/GuideForceAtomInfo.kt:net/swordie/ms/enums/GuideForceAtomType.kt:net/swordie/ms/connection/InPacket.kt:net/swordie/ms/util/Rect.kt:net/swordie/ms/util/Position.kt" \
    "net/swordie/ms/client/AccountBossCooldown.kt:net/swordie/ms/client/character/achievement:net/swordie/orm/migration/MigrationVersion.kt:net/swordie/ms/util/FileTime.kt:net/swordie/ms/enums/BossCooldown.kt" \
    "net/swordie/ms/client/character/runestones/RuneStoneArrows.kt:net/swordie/ms/world/field/obstacleatom:src/main/java/net/swordie/ms/world/field/obstacleatom/ObstacleAtomInfo.java:net/swordie/ms/world/field/Foothold.kt:net/swordie/ms/enums/ObstacleAtomEnum.kt:net/swordie/ms/util/Util.kt" \
    "net/swordie/ms/world/field/instance/instancehelper/quanah/BattlesimBar.kt:src/main/java/net/swordie/ms/connection/packet/BattlesimPacket.java" \
    "net/swordie/ms/client/character/skills/atom/forceatom/StopForceAtom.kt:net/swordie/ms/client/party/TownPortal.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/util/Position.kt" \
    "net/swordie/ms/connection/packet/PetPacket.kt:net/swordie/ms/connection/packet/UIGuidePacket.kt:net/swordie/ms/connection/packet/VoyageFieldPool.kt:net/swordie/ms/client/character/commerce/voyage/VoyageFieldInfo.kt:net/swordie/ms/client/character/commerce/voyage/voyagefield/VoyageFieldType.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/handlers/header/OutHeader.kt" \
    "net/swordie/ms/client/character/challenger/ChallengerSeason.kt:net/swordie/ms/ServerSettings.kt:net/swordie/ms/util/ResetClock.kt:net/swordie/ms/world/field/MapTaggedObject.kt:net/swordie/ms/connection/packet/MonsterPyramid.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/handlers/header/OutHeader.kt" \
    "net/swordie/ms/client/character/union/UnionArtifact.kt:net/swordie/ms/client/character/UiPermission.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/util/FileTime.kt:net/swordie/ms/util/Util.kt" \
    "net/swordie/ms/client/character/achievement/Achievement.kt:net/swordie/ms/client/character/achievement/AchievementState.kt:net/swordie/ms/client/soulcollection/SoulCollectionEntry.kt:src/main/java/net/swordie/ms/loaders/SoulCollectionData.java:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Encodable.kt:net/swordie/ms/util/FileTime.kt" \
    "net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt" \
    "src/main/kotlin/net/swordie/ms/client/character/events/ItemBurningProgress.kt:net/swordie/orm/connection/HikariCPDataSource.kt:net/swordie/orm/migration/DatabaseSetup.kt:net/swordie/ms/EnvOverrides.kt:net/swordie/ms/ServerConstants.kt:net/swordie/ms/ServerSettings.kt" \
    "net/swordie/ms/client/character/dailies/IDaily.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/dailies/DailiesManager.java" \
    "src/main/kotlin/net/swordie/webapi/routes/BaseResource.kt:src/main/kotlin/net/swordie/ms/Server.kt:src/main/java/net/swordie/ms/client/User.java:net/swordie/ms/enums/AccountType.kt:net/swordie/orm/connection/HikariCPDataSource.kt:net/swordie/orm/migration/DatabaseSetup.kt:net/swordie/ms/EnvOverrides.kt:net/swordie/ms/ServerConstants.kt" \
    "net/swordie/ms/life/movement/Movement.kt:net/swordie/ms/life/movement/MovementBase.kt:net/swordie/ms/life/movement/MovementNormal.kt:net/swordie/ms/life/movement/MovementJump.kt:net/swordie/ms/life/movement/MovementTeleport.kt:net/swordie/ms/life/movement/MovementStatChange.kt:net/swordie/ms/life/movement/MovementStartFallDown.kt:net/swordie/ms/life/movement/MovementFlyingBlock.kt:net/swordie/ms/life/movement/MovementOffsetX.kt:net/swordie/ms/life/movement/MovementAngle.kt:net/swordie/ms/life/movement/MovementNew1.kt:net/swordie/ms/life/movement/MovementAction.kt:net/swordie/ms/life/movement/MovementInfo.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/life/Life.java:net/swordie/ms/util/Position.kt:net/swordie/ms/connection/InPacket.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Encodable.kt" \
    "net/swordie/ms/client/character/skills/shootobject/ShootObject.kt:net/swordie/ms/client/character/skills/shootobject/ShootObjectSkillInfo.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/life/Summon.java:net/swordie/ms/util/Position.kt:net/swordie/ms/connection/InPacket.kt:net/swordie/ms/connection/OutPacket.kt" \
    "net/swordie/ms/client/character/skills/info/AttackInfo.kt:net/swordie/ms/client/character/skills/info/MobAttackInfo.kt:net/swordie/ms/client/character/skills/info/SkillUseInfo.kt:src/main/java/net/swordie/ms/handlers/header/InHeader.java:net/swordie/ms/handlers/header/OutHeader.kt:src/main/java/net/swordie/ms/life/Familiar.java:src/main/java/net/swordie/ms/life/Summon.java:net/swordie/ms/util/Position.kt:net/swordie/ms/util/Rect.kt" \
    "net/swordie/ms/client/character/CharacterMutation.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/Account.java:src/main/java/net/swordie/ms/client/character/items/Inventory.java:src/main/kotlin/net/swordie/ms/client/character/items/Item.kt:src/main/java/net/swordie/ms/world/World.java:net/swordie/ms/Server.kt" \
    "net/swordie/ms/life/pet/Pet.kt:src/main/java/net/swordie/ms/life/Life.java:src/main/java/net/swordie/ms/client/character/items/PetItem.java:net/swordie/ms/world/field/VanishPetFields.kt:src/main/java/net/swordie/ms/connection/packet/UserLocal.java:src/main/java/net/swordie/ms/loaders/ItemData.java:src/main/java/net/swordie/ms/loaders/containerclasses/PetInfo.java:net/swordie/ms/enums/EnterType.kt:net/swordie/ms/util/Position.kt" \
    "net/swordie/ms/life/Dragon.kt:src/main/java/net/swordie/ms/life/Life.java:src/main/java/net/swordie/ms/connection/packet/DragonPool.java:net/swordie/ms/enums/EnterType.kt:net/swordie/ms/util/Position.kt" \
    "net/swordie/ms/client/party/PartyMember.kt:net/swordie/ms/client/party/TownPortal.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/User.java" \
    "net/swordie/ms/client/character/skills/info/SkillInfo.kt:net/swordie/ms/client/character/skills/info/SecondAtomInfo.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/client/character/skills/SkillStat.kt:net/swordie/ms/enums/BaseStat.kt:net/swordie/ms/enums/Stat.kt:net/swordie/ms/enums/WeaponType.kt:net/swordie/ms/util/Rect.kt:net/swordie/ms/util/Util.kt:net/swordie/ms/util/container/Tuple.kt:dev/stubs/SkillConstantsStub.kt:dev/stubs/NashornStubs.kt:dev/stubs/ScriptStubs.kt" \
    "net/swordie/ms/client/character/skills/Option.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/life/Summon.java:src/main/java/net/swordie/ms/loaders/SkillData.java:net/swordie/ms/util/Util.kt:net/swordie/ms/client/character/skills/SkillStat.kt" \
    "net/swordie/ms/client/character/skills/debuff/DebuffUtil.kt:net/swordie/ms/client/character/skills/debuff/DebuffInfo.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/client/character/skills/Option.kt:src/main/java/net/swordie/ms/life/mob/Mob.java:net/swordie/ms/life/mob/MobStat.kt:src/main/java/net/swordie/ms/life/mob/MobTemporaryStat.java:src/main/java/net/swordie/ms/world/field/Field.java:net/swordie/ms/util/Util.kt:net/swordie/ms/util/Position.kt:net/swordie/ms/util/Rect.kt" \
    "net/swordie/ms/client/character/info/HitInfo.kt:src/main/java/net/swordie/ms/life/Life.java:src/main/java/net/swordie/ms/life/mob/Mob.java:src/main/java/net/swordie/ms/life/mob/skill/MobSkill.java:src/main/java/net/swordie/ms/loaders/containerclasses/MobInfo.java:src/main/java/net/swordie/ms/loaders/SkillData.java:src/main/java/net/swordie/ms/world/field/Field.java:net/swordie/ms/util/Position.kt" \
    "net/swordie/ms/client/character/skills/ExtraSkillInfo.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/util/Position.kt" \
    "net/swordie/ms/world/auction/cash/AuctionLabelType.kt:net/swordie/ms/world/auction/AuctionEnum.kt:src/main/kotlin/net/swordie/ms/client/character/items/Item.kt" \
    "net/swordie/ms/client/character/skills/atom/secondatom/secondatomstate/SecondAtomChaseUser.kt:net/swordie/ms/client/character/skills/atom/secondatom/secondatomstate/ISecondAtomState.kt:src/main/java/net/swordie/ms/client/character/skills/atom/secondatom/SecondAtom.java:net/swordie/ms/connection/InPacket.kt:net/swordie/ms/connection/OutPacket.kt" \
    "net/swordie/ms/connection/packet/SkillPetPacket.kt:src/main/java/net/swordie/ms/life/Haku.java:src/main/java/net/swordie/ms/life/Life.java:net/swordie/ms/handlers/header/OutHeader.kt:net/swordie/ms/connection/OutPacket.kt" \
    "net/swordie/ms/client/character/PendantSlotModule.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/quest/QuestManager.java:src/main/java/net/swordie/ms/client/character/quest/Quest.java:src/main/java/net/swordie/ms/connection/packet/WvsContext.java:src/main/kotlin/net/swordie/ms/connection/packet/model/MessagePacket.kt:net/swordie/ms/util/FileTime.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Encodable.kt:net/swordie/ms/connection/ClientText.kt:net/swordie/ms/connection/packet/ActorNote.kt:net/swordie/ms/enums/ChatType.kt:net/swordie/ms/enums/MessageType.kt:net/swordie/ms/enums/DropPickupMessageType.kt:net/swordie/ms/enums/Stat.kt:net/swordie/ms/enums/QuestStatus.kt:net/swordie/ms/enums/StylishKillType.kt:net/swordie/ms/enums/ExpIncreaseInfoFlags.kt:net/swordie/ms/client/character/info/ExpIncreaseInfo.kt" \
    "net/swordie/orm/loader/EntityField.kt:net/swordie/orm/loader/EntityHolder.kt:net/swordie/orm/loader/Loader.kt" \
    "net/swordie/webapi/routes/UpdateCheckRoute.kt:net/swordie/webapi/routes/BaseResource.kt:src/main/java/net/swordie/ms/world/SourceUpdate.java" \
    "net/swordie/ms/handlers/Handler.kt:src/main/java/net/swordie/ms/handlers/header/InHeader.java" \
    "net/swordie/ms/connection/packet/PotentialRpc.kt:src/main/java/net/swordie/ms/connection/packet/potential/PotentialRpcResult.java:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Packet.kt" \
    "net/swordie/ms/world/field/fieldskill:net/swordie/ms/life/mob/skill/FieldSkillID.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Packet.kt:net/swordie/ms/util/Position.kt:net/swordie/ms/util/Rect.kt:net/swordie/ms/util/Util.kt" \
    "net/swordie/ms/world/settings/UserPresetStore.kt:net/swordie/ms/world/WorldType.kt:net/swordie/ms/world/WorldConfig.kt:net/swordie/ms/enums/WorldId.kt:src/main/java/net/swordie/ms/world/World.java:net/swordie/ms/ServerConstants.kt:net/swordie/ms/ServerSettings.kt:net/swordie/ms/EnvOverrides.kt" \
    "net/swordie/ms/util/Position.kt:net/swordie/ms/util/Rect.kt:net/swordie/ms/util/FileTime.kt:net/swordie/ms/util/ResetClock.kt" \
    "net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Packet.kt:net/swordie/ms/connection/packet/ActorNote.kt:net/swordie/ms/connection/packet/ActorOwner.kt" \
    moe \
    $API_PACKAGES
