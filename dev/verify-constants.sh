#!/bin/sh
# Checks the Kotlin packages net.swordie.ms.enums and net.swordie.ms.constants, mixed with the Java files they call.
#
# The Java side of the tree has no javac in this environment, so the Kotlin is type-checked against the Java sources
# that kotlinc reads off its command line. Expected to print "ok"; the only diagnostics left are the pre-existing
# OutPacket/ServerFeatures gaps in util/FileTime.kt and util/ResetClock.kt, which are not part of these packages.
#
# Usage: JAVA_HOME=/path/to/jdk KOTLINC=/path/to/kotlinc JARS=/path/to/jars dev/verify-constants.sh
set -eu

cd "$(dirname "$0")/.."

JAVA_DEPS="
src/main/java/net/swordie/ms/client/character/Char.java
src/main/kotlin/net/swordie/ms/loaders/DataTable.kt
src/main/java/net/swordie/ms/loaders/FieldData.java
src/main/java/net/swordie/ms/loaders/containerclasses/FieldInfo.java
src/main/java/net/swordie/ms/client/character/skills/temp/CharacterTemporaryStat.java
src/main/kotlin/net/swordie/ms/client/character/skills/Option.kt
src/main/java/net/swordie/ms/client/character/skills/info/ToBaseStat.java
src/main/kotlin/net/swordie/ms/world/field/Portal.kt
src/main/kotlin/net/swordie/ms/world/field/PortalType.kt
src/main/java/net/swordie/ms/client/character/home/Home.java
src/main/java/net/swordie/ms/client/character/commerce/voyage/VoyageConstants.java
src/main/java/net/swordie/ms/life/drop/Drop.java
src/main/kotlin/net/swordie/ms/life/drop/DropInfo.kt
src/main/java/net/swordie/ms/life/mob/Mob.java
src/main/java/net/swordie/ms/life/mob/ForcedMobStat.java
src/main/kotlin/net/swordie/ms/life/mob/MobAppearType.kt
src/main/java/net/swordie/ms/loaders/MobData.java
src/main/java/net/swordie/ms/loaders/StringData.java
src/main/java/net/swordie/ms/client/character/items/BodyPart.java
src/main/java/net/swordie/ms/client/character/items/ScrollUpgradeInfo.java
src/main/kotlin/net/swordie/ms/client/character/items/Item.kt
src/main/kotlin/net/swordie/ms/client/character/CharacterMutation.kt
src/main/java/net/swordie/ms/client/trunk/Trunk.java
src/main/kotlin/net/swordie/ms/connection/db/IdAssigner.kt
src/main/kotlin/net/swordie/ms/connection/db/TrackedObject.kt
src/main/kotlin/net/swordie/ms/connection/db/Saveable.kt
src/main/kotlin/net/swordie/ms/connection/db/UnitOfWork.kt
src/main/kotlin/net/swordie/ms/connection/db/DatabaseException.kt
src/main/java/net/swordie/ms/client/character/items/Equip.java
src/main/java/net/swordie/ms/loaders/ItemData.java
src/main/java/net/swordie/ms/loaders/containerclasses/ItemInfo.java
src/main/java/net/swordie/ms/loaders/containerclasses/EquipItemInfo.java
src/main/java/net/swordie/ms/loaders/containerclasses/MobInfo.java
src/main/java/net/swordie/ms/world/field/fieldevents/timedfieldevents/elitechampions/BlackCrescendoSlimeEvent.java
src/main/java/net/swordie/ms/world/field/fieldevents/timedfieldevents/elitechampions/EliteChampionFieldEvent.java
src/main/java/net/swordie/ms/world/field/fieldevents/timedfieldevents/TimedFieldEvent.java
src/main/java/net/swordie/ms/world/field/fieldevents/FieldEvent.java
src/main/java/net/swordie/ms/life/Life.java
src/main/kotlin/net/swordie/ms/enums/MoveAbility.kt
src/main/java/net/swordie/ms/loaders/HexaCoreData.java
src/main/kotlin/net/swordie/ms/loaders/containerclasses/MonsterCollectionMobInfo.kt
src/main/kotlin/net/swordie/ms/connection/Encodable.kt
src/main/kotlin/net/swordie/ms/connection/ClientText.kt
src/main/kotlin/net/swordie/ms/connection/packet/ActorNote.kt
src/main/java/net/swordie/ms/connection/packet/WvsContext.java
src/main/kotlin/net/swordie/ms/connection/packet/model/MessagePacket.kt
src/main/kotlin/net/swordie/ms/client/character/damage/InspectConstants.kt
src/main/kotlin/net/swordie/ms/client/character/avatar/WeaponMotion.kt
src/main/kotlin/net/swordie/ms/client/jobs/ExtraSystemGauge.kt
src/main/java/net/swordie/ms/client/character/avatar/AvatarData.java
src/main/java/net/swordie/ms/client/character/avatar/AvatarLook.java
src/main/kotlin/net/swordie/ms/connection/OutPacket.kt
src/main/kotlin/net/swordie/ms/enums/ChatType.kt
src/main/kotlin/net/swordie/ms/enums/MessageType.kt
src/main/kotlin/net/swordie/ms/enums/DropPickupMessageType.kt
src/main/kotlin/net/swordie/ms/enums/QuestStatus.kt
src/main/kotlin/net/swordie/ms/enums/StylishKillType.kt
src/main/kotlin/net/swordie/ms/client/character/info/ExpIncreaseInfo.kt
src/main/kotlin/net/swordie/ms/enums/ExpIncreaseInfoFlags.kt
src/main/java/net/swordie/ms/client/character/quest/Quest.java
src/main/java/net/swordie/ms/connection/packet/model/*.java
src/main/java/net/swordie/ms/client/jobs/adventurer/warrior/Hero.java
src/main/java/net/swordie/ms/client/jobs/adventurer/warrior/Paladin.java
src/main/java/net/swordie/ms/client/jobs/adventurer/warrior/DarkKnight.java
src/main/java/net/swordie/ms/client/jobs/adventurer/archer/BowMaster.java
src/main/java/net/swordie/ms/client/jobs/adventurer/archer/Marksman.java
src/main/java/net/swordie/ms/client/jobs/adventurer/archer/Pathfinder.java
src/main/java/net/swordie/ms/client/jobs/adventurer/magician/Bishop.java
src/main/java/net/swordie/ms/client/jobs/adventurer/magician/FirePoison.java
src/main/java/net/swordie/ms/client/jobs/adventurer/magician/IceLightning.java
src/main/java/net/swordie/ms/client/jobs/adventurer/pirate/Buccaneer.java
src/main/java/net/swordie/ms/client/jobs/adventurer/pirate/Cannoneer.java
src/main/java/net/swordie/ms/client/jobs/adventurer/pirate/Corsair.java
src/main/java/net/swordie/ms/client/jobs/adventurer/pirate/Jett.java
src/main/java/net/swordie/ms/client/jobs/adventurer/thief/BladeMaster.java
src/main/java/net/swordie/ms/client/jobs/adventurer/thief/NightLord.java
src/main/java/net/swordie/ms/client/jobs/adventurer/thief/Shadower.java
src/main/java/net/swordie/ms/client/jobs/adventurer/BeastTamer.java
src/main/java/net/swordie/ms/client/jobs/adventurer/Kinesis.java
src/main/java/net/swordie/ms/client/jobs/Zero.java
src/main/java/net/swordie/ms/client/jobs/anima/HoYoung.java
src/main/java/net/swordie/ms/client/jobs/anima/Ren.java
src/main/java/net/swordie/ms/client/jobs/anima/Lara.java
src/main/java/net/swordie/ms/client/jobs/cygnus/BlazeWizard.java
src/main/java/net/swordie/ms/client/jobs/cygnus/DawnWarrior.java
src/main/java/net/swordie/ms/client/jobs/cygnus/Mihile.java
src/main/java/net/swordie/ms/client/jobs/cygnus/NightWalker.java
src/main/java/net/swordie/ms/client/jobs/cygnus/ThunderBreaker.java
src/main/java/net/swordie/ms/client/jobs/cygnus/WindArcher.java
src/main/java/net/swordie/ms/client/jobs/flora/Adele.java
src/main/java/net/swordie/ms/client/jobs/flora/Ark.java
src/main/java/net/swordie/ms/client/jobs/flora/Illium.java
src/main/java/net/swordie/ms/client/jobs/flora/Khali.java
src/main/java/net/swordie/ms/client/jobs/jianghu/Lynn.java
src/main/java/net/swordie/ms/client/jobs/jianghu/MoXuan.java
src/main/java/net/swordie/ms/client/jobs/legend/Aran.java
src/main/java/net/swordie/ms/client/jobs/legend/Evan.java
src/main/java/net/swordie/ms/client/jobs/legend/Luminous.java
src/main/java/net/swordie/ms/client/jobs/legend/Mercedes.java
src/main/java/net/swordie/ms/client/jobs/legend/Phantom.java
src/main/java/net/swordie/ms/client/jobs/legend/Shade.java
src/main/java/net/swordie/ms/client/jobs/nova/AngelicBuster.java
src/main/java/net/swordie/ms/client/jobs/nova/Cadena.java
src/main/java/net/swordie/ms/client/jobs/nova/Kain.java
src/main/java/net/swordie/ms/client/jobs/nova/Kaiser.java
src/main/java/net/swordie/ms/client/jobs/resistance/BattleMage.java
src/main/java/net/swordie/ms/client/jobs/resistance/Blaster.java
src/main/java/net/swordie/ms/client/jobs/resistance/Mechanic.java
src/main/java/net/swordie/ms/client/jobs/resistance/WildHunter.java
src/main/java/net/swordie/ms/client/jobs/resistance/Xenon.java
src/main/java/net/swordie/ms/client/jobs/resistance/demon/DemonAvenger.java
src/main/java/net/swordie/ms/client/jobs/resistance/demon/DemonSlayer.java
src/main/java/net/swordie/ms/client/jobs/resistance/demon/Lethe.java
src/main/java/net/swordie/ms/client/jobs/sengoku/Hayato.java
src/main/java/net/swordie/ms/client/jobs/sengoku/Kanna.java
src/main/java/net/swordie/ms/client/jobs/shine/SiaAstelle.java
src/main/java/net/swordie/ms/client/jobs/Job.java
src/main/java/net/swordie/ms/client/jobs/adventurer/Beginner.java
src/main/java/net/swordie/ms/client/jobs/adventurer/warrior/Warrior.java
src/main/java/net/swordie/ms/client/jobs/adventurer/magician/Magician.java
src/main/java/net/swordie/ms/client/jobs/adventurer/archer/Archer.java
src/main/java/net/swordie/ms/client/jobs/adventurer/thief/Thief.java
src/main/java/net/swordie/ms/client/jobs/adventurer/pirate/Pirate.java
src/main/java/net/swordie/ms/client/jobs/legend/Legend.java
src/main/java/net/swordie/ms/client/jobs/resistance/demon/Demon.java
src/main/java/net/swordie/ms/client/jobs/cygnus/Noblesse.java
src/main/java/net/swordie/ms/client/jobs/resistance/Citizen.java
src/main/kotlin/net/swordie/ms/connection/packet/ActorOwner.kt
src/main/java/net/swordie/ms/connection/packet/QuickMoveInfo.java
src/main/java/net/swordie/ms/client/party/Party.java
src/main/kotlin/net/swordie/ms/client/party/PartyMember.kt
src/main/kotlin/net/swordie/ms/client/party/TownPortal.kt
src/main/java/net/swordie/ms/client/User.java
src/main/java/net/swordie/ms/client/Account.java
src/main/java/net/swordie/ms/client/Client.java
src/main/java/net/swordie/ms/client/character/BurningModule.java
src/main/java/net/swordie/ms/client/character/GoldenLeafModule.java
src/main/java/net/swordie/ms/client/character/MaxSlotsModule.java
src/main/java/net/swordie/ms/client/character/hexa/HexaEffects.java
src/main/java/net/swordie/ms/client/character/items/Inventory.java
src/main/kotlin/net/swordie/ms/enums/WorldId.kt
src/main/java/net/swordie/ms/life/drop/HomeFurnishingDrops.java
src/main/java/net/swordie/ms/world/Channel.java
src/main/kotlin/net/swordie/ms/world/WorldType.kt
src/main/java/net/swordie/ms/world/eventlist/RunEntries.java
src/main/java/net/swordie/ms/world/field/Field.java
src/main/java/net/swordie/ms/world/field/instance/Instance.java
src/main/java/net/swordie/ms/world/settings/WorldFeatureService.java
src/main/kotlin/net/swordie/ms/ServerSettings.kt
src/main/kotlin/net/swordie/ms/ServerConstants.kt
src/main/kotlin/net/swordie/ms/client/partyquests/towerofoz/OzPillType.kt
src/main/kotlin/net/swordie/ms/client/soulcollection/BossSoulType.kt
src/main/java/net/swordie/ms/client/jobs/common/SoulSkillHandler.java
src/main/java/net/swordie/ms/client/jobs/common/ICommonSkillHandler.java
src/main/java/net/swordie/ms/loaders/SoulCollectionData.java
src/main/kotlin/net/swordie/ms/world/HeroicEconomy.kt
src/main/kotlin/net/swordie/ms/world/WorldType.kt
src/main/java/net/swordie/ms/client/character/ExceptionalEnchantModule.java
src/main/kotlin/net/swordie/ms/world/WorldConfig.kt
src/main/java/net/swordie/ms/world/settings/WorldFeatureService.java
src/main/java/net/swordie/ms/world/settings/WorldFeatureStore.java
src/main/java/net/swordie/ms/world/field/Field.java
src/main/java/net/swordie/ms/world/field/instance/Instance.java
src/main/java/net/swordie/ms/client/character/union/UnionRaid.java
dev/stubs/HikariStubs.kt
src/main/kotlin/net/swordie/orm/connection/HikariCPDataSource.kt
src/main/java/net/swordie/ms/world/World.java
src/main/java/net/swordie/ms/world/events/BurningEventService.java
src/main/java/net/swordie/ms/client/character/quest/QuestManager.java
src/main/java/net/swordie/ms/scripts/ScriptManagerImpl.java
src/main/java/net/swordie/ms/scripts/ScriptManager.java
"
# SkillConstants reaches into every job class and the skill data structures, so pull those in wholesale.
JAVA_DEPS="$JAVA_DEPS
$(find src/main/java/net/swordie/ms/client/jobs -name '*.java' | sort)
src/main/kotlin/net/swordie/ms/client/character/skills/Skill.kt
src/main/kotlin/net/swordie/ms/client/character/skills/info/SkillInfo.kt
src/main/kotlin/net/swordie/ms/client/character/skills/info/SecondAtomInfo.kt
src/main/java/net/swordie/ms/client/character/runestones/RuneStone.java
src/main/java/net/swordie/ms/life/Summon.java
src/main/java/net/swordie/ms/loaders/SkillData.java
src/main/kotlin/net/swordie/ms/enums/BaseStat.kt
src/main/kotlin/net/swordie/ms/enums/Stat.kt
dev/stubs/JpaStubs.kt
"
export JAVA_DEPS
# Deeper helpers that need OutPacket/Field from the Java-only side; their diagnostics are pre-existing, not this port's.
KNOWN_NOISE="ms/connection/OutPacket.kt ms/connection/InPacket.kt ms/connection/netty/ ms/Server.kt ms/eventlist/ ms/util/Util.kt ms/util/Position.kt ms/util/Rect.kt ms/util/FileTime.kt ms/util/ResetClock.kt ms/connection/db/IdAssigner.kt"
export KNOWN_NOISE

exec sh dev/verify-compile.sh \
    net/swordie/ms/enums \
    net/swordie/ms/enums/customscripts \
    net/swordie/ms/constants \
    net/swordie/ms/constants/questlineconstants \
    net/swordie/ms/constants/lootconstants/common \
    net/swordie/ms/constants/lootconstants/voyage \
    "net/swordie/ms/util/ResetClock.kt:net/swordie/ms/util/FileTime.kt" \
    "net/swordie/ms/util/Util.kt:net/swordie/ms/util/Position.kt:net/swordie/ms/util/Rect.kt" \
    "net/swordie/ms/ServerConstants.kt:net/swordie/ms/ServerSettings.kt:net/swordie/ms/EnvOverrides.kt" \
    "net/swordie/ms/Server.kt:net/swordie/ms/util/ResetClock.kt:net/swordie/ms/util/FileTime.kt:net/swordie/ms/connection/netty/NettyClient.kt" \
    net/swordie/ms/eventlist \
    net/swordie/ms/util/container \
    "net/swordie/ms/connection/db/TrackedObject.kt:net/swordie/ms/connection/db/Saveable.kt:net/swordie/ms/connection/db/UnitOfWork.kt:net/swordie/ms/connection/db/DatabaseException.kt" \
    "net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Packet.kt" \
    "net/swordie/ms/client/character/skills/SkillStat.kt" \
    "net/swordie/ms/handlers/header/OutHeader.kt" \
    net/swordie/ms/loaders/containerclasses \
    "net/swordie/ms/connection/Encodable.kt:net/swordie/ms/client/blacklist/BlackListEntry.kt:net/swordie/ms/client/blacklist/BlackListTabType.kt:net/swordie/ms/client/blacklist/BlackListResult.kt:net/swordie/ms/client/blacklist/BlackListRequest.kt:net/swordie/ms/client/dailies/AccountDailyEntries.kt:net/swordie/ms/client/dailies/ContentReset.kt:net/swordie/ms/life/drop/DropInfo.kt:net/swordie/ms/connection/db/TrackedObject.kt:net/swordie/ms/connection/db/Saveable.kt:net/swordie/ms/connection/db/UnitOfWork.kt:net/swordie/ms/connection/db/DatabaseException.kt:net/swordie/ms/enums/DailyEntry.kt:net/swordie/ms/constants/QuestConstants.kt:net/swordie/ms/util/Util.kt:dev/stubs/JpaStubs.kt:dev/stubs/HikariStubs.kt:net/swordie/orm/connection/HikariCPDataSource.kt:net/swordie/orm/migration/DatabaseSetup.kt:net/swordie/ms/EnvOverrides.kt:net/swordie/ms/ServerConstants.kt" \
    "net/swordie/ms/loaders/containerclasses/familiarcodex/BadgeInfo.kt:net/swordie/ms/loaders/containerclasses/familiarcodex/FamiliarInfo.kt" \
    "net/swordie/ms/loaders/containerclasses/MobSkillInfo.kt:net/swordie/ms/client/character/skills/AreaDotRect.kt:net/swordie/ms/client/character/skills/BypassCooldownCheckType.kt:net/swordie/ms/client/character/skills/SkillUseSource.kt:net/swordie/ms/client/character/skills/Core.kt:net/swordie/ms/client/character/skills/PsychicArea.kt:net/swordie/ms/life/npc/NpcScriptInfo.kt:net/swordie/ms/life/mob/skill/MobSkillStat.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Packet.kt" \
    "net/swordie/ms/connection/db/converters/FileTimeConverter.kt" \
    "net/swordie/ms/world/field/DebuffObject.kt:net/swordie/ms/world/field/FieldCustom.kt:net/swordie/ms/world/field/FieldInstanceType.kt" \
    "net/swordie/ms/life/npc/NpcMessageType.kt:net/swordie/ms/life/npc/PlacedNpcTemplate.kt:net/swordie/ms/life/npc/RemovedNpcTemplate.kt:net/swordie/ms/life/npc/ScreenInfo.kt" \
    "net/swordie/ms/client/friend/FriendType.kt:net/swordie/ms/client/friend/FriendRecord.kt:net/swordie/ms/client/friend/FriendshipPair.kt:net/swordie/ms/client/friend/FriendshipRingRecord.kt" \
    "net/swordie/ms/life/mob/skill/FieldSkillID.kt:net/swordie/ms/life/mob/skill/MobSkillStat.kt:net/swordie/ms/life/mob/skill/CallSkillWithData.kt:net/swordie/ms/life/mob/skill/ShootingMoveStat.kt" \
    "net/swordie/ms/world/field/obstacleatom/ObstacleInRowInfo.kt:net/swordie/ms/world/field/obstacleatom/ObstacleDiagonalInfo.kt:net/swordie/ms/world/field/obstacleatom/ObstacleRadianInfo.kt" \
    "net/swordie/ms/client/character/skills/info/SkillUseInfo.kt:net/swordie/ms/client/character/skills/info/SecondAtomInfo.kt:net/swordie/ms/util/Position.kt:net/swordie/ms/util/Rect.kt:net/swordie/ms/jwzlib" \
    "net/swordie/webapi/site/SiteConfig.kt:net/swordie/webapi/site/LogTail.kt:net/swordie/webapi/site/News.kt" \
    "net/swordie/webapi/ServiceKey.kt:net/swordie/webapi/TrustedProxies.kt:net/swordie/webapi/WebTls.kt" \
    "net/swordie/ms/life/mob/boss/lucid/Butterfly.kt:net/swordie/ms/life/mob/boss/lucid/ButterflyActionType.kt:net/swordie/ms/life/mob/boss/lucid/ButterflyType.kt:net/swordie/ms/life/mob/boss/lucid/FairyDust.kt:net/swordie/ms/life/mob/boss/lucid/LucidSkillType.kt:net/swordie/ms/life/mob/boss/lucid/LucidDreamBubble.kt" \
    "net/swordie/ms/world/shop/cashshop/CashShopCategory.kt:net/swordie/ms/world/shop/cashshop/CashShopLists.kt" \
    "net/swordie/ms/client/character/events/EventBossEncounters.kt:net/swordie/ms/client/character/events/TeraObjective.kt" \
    "net/swordie/ms/client/character/events/EventBossClear.kt:net/swordie/ms/client/character/events/CreationEvidence.kt:net/swordie/ms/client/character/events/AccountRecords.kt" \
    "net/swordie/ms/world/events/ActionResult.kt:net/swordie/ms/world/events/RunPhase.kt:net/swordie/ms/world/events/RewardChoice.kt:net/swordie/ms/world/events/EventRunContract.kt:net/swordie/ms/world/events/Track.kt:net/swordie/ms/world/events/RunDraft.kt:net/swordie/ms/world/events/BurningEventRun.kt" \
    "net/swordie/ms/client/character/skills/vmatrix/SpecialNodeCondition.kt:net/swordie/ms/client/character/skills/vmatrix/SpecialNodeWindow.kt" \
    "net/swordie/ms/client/jobs/common/StackTickClock.kt:net/swordie/ms/client/jobs/legend/Foxlights.kt:net/swordie/ms/client/jobs/resistance/JaguarFlag.kt" \
    "net/swordie/ms/client/party/PartyAnswer.kt:net/swordie/ms/client/partyquests/towerofoz/OzPillType.kt:net/swordie/ms/client/rankings/RankingType.kt" \
    "net/swordie/ms/client/social/miniroom/MiniRoomType.kt:net/swordie/ms/client/social/miniroom/gameroom/GameKindType.kt:net/swordie/ms/client/soulcollection/BossSoulType.kt:net/swordie/ms/client/trunk/TrunkType.kt:net/swordie/ms/client/ResetType.kt" \
    "net/swordie/ms/client/character/achievement/AchievementState.kt:net/swordie/ms/client/character/achievement/AchievementMedalState.kt:net/swordie/ms/client/character/achievement/AchievementManager.kt:net/swordie/ms/client/minigames/monsterpyramid/MonsterPyramid.kt:net/swordie/ms/client/surprisemission/SurpriseMissionRewards.kt:net/swordie/ms/client/quicktimeevent/ArrowInput.kt:net/swordie/ms/client/character/quest/progress/QuestValueRequirement.kt:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/connection/packet/potential/PotentialRpcResultType.kt:net/swordie/ms/world/mesomarket/MesoMarketStatus.kt:net/swordie/ms/world/mesomarket/MesoMarketView.kt:net/swordie/ms/life/mob/boss/will/NarrowWebType.kt:net/swordie/ms/world/field/fieldeffect/IllustrationLayer.kt:net/swordie/ms/world/WorldType.kt" \
    "net/swordie/ms/client/character/skills/atom/secondatom/secondatomstate/SecondAtomStateModule.kt:net/swordie/ms/client/character/skills/atom/secondatom/secondatomstate/SecondAtomStateType.kt:net/swordie/ms/client/character/skills/atom/secondatom/secondatomstate/ISecondAtomState.kt:net/swordie/ms/client/character/skills/atom/secondatom/secondatomstate/SecondAtomChaseUser.kt:src/main/java/net/swordie/ms/client/character/skills/atom/secondatom/SecondAtom.java" \
    "net/swordie/ms/loaders/ItemSearch.kt" \
    "net/swordie/ms/world/events/RewardKey.kt:net/swordie/ms/world/events/Track.kt:net/swordie/ms/world/events/EventRunContract.kt" \
    "net/swordie/ms/world/events/RunOverrideStore.kt" \
    "net/swordie/ms/handlers/user/GameUserRpc.kt" \
    "net/swordie/ms/world/settings/WorldInventory.kt:net/swordie/ms/world/registry/WorldRecord.kt:net/swordie/ms/world/WorldConfig.kt:net/swordie/ms/world/registry/WorldRegistryStore.kt" \
    "net/swordie/ms/client/character/HeroicGiftTransaction.kt:src/main/java/net/swordie/ms/client/character/HeroicGiftClaims.java" \
    "net/swordie/ms/life/mob/V271MobStat.kt:net/swordie/ms/life/mob/MobStat.kt" \
    "net/swordie/ms/loaders/containerclasses/mobcollection/MobCollectionGroup.kt:net/swordie/ms/loaders/containerclasses/mobcollection/MobCollectionMob.kt:net/swordie/ms/util/container/Tuple.kt" \
    "net/swordie/ms/scripts/ScriptMemory.kt:net/swordie/ms/life/npc/NpcScriptInfo.kt:net/swordie/ms/life/npc/NpcMessageType.kt" \
    "net/swordie/ms/life/movement/MovePathAttribute.kt" \
    "net/swordie/ms/loaders/WzValues.kt:net/swordie/ms/jwzlib" \
    "net/swordie/ms/world/events/BurningEventRefusal.kt:net/swordie/ms/world/events/RunDraft.kt:net/swordie/ms/world/events/Track.kt:src/main/java/net/swordie/ms/world/events/RunRewards.java" \
    "net/swordie/ms/client/character/chair/CustomChairType.kt" \
    "net/swordie/ms/loaders/RewardDisplayData.kt:net/swordie/ms/util/container" \
    "net/swordie/ms/client/guild/result/GuildType.kt" \
    "net/swordie/ms/life/movement/MovementBase.kt:net/swordie/ms/life/movement/Movement.kt:net/swordie/ms/life/movement/MovementNormal.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/life/Life.java" \
    "net/swordie/ms/loaders/containerclasses/CustomChairInfo.kt:net/swordie/ms/client/character/chair/CustomChairType.kt" \
    "net/swordie/ms/loaders/containerclasses/monsterdefense/MonsterDefenseInfo.kt:net/swordie/ms/loaders/containerclasses/monsterdefense/MonsterDefenseMobGenInfo.kt:net/swordie/ms/loaders/containerclasses/monsterdefense/MonsterDefenseWaveInfo.kt" \
    "net/swordie/ms/world/field/instance/instancehelper/boss/GuardianAngelSlimeData.kt:net/swordie/ms/util/Rect.kt" \
    "net/swordie/ms/handlers/user/MakingSkillItem.kt" \
    "net/swordie/ms/client/AccountCash.kt:src/main/java/net/swordie/ms/client/Account.java:net/swordie/ms/constants/ServerFeatures.kt" \
    "net/swordie/ms/client/character/scene/EffectInfo.kt:net/swordie/ms/enums/SceneType.kt" \
    "net/swordie/ms/client/character/CharState.kt:src/main/java/net/swordie/ms/client/character/Char.java" \
    "net/swordie/ms/world/registry/WorldNames.kt:net/swordie/ms/world/registry/WorldRecord.kt:net/swordie/ms/enums/WorldId.kt:net/swordie/ms/world/WorldConfig.kt" \
    "net/swordie/ms/world/events/EventSetting.kt:net/swordie/ms/world/events/Track.kt:net/swordie/ms/world/events/RunPhase.kt:net/swordie/ms/world/events/EventRunContract.kt" \
    "net/swordie/ms/client/character/skills/temp/DiceStat.kt:net/swordie/ms/enums/BaseStat.kt" \
    "net/swordie/ms/loaders/containerclasses/mobcollection/MobCollectionRegion.kt:net/swordie/ms/loaders/containerclasses/mobcollection/MobCollectionSession.kt:net/swordie/ms/loaders/containerclasses/mobcollection/MobCollectionMob.kt:net/swordie/ms/loaders/containerclasses/mobcollection/MobCollectionClearQuest.kt:src/main/kotlin/net/swordie/ms/loaders/containerclasses/mobcollection/MobCollectionGroup.kt" \
    "net/swordie/ms/world/gach/GachaponInfo.kt" \
    "net/swordie/ms/client/character/damage/Rand32.kt" \
    "net/swordie/ms/client/character/quest/QuestRecordOrder.kt" \
    "net/swordie/ms/loaders/containerclasses/monsterdefense/MonsterDefenseWaveInfo.kt:net/swordie/ms/loaders/containerclasses/monsterdefense/MonsterDefenseMobGenInfo.kt" \
    "net/swordie/ms/loaders/containerclasses/mobcollection/MobCollectionMob.kt:net/swordie/ms/loaders/containerclasses/mobcollection/MobCollectionSession.kt:src/main/kotlin/net/swordie/ms/loaders/containerclasses/mobcollection/MobCollectionGroup.kt" \
    "net/swordie/ms/client/character/emoticons/Emoticon.kt" \
    "net/swordie/ms/client/character/keys/Keymapping.kt:net/swordie/ms/connection/db/TrackedObject.kt:net/swordie/ms/connection/db/Saveable.kt:net/swordie/ms/connection/db/UnitOfWork.kt:net/swordie/orm/connection/HikariCPDataSource.kt:net/swordie/orm/migration/DatabaseSetup.kt:net/swordie/ms/EnvOverrides.kt:net/swordie/ms/ServerConstants.kt" \
    "net/swordie/ms/life/android/AndroidEmote.kt:net/swordie/ms/enums/AndroidEmoteType.kt" \
    "net/swordie/ms/loaders/containerclasses/achievement/AchievementInfo.kt" \
    "net/swordie/ms/client/character/items/MemorialFlameInfo.kt:src/main/java/net/swordie/ms/client/character/items/Equip.java:src/main/kotlin/net/swordie/ms/client/character/items/Item.kt:net/swordie/ms/connection/Encodable.kt" \
    "net/swordie/ms/client/character/BurnType.kt:net/swordie/ms/constants/ServerFeatures.kt" \
    "net/swordie/ms/life/drop/CubeDrops.kt:net/swordie/ms/life/drop/DropInfo.kt:net/swordie/ms/constants/FeatureValues.kt:net/swordie/ms/constants/ServerFeatures.kt" \
    "net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt" \
    "net/swordie/ms/client/character/DeathCountMaps.kt:net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt" \
    "net/swordie/ms/handlers/user/SkillUseUnlock.kt:net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt" \
    "net/swordie/ms/life/mob/BossAppear.kt:net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt" \
    "net/swordie/ms/life/mob/MobEnterTags.kt:net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt" \
    "net/swordie/ms/life/drop/AllClassDrops.kt:net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt" \
    "net/swordie/ms/world/auction:src/main/kotlin/net/swordie/ms/client/character/items/Item.kt" \
    "net/swordie/ms/client/character/HeroicMonsterCollectionCatalog.kt:net/swordie/ms/client/character/HeroicMonsterblooms.kt:net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt" \
    "net/swordie/ms/world/shop/RechargePrices.kt:net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt:net/swordie/ms/ServerSettings.kt:net/swordie/ms/EnvOverrides.kt" \
    "net/swordie/ms/client/character/quest/requirement/QuestStartMinStatRequirement.kt:net/swordie/ms/client/character/quest/requirement/QuestStartUnionLevelRequirement.kt:net/swordie/ms/enums/Stat.kt:src/main/java/net/swordie/ms/client/character/union/Union.java:src/main/java/net/swordie/ms/client/Account.java" \
    "net/swordie/ms/client/character/quest/requirement/QuestStartMaxLevelRequirement.kt:net/swordie/ms/client/character/quest/requirement/QuestWorldRequirement.kt:net/swordie/ms/client/character/quest/requirement/QuestStartRequirement.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/loaders/DatSerializable.kt:src/main/java/net/swordie/ms/world/World.java:net/swordie/ms/enums/WorldId.kt" \
    "net/swordie/ms/client/character/quest/requirement/QuestStartMarriageRequirement.kt:net/swordie/ms/client/character/quest/requirement/QuestStartRequirement.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/requirement/QuestStartItemRequirement.kt:net/swordie/ms/client/character/quest/requirement/QuestStartRequirement.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/requirement/QuestStartJobRequirement.kt:net/swordie/ms/client/character/quest/requirement/QuestStartRequirement.kt:net/swordie/ms/constants/QuestConstants.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/quest/QuestManager.java:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/requirement/QuestStartCompletionRequirement.kt:net/swordie/ms/client/character/quest/requirement/QuestStartRequirement.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/quest/QuestManager.java:src/main/java/net/swordie/ms/client/character/BossUiAccess.java:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/requirement/QuestSkillRequirement.kt:net/swordie/ms/client/character/quest/requirement/QuestStartRequirement.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/Professions.java:net/swordie/ms/client/character/skills/Skill.kt:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/requirement/QuestEquipRequirement.kt:net/swordie/ms/client/character/quest/requirement/QuestStartRequirement.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/items/Inventory.java:net/swordie/ms/client/character/items/Item.kt:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/requirement/QuestTimeRequirement.kt:net/swordie/ms/client/character/quest/requirement/QuestStartRequirement.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/util/ResetClock.kt:net/swordie/ms/util/FileTime.kt:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/requirement/QuestPetRequirement.kt:net/swordie/ms/client/character/quest/requirement/QuestStartRequirement.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/life/pet/Pet.kt:src/main/java/net/swordie/ms/client/character/items/PetItem.java:net/swordie/ms/loaders/DatSerializable.kt:src/main/java/net/swordie/ms/connection/packet/UserLocal.java:net/swordie/ms/world/field/VanishPetFields.kt:src/main/java/net/swordie/ms/loaders/containerclasses/PetInfo.java" \
    "net/swordie/ms/client/character/quest/requirement/QuestRecordRequirement.kt:net/swordie/ms/client/character/quest/requirement/QuestStartRequirement.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/quest/Quest.java:src/main/java/net/swordie/ms/client/character/quest/QuestManager.java:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/progress:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/connection/db/TrackedObject.kt:net/swordie/ms/connection/db/Saveable.kt:net/swordie/ms/connection/db/UnitOfWork.kt:net/swordie/ms/connection/db/DatabaseException.kt:net/swordie/ms/connection/db/IdAssigner.kt:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/reward/QuestExpReward.kt:net/swordie/ms/client/character/quest/reward/QuestMoneyReward.kt:net/swordie/ms/client/character/quest/reward/QuestReward.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/reward/QuestPopReward.kt:net/swordie/ms/client/character/quest/reward/QuestReward.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/enums/Stat.kt:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/reward/QuestSpReward.kt:net/swordie/ms/client/character/quest/reward/QuestReward.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/reward/QuestBuffItemReward.kt:net/swordie/ms/client/character/quest/reward/QuestReward.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/items/ItemBuffs.java:src/main/java/net/swordie/ms/client/character/skills/temp/TemporaryStatManager.java:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/reward/QuestExpTableReward.kt:net/swordie/ms/client/character/quest/reward/QuestReward.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/reward/QuestTraitExpReward.kt:net/swordie/ms/client/character/quest/reward/QuestReward.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/enums/Stat.kt:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/reward/QuestPetReward.kt:net/swordie/ms/client/character/quest/reward/QuestReward.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/items/PetItem.java:net/swordie/ms/life/pet/Pet.kt:net/swordie/ms/life/pet/PetSkill.kt:net/swordie/ms/enums/InventoryOperation.kt:src/main/java/net/swordie/ms/connection/packet/WvsContext.java:src/main/java/net/swordie/ms/connection/packet/UserLocal.java:net/swordie/ms/world/field/VanishPetFields.kt:src/main/java/net/swordie/ms/loaders/containerclasses/PetInfo.java:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/reward/QuestSkillReward.kt:net/swordie/ms/client/character/quest/reward/QuestReward.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/client/character/skills/Skill.kt:src/main/java/net/swordie/ms/loaders/SkillData.java:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/reward/QuestStateReward.kt:net/swordie/ms/client/character/quest/reward/QuestReward.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/quest/Quest.java:src/main/java/net/swordie/ms/client/character/quest/QuestManager.java:net/swordie/ms/enums/QuestStatus.kt:src/main/java/net/swordie/ms/loaders/QuestData.java:net/swordie/ms/connection/packet/model/MessagePacket.kt:src/main/java/net/swordie/ms/connection/packet/WvsContext.java:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/util/FileTime.kt:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/reward/QuestRecordReward.kt:net/swordie/ms/client/character/quest/reward/QuestReward.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/quest/Quest.java:src/main/java/net/swordie/ms/client/character/quest/QuestManager.java:net/swordie/ms/constants/QuestConstants.kt:src/main/java/net/swordie/ms/loaders/QuestData.java:net/swordie/ms/connection/packet/model/MessagePacket.kt:src/main/java/net/swordie/ms/connection/packet/WvsContext.java:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/reward/QuestItemReward.kt:net/swordie/ms/client/character/quest/reward/QuestReward.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/client/character/items/Item.kt:net/swordie/ms/constants/ItemConstants.kt:src/main/java/net/swordie/ms/loaders/ItemData.java:src/main/java/net/swordie/ms/client/character/avatar/AvatarData.java:src/main/java/net/swordie/ms/client/character/avatar/AvatarLook.java:net/swordie/ms/util/FileTime.kt:net/swordie/ms/loaders/DatSerializable.kt" \
    "net/swordie/ms/client/character/quest/StellarHold.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/quest/QuestManager.java:src/main/java/net/swordie/ms/client/character/ClassQuestSetupModule.java" \
    "net/swordie/ms/client/character/quest/QuestMapTags.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt:net/swordie/ms/ServerSettings.kt:net/swordie/ms/EnvOverrides.kt:net/swordie/ms/world/field/MapTaggedObject.kt:src/main/java/net/swordie/ms/connection/packet/MapLoadable.java:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Packet.kt" \
    "net/swordie/ms/client/character/quest/QuestTransferPortals.kt:net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt:net/swordie/ms/ServerSettings.kt:net/swordie/ms/EnvOverrides.kt:src/main/java/net/swordie/ms/world/field/Field.java:src/main/java/net/swordie/ms/loaders/containerclasses/FieldInfo.java:net/swordie/ms/world/field/Portal.kt:net/swordie/ms/world/field/PortalType.kt" \
    "net/swordie/ms/client/character/quest/GmsRecordIds.kt:src/main/java/net/swordie/ms/client/character/quest/Quest.java:net/swordie/ms/client/character/quest/QuestNpcVisibility.kt:src/main/java/net/swordie/ms/client/character/home/HomeEpisodes.java:src/main/java/net/swordie/ms/loaders/QuestData.java:src/main/java/net/swordie/ms/loaders/containerclasses/QuestInfo.java:net/swordie/ms/enums/QuestStatus.kt:net/swordie/ms/ServerConstants.kt:net/swordie/ms/ServerSettings.kt:net/swordie/ms/EnvOverrides.kt:net/swordie/ms/loaders/DataTable.kt" \
    "net/swordie/ms/client/character/quest/StarForceQuestModule.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/quest/Quest.java:src/main/java/net/swordie/ms/client/character/quest/QuestManager.java:net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt:net/swordie/ms/ServerSettings.kt:net/swordie/ms/EnvOverrides.kt:net/swordie/ms/connection/packet/model/MessagePacket.kt:src/main/java/net/swordie/ms/connection/packet/WvsContext.java:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Packet.kt" \
    "net/swordie/ms/client/character/quest/DailyHuntQuest.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/quest/Quest.java:src/main/java/net/swordie/ms/client/character/quest/QuestManager.java:src/main/java/net/swordie/ms/loaders/QuestData.java:src/main/java/net/swordie/ms/loaders/containerclasses/QuestInfo.java:src/main/java/net/swordie/ms/scripts/ScriptManagerImpl.java:net/swordie/ms/scripts/ScriptType.kt:net/swordie/ms/util/ResetClock.kt:net/swordie/ms/util/FileTime.kt:net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt:net/swordie/ms/ServerSettings.kt:net/swordie/ms/EnvOverrides.kt" \
    "net/swordie/ms/client/character/quest/QuietQuests.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/quest/Quest.java:src/main/java/net/swordie/ms/client/character/quest/QuestManager.java:src/main/java/net/swordie/ms/scripts/ScriptManagerImpl.java:src/main/java/net/swordie/ms/loaders/containerclasses/FieldInfo.java:net/swordie/ms/ext/ServerHooks.kt:net/swordie/ms/ext/ServerExtension.kt:net/swordie/ms/life/movement:net/swordie/ms/handlers/executors:dev/stubs/GuavaStubs.kt:net/swordie/ms/scripts/ScriptType.kt:net/swordie/ms/util/Position.kt:src/main/java/net/swordie/ms/world/field/Field.java:net/swordie/ms/world/field/Portal.kt:src/main/java/net/swordie/ms/connection/packet/WvsContext.java:net/swordie/ms/connection/packet/model/MessagePacket.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Packet.kt" \
    "net/swordie/ms/client/character/quest:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/quest/Quest.java:src/main/java/net/swordie/ms/client/character/quest/QuestManager.java:net/swordie/ms/loaders/DataTable.kt:src/main/java/net/swordie/ms/loaders/QuestData.java:src/main/java/net/swordie/ms/loaders/containerclasses/QuestInfo.java:src/main/java/net/swordie/ms/life/npc/Npc.java:src/main/java/net/swordie/ms/life/Life.java:net/swordie/ms/enums/QuestStatus.kt:src/main/java/net/swordie/ms/world/field/Field.java:src/main/java/net/swordie/ms/world/World.java:src/main/java/net/swordie/ms/world/Channel.java:src/main/java/net/swordie/ms/world/field/instance/Instance.java:src/main/java/net/swordie/ms/connection/packet/WvsContext.java:net/swordie/ms/connection/packet/model/MessagePacket.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Packet.kt:net/swordie/ms/ServerConstants.kt:net/swordie/ms/ServerSettings.kt:net/swordie/ms/EnvOverrides.kt" \
    "net/swordie/ms/life/drop/SpellTraceDrops.kt:net/swordie/ms/life/drop/CubeDrops.kt:net/swordie/ms/life/drop/DropInfo.kt:net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt:net/swordie/ms/ServerSettings.kt:net/swordie/ms/EnvOverrides.kt:net/swordie/ms/constants/FeatureValues.kt:net/swordie/ms/constants/ServerFeatures.kt:dev/stubs/JpaStubs.kt" \
    "net/swordie/ms/life/SummonNode.kt:net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt:net/swordie/ms/ServerSettings.kt:net/swordie/ms/EnvOverrides.kt:net/swordie/ms/client/character/skills/info/SkillInfo.kt:src/main/java/net/swordie/ms/loaders/SkillData.java" \
    "net/swordie/ms/life/drop/RareDropEffect.kt:net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt:net/swordie/ms/ServerSettings.kt:net/swordie/ms/EnvOverrides.kt" \
    "net/swordie/ms/life/drop/MesoDrops.kt:net/swordie/ms/life/drop/DropInfo.kt:net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/ServerConstants.kt:net/swordie/ms/ServerSettings.kt:net/swordie/ms/EnvOverrides.kt:dev/stubs/JpaStubs.kt:net/swordie/ms/EnvOverrides.kt" \
    "net/swordie/ms/life/drop/EquipCatalogDrops.kt:net/swordie/ms/life/drop/EquipDropCatalog.kt:net/swordie/ms/life/drop/DropInfo.kt:net/swordie/ms/loaders/DataTable.kt:net/swordie/ms/constants/FeatureValues.kt:net/swordie/ms/constants/ServerFeatures.kt:src/main/java/net/swordie/ms/client/character/items/EquipDropFilter.java:src/main/java/net/swordie/ms/client/character/Char.java" \
    "net/swordie/ms/world/field/bosses/gollux/FallingCatcher.kt:net/swordie/ms/util/Position.kt" \
    "net/swordie/ms/world/HeroicEconomy.kt:net/swordie/ms/world/WorldType.kt" \
    "net/swordie/ms/client/character/AccountLedger.kt:src/main/java/net/swordie/ms/client/character/SwordieCoinRewards.java" \
    "net/swordie/ms/client/character/MonsterParkMedals.kt:src/main/java/net/swordie/ms/client/character/Char.java:net/swordie/ms/util/ResetClock.kt" \
    "net/swordie/ms/client/character/emoticons/EmoticonType.kt" \
    "net/swordie/ms/client/character/info/ZeroInfoFlag.kt" \
    "net/swordie/ms/life/mob/boss/will/WillSkillType.kt" \
    "net/swordie/ms/world/field/PortalType.kt" \
    "net/swordie/ms/world/registry/WorldRecord.kt:net/swordie/ms/world/WorldConfig.kt:net/swordie/ms/world/WorldType.kt" \
    "net/swordie/ms/life/mob/boss/demian/sword/DemianFlyingSwordNodeType.kt:net/swordie/ms/life/mob/boss/demian/sword/DemianFlyingSwordType.kt:net/swordie/ms/life/mob/boss/demian/sword/DemianFlyingSwordPathIdx.kt:net/swordie/ms/life/mob/boss/demian/stigma/StigmaDeliveryType.kt" \
    "net/swordie/ms/world/events/SettingChange.kt:net/swordie/ms/world/events/RunOverrideStore.kt" \
    "net/swordie/ms/loaders/FinalAttackData.kt:src/main/kotlin/net/swordie/ms/loaders/DataTable.kt" \
    "net/swordie/ms/world/field/instance/instancehelper/quests/ProtectSurlInstanceHelper.kt:net/swordie/ms/world/field/instance/instancehelper/quests/PygmyGrassInstanceHelper.kt:src/main/java/net/swordie/ms/world/field/instance/instancehelper/quests/HoldFieldInstanceHelper.java:src/main/java/net/swordie/ms/world/field/instance/instancehelper/InstanceHelper.java:src/main/java/net/swordie/ms/world/field/instance/instancehelper/InstanceEvents.java" \
    "net/swordie/ms/client/character/skills/temp/TwoStateTemporaryStat.kt:src/main/kotlin/net/swordie/ms/client/character/skills/temp/TemporaryStatBase.kt" \
    "net/swordie/ms/client/character/commands/PlayerCommand.kt:net/swordie/ms/client/character/commands/ICommand.kt" \
    "net/swordie/ms/client/character/EventGifts.kt:net/swordie/ms/enums/FirstEnterRewardType.kt:src/main/java/net/swordie/ms/client/character/FirstEnterReward.java:src/main/java/net/swordie/ms/client/character/Char.java" \
    "net/swordie/ms/client/character/skills/atom/forceatom/GuideForceAtomInfo.kt:net/swordie/ms/client/character/skills/atom/forceatom/ForceAtomCollisionInfo.kt:net/swordie/ms/util/Position.kt:net/swordie/ms/util/Rect.kt" \
    "net/swordie/ms/connection/packet/ActorNote.kt:net/swordie/ms/connection/packet/ActorOwner.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Packet.kt:src/main/java/net/swordie/ms/client/character/Char.java" \
    "net/swordie/ms/client/character/items/UnicubeRoll.kt:net/swordie/ms/client/character/items/VioletCubeChoice.kt:src/main/java/net/swordie/ms/client/character/items/Equip.java:src/main/kotlin/net/swordie/ms/client/character/items/Item.kt:net/swordie/ms/connection/Encodable.kt" \
    "net/swordie/ms/world/mesomarket/MesoMarketType.kt:net/swordie/ms/loaders/containerclasses/achievement/AchievementMission.kt:net/swordie/ms/client/character/achievement/AchievementType.kt" \
    "net/swordie/ms/client/character/commerce/voyage/VoyageFieldInfo.kt:net/swordie/ms/client/character/commerce/voyage/voyagefield/VoyageFieldType.kt:net/swordie/ms/life/mob/MobAppearType.kt:net/swordie/ms/client/friend/FriendFlag.kt" \
    "net/swordie/ms/connection/packet/BountyHuntPacket.kt:net/swordie/ms/connection/packet/ItemRentalPacket.kt:net/swordie/ms/connection/packet/LuxeSaunaPacket.kt:net/swordie/ms/connection/packet/GuardCastlePacket.kt:net/swordie/ms/connection/packet/NewPyramidPool.kt:net/swordie/ms/handlers/header/OutHeader.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Packet.kt" \
    "net/swordie/ms/connection/packet/NpcNoticePacket.kt:net/swordie/ms/connection/packet/InGameDirectionMode.kt:net/swordie/ms/connection/packet/ClaimResult.kt:net/swordie/ms/connection/packet/MissionGuideRequest.kt:net/swordie/ms/connection/InPacket.kt:net/swordie/ms/handlers/header/OutHeader.kt" \
    "net/swordie/ms/connection/packet/RewardDisplayPacket.kt:net/swordie/ms/eventlist/RewardDisplay.kt:net/swordie/ms/handlers/header/OutHeader.kt" \
    "net/swordie/ms/client/character/skills/debuff/DebuffInfo.kt:net/swordie/ms/world/field/fieldeffect/GreyFieldType.kt:net/swordie/ms/client/character/commerce/voyage/voyagefield/VoyageFieldType.kt:net/swordie/ms/client/character/info/FreezeHotEventInfo.kt:net/swordie/ms/connection/OutPacket.kt" \
    "net/swordie/ms/loaders/IOHelper.kt:net/swordie/ms/loaders/ItemDescText.kt:net/swordie/ms/scripts/ScriptType.kt:net/swordie/ms/world/registry/WorldRefusal.kt" \
    "net/swordie/ms/connection/packet/beauty/BeautyAlbumMessage.kt:net/swordie/ms/client/character/hexa/HexaMessage.kt:net/swordie/ms/client/character/hexa/HexaOperation.kt:net/swordie/ms/connection/OutPacket.kt" \
    "net/swordie/ms/client/character/erdalink/ErdaLinkStone.kt:net/swordie/ms/connection/db/TrackedObject.kt:net/swordie/ms/connection/db/Saveable.kt:net/swordie/ms/connection/db/UnitOfWork.kt:net/swordie/ms/connection/db/DatabaseException.kt" \
    "net/swordie/ms/connection/packet/field/kaling/KalingResultType.kt:net/swordie/ms/connection/packet/field/kaling/QiongqiResultType.kt:net/swordie/ms/connection/packet/field/kaling/HundunResultType.kt:net/swordie/ms/connection/packet/field/kaling/KalingFlameEventType.kt:net/swordie/ms/connection/packet/field/kaling/SeasonPickType.kt:net/swordie/ms/connection/packet/field/kaling/TaowuEventType.kt:net/swordie/ms/connection/packet/field/kalos/KalosResultType.kt:net/swordie/ms/connection/packet/field/slime/GuardianSlimeType.kt" \
    "net/swordie/ms/world/gach/result/GachaponDlgType.kt:net/swordie/ms/world/gach/result/GachaponOpenType.kt:net/swordie/ms/world/gach/result/GachaponRequestType.kt:net/swordie/ms/world/gach/result/GachaponResult.kt" \
    "net/swordie/ms/client/character/monsterbattle/MonsterBattleMobInfo.kt:net/swordie/ms/client/character/monsterbattle/MonsterBattleRankInfo.kt:net/swordie/ms/client/character/monsterbattle/MonsterBattleLadder.kt:net/swordie/ms/client/character/commands/Command.kt:net/swordie/ms/enums/AccountType.kt" \
    "net/swordie/ms/life/mob/boss/will/DestroyDimensionInfo.kt:net/swordie/ms/life/mob/boss/will/StrikeInfo.kt:net/swordie/ms/util/Position.kt:net/swordie/ms/util/Rect.kt" \
    "net/swordie/ms/handlers/life/MobAttackMobRequest.kt:net/swordie/ms/connection/InPacket.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Packet.kt" \
    "net/swordie/ms/connection/packet/MobSkillAttackInfo.kt:net/swordie/ms/util/Position.kt:net/swordie/ms/util/Rect.kt" \
    "net/swordie/ms/client/character/skills/atom/secondatom/secondatomstate/SecondAtomStateType.kt:net/swordie/ms/connection/packet/potential/PotentialRpcResultCode.kt:net/swordie/ms/connection/packet/potential/PotentialRpcField.kt:net/swordie/ms/client/minigames/castlecolumn/CastleColumnUpdateType.kt:net/swordie/ms/life/mob/boss/verushilla/SkullDeathCountType.kt:net/swordie/ms/life/mob/boss/verushilla/VerusHillaFieldType.kt:net/swordie/ms/world/field/bosses/gollux/GolluxMiniMapFieldClearType.kt" \
    "net/swordie/ms/client/character/commerce/vessel/VesselType.kt:net/swordie/ms/client/character/commerce/voyage/VoyageInfoType.kt:net/swordie/ms/client/character/commerce/voyage/VoyageRequestType.kt:net/swordie/ms/client/character/commerce/voyage/VoyageRouteType.kt:net/swordie/ms/client/character/dailies/DailyType.kt:net/swordie/ms/client/character/runestones/RuneStoneAckType.kt:net/swordie/ms/client/character/achievement/AchievementCheckValueType.kt:net/swordie/ms/client/character/achievement/AchievementType.kt" \
    "net/swordie/ms/world/auction/AuctionType.kt:net/swordie/ms/loaders/containerclasses/mobcollection/MobCollectionClearQuest.kt:net/swordie/ms/connection/packet/beauty/BeautyAlbumMode.kt:net/swordie/ms/client/character/damage/DamageSkinType.kt:net/swordie/ms/connection/packet/LoginWorldType.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Packet.kt" \
    "net/swordie/ms/client/character/cards/CharacterCard.kt:net/swordie/ms/client/character/cards/MonsterBookInfo.kt:net/swordie/ms/constants/ItemConstants.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Packet.kt:net/swordie/ms/util/Position.kt:net/swordie/ms/util/Rect.kt" \
    "net/swordie/ms/client/character/familiar/FamiliarBadgeInfo.kt:net/swordie/ms/client/character/familiar/FamiliarCodexUpdateMask.kt:net/swordie/ms/client/character/familiar/FamiliarModifiedMask.kt:net/swordie/ms/client/character/familiar/FamiliarModifiedType.kt:net/swordie/ms/client/character/familiar/FamiliarSkillTarget.kt" \
    "net/swordie/ms/client/guild/GuildEmblemImage.kt:net/swordie/ms/client/guild/GuildPermission.kt:net/swordie/ms/client/guild/bbs/GuildBBSType.kt:net/swordie/ms/client/guild/result/GuildRequestType.kt:net/swordie/ms/client/guild/result/GuildSubType.kt" \
    "net/swordie/ms/world/shop/BuyLimitInfo.kt:net/swordie/ms/world/shop/ShopRequestType.kt:net/swordie/ms/world/shop/ShopTabIndex.kt:net/swordie/ms/world/shop/result/ShopResultType.kt:net/swordie/ms/util/FileTime.kt:net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Packet.kt" \
    "net/swordie/ms/life/AreaStrike.kt:net/swordie/ms/life/DeathType.kt:net/swordie/ms/life/mob/EscortDest.kt:net/swordie/ms/life/mob/MobEffect.kt:net/swordie/ms/life/mob/MobMoveAction.kt:net/swordie/ms/life/mob/RelMobZoneType.kt:net/swordie/ms/life/pet/PetSkill.kt:net/swordie/ms/util/Position.kt:net/swordie/ms/util/Rect.kt" \
    "net/swordie/ms/connection/api/ApiInHeader.kt:net/swordie/ms/connection/api/ApiOutHeader.kt" \
    "net/swordie/ms/client/character/BeautyAlbum.kt:net/swordie/ms/client/character/ClientFieldLoad.kt:net/swordie/ms/client/character/CoupleRecord.kt:net/swordie/ms/client/character/EconomicTransaction.kt:net/swordie/ms/client/character/FarmPotential.kt:net/swordie/ms/client/character/HeroicGiftRewards.kt:net/swordie/ms/client/character/ItemPot.kt:net/swordie/ms/client/character/LastMap.kt:net/swordie/ms/client/character/LikePoint.kt:net/swordie/ms/client/character/Macro.kt:net/swordie/ms/client/character/MarriageRecord.kt:net/swordie/ms/client/character/MiniRoom.kt:net/swordie/ms/client/character/MonsterCollectionReward.kt:net/swordie/ms/client/character/NonCombatStatDayLimit.kt:net/swordie/ms/client/character/Ranking.kt:net/swordie/ms/client/character/RunnerGameRecord.kt:net/swordie/ms/client/character/SPSet.kt:net/swordie/ms/client/character/TestClassRotation.kt" \
    net/swordie/ms/client/character/items \
    "net/swordie/ms/enums/ItemGrade.kt" \
    "net/swordie/ms/enums/FlameStat.kt" \
    "net/swordie/ms/enums/BaseStat.kt" \
    "net/swordie/ms/world/field/fieldskill/FieldSkillInfo.kt:net/swordie/ms/util/Rect.kt:net/swordie/ms/util/Position.kt" \
    "net/swordie/ms/world/field/Portal.kt:net/swordie/ms/world/field/PortalType.kt" \
    "net/swordie/ms/scripts/ScriptInfo.kt:net/swordie/ms/scripts/ScriptType.kt:net/swordie/ms/enums/InGameDirectionAsk.kt:src/main/java/net/swordie/ms/life/mob/Mob.java" \
    "net/swordie/orm/strategies:net/swordie/orm/exception" \
    "net/swordie/ms/client/character/skills/info/MobAttackInfo.kt:src/main/java/net/swordie/ms/life/mob/Mob.java:net/swordie/ms/util/Position.kt:net/swordie/ms/util/Rect.kt" \
    "net/swordie/ms/world/HeroicRules.kt:net/swordie/ms/world/WorldType.kt:src/main/java/net/swordie/ms/client/character/Char.java:src/main/java/net/swordie/ms/client/character/items/Equip.java:src/main/kotlin/net/swordie/ms/client/character/items/Item.kt:src/main/kotlin/net/swordie/ms/loaders/DataTable.kt:src/main/java/net/swordie/ms/loaders/ItemData.java:src/main/java/net/swordie/ms/loaders/containerclasses/EquipItemInfo.java:net/swordie/ms/enums/InvType.kt" \
    "net/swordie/ms/util/container" \
    "net/swordie/ms/world/registry/WorldRegistryImport.kt:net/swordie/ms/world/registry/WorldRegistryStore.kt:net/swordie/ms/world/registry/WorldRecord.kt:net/swordie/ms/world/settings/WorldInventory.kt:net/swordie/ms/world/WorldConfig.kt:net/swordie/ms/world/WorldType.kt"

