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
src/main/java/net/swordie/ms/constants/ServerFeatures.java
src/main/java/net/swordie/ms/constants/ServerRates.java
src/main/java/net/swordie/ms/constants/GameConstants.java
src/main/java/net/swordie/ms/constants/ItemConstants.java
src/main/java/net/swordie/ms/client/character/Char.java
src/main/java/net/swordie/ms/loaders/DataTable.java
src/main/java/net/swordie/ms/loaders/FieldData.java
src/main/java/net/swordie/ms/loaders/containerclasses/FieldInfo.java
src/main/java/net/swordie/ms/client/character/skills/temp/CharacterTemporaryStat.java
src/main/java/net/swordie/ms/client/character/skills/Option.java
src/main/java/net/swordie/ms/client/character/skills/info/ToBaseStat.java
src/main/java/net/swordie/ms/world/field/Portal.java
src/main/java/net/swordie/ms/client/character/home/Home.java
src/main/java/net/swordie/ms/client/character/commerce/voyage/VoyageConstants.java
src/main/java/net/swordie/ms/life/drop/DropInfo.java
src/main/java/net/swordie/ms/life/mob/Mob.java
src/main/java/net/swordie/ms/life/mob/ForcedMobStat.java
src/main/java/net/swordie/ms/life/mob/MobAppearType.java
src/main/java/net/swordie/ms/loaders/MobData.java
src/main/java/net/swordie/ms/loaders/StringData.java
src/main/java/net/swordie/ms/client/character/items/Item.java
src/main/java/net/swordie/ms/client/character/items/Equip.java
src/main/java/net/swordie/ms/loaders/ItemData.java
src/main/java/net/swordie/ms/loaders/containerclasses/ItemInfo.java
src/main/java/net/swordie/ms/loaders/containerclasses/MobInfo.java
src/main/java/net/swordie/ms/world/field/fieldevents/timedfieldevents/elitechampions/BlackCrescendoSlimeEvent.java
src/main/java/net/swordie/ms/world/field/fieldevents/timedfieldevents/elitechampions/EliteChampionFieldEvent.java
src/main/java/net/swordie/ms/world/field/fieldevents/timedfieldevents/TimedFieldEvent.java
src/main/java/net/swordie/ms/world/field/fieldevents/FieldEvent.java
src/main/java/net/swordie/ms/life/Life.java
src/main/java/net/swordie/ms/life/MoveAbility.java
src/main/java/net/swordie/ms/loaders/HexaCoreData.java
src/main/java/net/swordie/ms/loaders/containerclasses/MonsterCollectionMobInfo.java
src/main/java/net/swordie/ms/handlers/header/OutHeader.java
src/main/java/net/swordie/ms/connection/Encodable.java
src/main/java/net/swordie/ms/connection/ClientText.java
src/main/java/net/swordie/ms/connection/packet/ActorNote.java
src/main/java/net/swordie/ms/connection/api/ApiOutHeader.java
src/main/java/net/swordie/ms/connection/packet/WvsContext.java
src/main/java/net/swordie/ms/connection/packet/model/MessagePacket.java
src/main/java/net/swordie/ms/connection/packet/model/*.java
src/main/java/net/swordie/ms/client/partyquests/towerofoz/OzPillType.java
src/main/java/net/swordie/ms/client/soulcollection/BossSoulType.java
src/main/java/net/swordie/ms/client/jobs/common/SoulSkillHandler.java
src/main/java/net/swordie/ms/client/jobs/common/ICommonSkillHandler.java
src/main/java/net/swordie/ms/loaders/SoulCollectionData.java
src/main/java/net/swordie/ms/world/HeroicEconomy.java
src/main/java/net/swordie/ms/world/WorldType.java
src/main/java/net/swordie/ms/client/character/ExceptionalEnchantModule.java
src/main/java/net/swordie/ms/world/WorldConfig.java
src/main/java/net/swordie/ms/world/settings/WorldFeatureService.java
src/main/java/net/swordie/ms/world/settings/WorldFeatureStore.java
src/main/java/net/swordie/ms/world/field/Field.java
src/main/java/net/swordie/ms/world/field/instance/Instance.java
src/main/java/net/swordie/ms/constants/JobConstants.java
src/main/java/net/swordie/ms/client/character/union/UnionRaid.java
src/main/java/net/swordie/orm/connection/HikariCPDataSource.java
src/main/java/net/swordie/orm/connection/*Helpers.java
"
export JAVA_DEPS
# Deeper helpers that need OutPacket/Field from the Java-only side; their diagnostics are pre-existing, not this port's.
KNOWN_NOISE="ms/connection/OutPacket.kt ms/connection/netty/OutShapeLog.kt ms/util/Util.kt ms/util/Position.kt ms/util/Rect.kt ms/util/FileTime.kt ms/util/ResetClock.kt"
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
    net/swordie/ms/util/container \
    "net/swordie/ms/connection/db/TrackedObject.kt:net/swordie/ms/connection/db/Saveable.kt:net/swordie/ms/connection/db/UnitOfWork.kt:net/swordie/ms/connection/db/DatabaseException.kt" \
    "net/swordie/ms/connection/OutPacket.kt:net/swordie/ms/connection/Packet.kt"

