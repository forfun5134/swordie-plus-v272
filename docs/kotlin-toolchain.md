# Building with the Kotlin Toolchain

The server still builds with Maven (`mvn package`, see [SETUP.md](../SETUP.md)), and it also builds with
**JetBrains Kotlin Toolchain 0.14.1** on **Kotlin 2.5.0**. Both read the same sources and write to the same kind of
runnable jar, so you can use either while the Kotlin rewrite is in progress.

## What is where

| File                        | What it is                                                                      |
| --------------------------- | ------------------------------------------------------------------------------- |
| `project.yaml`              | the Toolchain project: the list of modules (one, for now)                        |
| `module.yaml`               | the server module: product type, Kotlin/JDK versions, dependencies, test settings |
| `kotlin`, `kotlin.bat`      | the wrapper: `./kotlin build`, `kotlin.bat build` (Windows)                      |
| `src/main/kotlin`           | Kotlin sources, starting with `moe.maple.miho`                                   |
| `src/test/kotlin`           | Kotlin tests                                                                     |

The module uses the **Maven-like layout** (`layout: maven-like`), so `src/main/java`, `src/main/kotlin`,
`src/main/resources`, `src/test/java` and `src/test/kotlin` all keep the places they already had. Java and Kotlin
sources compile into one module, which is why the Java code can call the Kotlin classes and the other way round.

## Commands

```shell
./kotlin build                # compile everything
./kotlin test                 # compile and run the unit tests
./kotlin package              # the runnable jar: build/tasks/_/executableJarJvm/<module>-jvm-executable.jar
./kotlin show modules         # what the build sees
./kotlin show settings -m .   # the effective module configuration
```

The first run downloads the Kotlin Toolchain distribution (about a minute) and a JDK if `JAVA_HOME` does not already
point at a Java 21 JDK. The wrapper checks the distribution against the SHA-256 in `kotlin`/`kotlin.bat`
(`kotlin_cli_sha256`): when a new Toolchain version is adopted, that value has to be updated with it.

## The versions, and why

* **Kotlin 2.5.0** is pinned in `module.yaml` (`settings.kotlin.version`). The Toolchain has a default Kotlin version
  that moves with every Toolchain release; pinning keeps a build reproducible.
* **Language and API version 2.5**, so the compiler rejects code that would need a newer stdlib.
* **JDK 21, `release: 21`**: the same target as `maven.compiler.release` in `pom.xml`. The Toolchain only accepts a
  Temurin 21 JDK for this module; if `JAVA_HOME` is something else it downloads one.
* **JUnit 4**: the unit tests are JUnit 4 (`org.junit.Assert`, `@Test`), so `settings.junit: junit-4` selects that
  runner and `kotlin-test-junit` for the Kotlin tests.
* The test process gets `-Xmx3g`, `-Dnet.bytebuddy.experimental=true`, `SWORDIE_DATA_DAT_DIR`, `SWORDIE_DATA_WZ_DIR`
  and `test.fullDats=false`, the same environment `maven-surefire-plugin` in `pom.xml` gives it.

The dependencies in `module.yaml` are the ones in `pom.xml`, with the same versions. When you add a library, add it to
both files until Maven is retired.

## The Kotlin rewrite

`moe.maple.miho` (the foothold geometry library, 40 Java files) is now Kotlin, in `src/main/kotlin/moe/maple/miho`, and
the Java sources that use it (`net.swordie.ms.util.Position`, `net.swordie.ms.world.field.Foothold`,
`net.swordie.ms.loaders.containerclasses.FieldInfo`) call the Kotlin classes.

What changed in the rewrite:

* **Fewer types.** `Point` is the immutable point (`Point.of`), `MutablePoint` is the mutable one; `ImmutablePoint`,
  `MoePoint` and the `Point`/`MutablePoint` interface pair are gone. The same for `Line`/`MutableLine`/`Foothold` and
  `Rect`/`MutableRect`. `Self`-factories (`Line.of`, `Foothold.of`, ...) are companion members, so the calling code
  reads the same as before.
* **Properties.** `rect.width`, `point.x`, `foothold.isWall`, `line.x1`: reads from Kotlin without parentheses. The
  `x1()` style stays where Java reads it, and setters that Java needs are declared as methods (`line.x1(10)`).
* **No utility classes with instance methods.** `PackedPoint`, `PackedLine`, `PackedRect` and `Spaces` are `object`s:
  the same static calls as before (`PackedPoint.of(x, y)`), next to extension properties (`packed.pointX`) for Kotlin.
* **Bugs fixed while porting** (each one has a test in `src/test/kotlin/moe/maple/miho/GeometryTest.kt`):
  * `ImmutableLine(start, end)` set `y2` from `end.x()`. Any line built from two points had its end y replaced by its
    end x.
  * `Rect.intersects(...)` assigned `xmax` when clipping to the left edge, so a segment crossing the left edge never
    shrank and the loop never ended: hang. It clips to the left edge now.
  * `PackedRect.of(joinedPointA, joinedPointB)` passed `mnx - 1` as the y coordinate as well.
  * `MoeBstRoot` never set its `rootBounds`, so `searchDown` (the "what is under this point" query) only ever looked
    at the root's direct children, and the bounds queries threw a `NullPointerException` on a tree that had none.
  * `Foothold.above`/`below` were inverted (`y1 != y2 && !super.above(...)`) and disagreed with `Line.above`; they are
    now the plain side test, independent of the segment's direction.

Things that are deliberately still the same, because other code depends on the exact numbers: the distance rounding in
`Point.distance`, the Cantor pairing in `Point.hashCode`, `Line.max`/`Line.min` starting from (0, 0), and the
deprecated quad tree's behaviour.

## The second batch: the value types

`net.swordie.ms.util.Position`, `Rect`, `MethodResult` and `container.Tuple`/`container.Triple` are Kotlin now
(`src/main/kotlin/net/swordie/ms/util`). Unlike `moe.maple.miho`, these are read by things that do not go through the
compiler:

* the ORM (`net.swordie.orm.loader.EntityField`) looks its getters and setters up **by name** (`getX`, `setLeft`, ...),
* the web API serialises the getters of entities,
* the tests find fields by reflection.

So these classes keep their bean shape: `var x`, `var left`, ... with the `getX()`/`setX()` accessors the JVM
generates, the same constructors (`()`, `(x, y)`, `(Position, Position)`, `(java.awt.Point, ...)`), and `Rect`'s
`encode`/`hasPositionInside`/`move*`/`scaleLinear` methods. `PositionRectTest` checks the bean shape with
`java.beans.Introspector`, so a rename would fail the build rather than at runtime.

What did change: `MethodResult` is immutable (`result`, `isSuccess`, `errorMessage`, plus
`MethodResult.success`/`failure`), `Triple` is nullable-component (`Triple<L, M, R>()` still makes an empty one), and
`Tuple` keeps value equality. Kotlin code that wants the geometry uses `moe.maple.miho` (`Position.toMoe()` bridges the
two).

## The third batch: the packet layer

`net.swordie.ms.connection.Packet`, `InPacket` and `OutPacket` are Kotlin now
(`src/main/kotlin/net/swordie/ms/connection`). These two classes sit on the hot path of every connection (every byte a
client sends goes through one `InPacket`, every byte the server sends through one `OutPacket`), so the rewrite kept the
allocation behaviour of the Java originals and only removed dead weight:

* `ByteBufOutPacket` was unreachable (nothing constructed it) and is gone. `OutPacket` grew past the 64 KiB Netty
  buffer long ago and has its own `byte[]`, which is what actually runs.
* `InPacket` no longer allocates a throwaway `Unpooled.buffer()` per instance just to have a default field value.
* The cipher state a long packet keeps for `useShortFirstBlock()` is one small object instead of three nullable fields,
  so re-decrypting the tail needs no null checks (`cipherCrypto!!` in the Java version would have thrown a bare
  `NullPointerException` if the bookkeeping were ever wrong).
* `decodeUByte()` returns `int` (it was a `short`, which every caller widened anyway - one call site had to be
  adjusted).
* `getData()` gives each caller its own array (the Java version handed out its live buffer), so a release cannot race
  with a log line.

The overloads the call sites depend on are kept exactly: `encodeShort(int)`/`encodeString(String, int)` would have
clashed on the JVM with their `short` versions (Kotlin gives them distinct mangled names, Java still sees one
overloaded method) - from Java nothing changed. `new OutPacket(header)` with a bare `OutHeader` variable *did* change
meaning, because a `short` is also an opcode: those six call sites now pass `header.getValue()`.
`PacketCodecTest` covers the round trips, the boundary reads, the shape log and the encrypted-buffer pair.

## The fourth batch: the Netty pipeline

`net.swordie.ms.connection.netty` is Kotlin now, except `ChannelHandler`, `NettyClient`, `Client` and the two acceptors
(they subclass or hand out Netty and Java types that are next in line):

* `PacketDecoder` / `PacketEncoder` - the frame reader and writer. The frame header helpers are `@JvmStatic` so
  `PacketFrameHeaderTest` and `CashLockerCapacityTest` keep calling `PacketEncoder.frameHeader(...)`.
* `PacketMetrics`, `OutShapeLog`, `InLayoutLog`, `LoginOrder`, `LogoutsInProgress`, `FieldGateMode`,
  `TempSkillBarWatch`, `SwitchCharWatch`, `UnknownPacketLog` - stateless helpers that are Kotlin `object`s. Their
  static methods are `@JvmStatic`d, but Java still reaches them through the instance (`FieldGateMode.INSTANCE.isHold()`,
  `LoginOrder.INSTANCE.sort(...)`); reading the object name from Kotlin gives `FieldGateMode.isHold()`.
* `SendTrail` / `SendTrails` - plain classes, so the Java tests keep `new SendTrail()` and `new SendTrails()`.
  Their `getLastMillis()`/`isDropped()` stay methods because a Kotlin `val lastMillis` would have renamed them.

Two things behave differently, both on purpose:

* `PacketEncoder` now only writes `Packet`s. The old Java signature was `MessageToByteEncoder<Packet>`, but an
  `InPacket` that reached it went out uncrypted-and-unframed; the pipeline now ends with `InPacketReleaser`, which
  gives such a packet's buffer back and writes nothing.
* The diagnostic logs (`InLayoutLog`, `UnknownPacketLog`, `OutShapeLog`) still fail soft: a log file that cannot be
  written is a debug line, never an exception in the packet path.

## The fifth batch: the connection itself

`NettyClient` and `ChannelHandler` are Kotlin now (`src/main/kotlin/net/swordie/ms/connection/netty`).
`Client`, `ChannelAcceptor`, `LoginAcceptor`, `ApiAcceptor`, `ApiDecoder`/`ApiEncoder`/`ApiHandler` stay Java: `Client`
is the thing 72 tests mock, and the acceptors are one `initChannel` each.

What kept the Java-visible surface intact:

* accessors whose names a Kotlin property would have changed are spelled out (`getSendIV()`, `getRecvIV()`,
  `getStoredLength()`, `isDropped()`, `getLastMillis()`); `fieldTestGate` keeps `isFieldTestGate()`/
  `setFieldTestGate()` through `@get:JvmName`/`@set:JvmName`, so Java still sees a bean with those two names;
* `CLIENT_KEY`, `CRYPTO_KEY`, `GATE_SUFFIXES`, `FIELD_TEST_OUT_ALLOW`, `FIELD_TEST_IN_ALLOW`, `timeInfo` are `@JvmField`s
  (the acceptors, `HeaderCheck`, `Server` and the tests read them as plain static fields);
* `handlers` stays a private static field, because six tests swap entries through
  `ChannelHandler.class.getDeclaredField("handlers")`;
* `initHandlers`, `addIdleReaper`, `shortHex`, `parseNames` are `@JvmStatic`.

`Client` still writes `super.write(packet)` in its login-sequence override, which is what it always did - including the
re-entrancy: a packet that reaches the overridden `write` while a login sequence is running is queued, and
`finishLoginSequence` sorts the queue before sending.

## The sixth batch: `Util` and `FileTime`

`net.swordie.ms.util.Util` and `net.swordie.ms.util.FileTime` are Kotlin now, with no Java call site touched: both keep
every name the server uses, so the roughly 1700 `Util.` calls and the ~1170 `FileTime` uses compile as they are.

`Util` is an `object`, and every member is `@JvmStatic`. That is the deliberate exception to the "no Java-friendly
surface" rule: without it every one of those call sites would have to become `Util.INSTANCE.x(...)`, a large mechanical
diff across ~250 files that buys nothing. Two fields are `@JvmField` because Java reads them as plain statics and
because their property accessors would collide:

* `random` - `Collections.shuffle(order, Util.random)`, `RangeScrolls.roll(range, Util.random::nextInt)`, and
  `Option.keyRng = Util.random`;
* `EMPTY_SET` - handed out as the "no life of this type" answer. It is a `LinkedHashSet` (as before, a `HashSet`) that
  nothing mutates; the `@JvmField` also stops `Util.getEmptySet()` from being generated next to `getRandom`.

The method named `makeSet(int[])` stays an overload of `makeSet(T...)`: they are different JVM descriptors, so the Java
call sites that pass an `int...` (`Util.makeSet(templateIds)`) keep working, and Kotlin callers pick by the argument.

`FileTime` stays a class with the same constructors, the same `getLowDateTime()`/`getHighDateTime()`/`getId()`/
`setId()`/`setConvertedForClient()` methods and a public `Type` enum, because the ORM writes it through
`FileTimeConverter`, `Item.dateExpire` is a `FileTime`, and the packet code calls `encodeFT`. Two details worth knowing:

* the sentinels are compared by value (`equals` on the low/high pair), not by identity, exactly as before, so
  `FileTime(FileTime.Type.MAX_TIME.val)` is stamped "converted for client" by the constructor;
* the tick constant is `116444736000000000L`, not the `116444592000000000L` that sits (unused) in `Type.FT_UT_OFFSET`.
  Copying the enum value over would have moved every emitted time by 16 seconds.

`isAfter(LocalDateTime)` still returns `toLocalDateTime().isBefore(...)`, which is backwards, and `getLongValue()` keeps
the old `(low + high) << 32` precedence, which is not `toLong()`. Both are kept because no call site passes a
`LocalDateTime` and nothing compares the two longs; changing behaviour under a rewrite is worse than a comment, so both
carry a `sic` note.

`module.yaml` also gained `org.jetbrains.kotlin:kotlin-test-junit:2.5.0` in `test-dependencies`: the Kotlin tests
(`src/test/kotlin`) use `kotlin.test` and run on the JUnit 4 runner this module configures, which needs that bridge.
Without it `./kotlin test` compiles the test sources but cannot load `kotlin.test.Test`.

## The seventh batch: the rest of `net.swordie.ms.util`

The whole package is Kotlin now. Besides `Util` and `FileTime` (previous batch) that is `ResetClock`, `PerfLog`,
`Randomizer`, `UserUtil`, `LoginAttemptLimiter`, `ErrorLogger`, `XMLApi`, `AntiMacro`, `MetaProgramming`,
`ClassSizeChecker`, `HeapDumper`, `FileMd5`, `SharkPropertyMaker`, `MobDropEntryNamer`, `SystemTime`,
`HandleTimeInfo`, `IntegerValue`, `Loader` and `Saver`.

The same rule as `Util` applies, for the same reason: these are statics, so their helpers are Kotlin `object`s whose
members are `@JvmStatic`, and the constants Java reads (`ResetClock.DEFAULT_ZONE`, `UserUtil.MAX_PIC_LENGTH`,
`PerfLog.REPORT_MINUTES`, `AntiMacro.FONTS`, `LoginAttemptLimiter.WINDOW_MINUTES`, `ClassSizeChecker.UNSAFE`) are
`@JvmField`s. `ResetClock` alone has ~500 Java call sites and ~140 tests calling `ResetClock.useForTest(...)`, so a
`ResetClock.INSTANCE` sweep was not worth it. `Mockito.mockStatic(Randomizer.class)` in `EtherionRelicsTest` and
`Randomizer.isSuccess(anyInt())` mock the *static* methods, which only works because they are still static.

What has to stay exactly as it was, and why:

* **`Loader`/`Saver` are Kotlin annotations.** `Server` and the loaders read them reflectively
  (`method.getAnnotation(Loader.class)`), and the annotated methods are Java; a Kotlin annotation with the same
  `varName()` element is the same class file shape, so nothing on either side changed.
* **`SystemTime` is a JPA entity.** `id` is a `@JvmField`; `year` and `month` stay properties with `@Column` on the
  accessors, because a `@JvmField year` would have to live next to a `getYear()` that clashes with
  `java.lang.reflect.AnnotatedElement.getYear()` in the hierarchy a Kotlin class inherits from. The ORM's
  `EntityHolder` reads entities through the bean accessors, which is what it did before.
* **`AntiMacro`'s enums keep `getVal()`.** `WvsContext.antiMacroResult` calls `antiMacroType.getVal()` and passes a
  `byte`, so a Kotlin property would have renamed the method to `getVal()` -> fine, but `val` is a keyword: the backing
  property is private and `getVal()` is spelled out.

Three things are *not* a straight port, on purpose:

* `XMLApi.getRoot(File)` and `getNodeByPath(...)` return null instead of throwing a `NullPointerException` out of
  `dBuilder.parse(...)` when the document builder itself could not be made (the old code logged that and then called
  `parse` on null). Callers already checked for null.
* `HeapDumper` keeps its `while (exists)` loop, but no longer reassigns its parameter to build the name; the loop
  builds `fileName` from the base name each time, so a second call does not keep appending timestamps.
* `MobDropEntryNamer` and `SharkPropertyMaker` keep their `main`s, so `java -cp ... net.swordie.ms.util.X` still works.

`MetaProgramming` is a straight port as well, including the ~150 hard-coded item names in `checkItemIds` and the
`D:\Swordie\...` scratch paths; those tools are run by hand and their paths are part of what they are.

`src/test/kotlin/net/swordie/ms/util/ResetClockAndUtilsTest.kt` covers the reset day (fixed clocks, zone changes,
weekly/monthly resets, `dayOf(FileTime)`), the login rules and the failure window.

## The eighth batch: `net.swordie.ms.connection.db`

The whole DB package is Kotlin (`src/main/kotlin/net/swordie/ms/connection/db`, with `converters/` and `managers/`), and
`src/main/java/net/swordie/ms/connection/db` is gone. That is `DatabaseManager`, `UnitOfWork`, `BackgroundWrites`,
`QueryHolder`, `BatchQueryHolder`, `IdAssigner`, `SaveSteps`, `SaveRetry`, `QueuedAccountChanges`, `DbBackup`,
`Saveable`, `TrackedObject`, `DatabaseException`, the six `converters` and `IDatabaseManager` /
`SwordieSqlDatabaseManager`.

This batch is where "port it faithfully" costs the most, because four different Java reflection/shape assumptions meet
in these classes:

* **The ORM's own accessors.** `QueryHolder` keeps `getQuery`/`setQuery`/`getArgs`/`setArgs`/`needsId`/`assignId`/
  `unassignId`/`captureHash`/`setLastSavedHash` as functions, because ~40 `orm.dao` classes build these and
  `SwordieSqlDatabaseManager` reads them back. `getArgs()` is typed `Array<Any>` rather than `Array<Any?>`: the Java
  hands it straight to `EconomicTransaction.update(Connection, String, Object...)`, which does not accept `Object?[]`.
* **`TrackedObject` is `abstract`, not `interface` + default methods.** 21 entities extend it and `Item`/`Familiar`
  override `setLastSavedHash()` and `isClean()`, so those are `open`, and `getId`/`setId` stay the `Saveable` pair with
  Java's `long`.
* **Package-private things the tests use are public now.** `SaveRetry.Entry`, the five-argument `SaveRetry.run`,
  `UnitOfWork.ConnectionSource` plus its three-argument `run`, and `DbBackup.backups`/`DONE_MARK` are public, because
  Kotlin `internal` members get their names mangled on the JVM and the Java tests in the same package could not call
  them otherwise. `@JvmStatic` is on every static the Java touches.
* **`DatabaseManager.dbClasses` is a `@JvmField`**, and the three converters that entities name in
  `@Convert(converter = ...)` are still classes with a public no-arg constructor and the JPA `AttributeConverter`
  interface; `FileTimeConverter`, `InlinedInt*Converter` and `BlobByteArrayConverter` keep their static
  `toDbColumn`/`fromDbColumn` because the daos call those directly.

Two things are deliberately not "fixed":

* `InlinedIntMapConverter` writes `key=key` instead of `key=value` (the Java did too). No entity uses it, and changing
  the format would reinterpret any row ever written with it; it is marked as such instead.
* `SwordieSqlDatabaseManager` still commits after every select and update, and a failed batch still throws — the
  comments explaining why a failure must never look like a save moved with the code.

`src/test/kotlin/net/swordie/ms/connection/db/DbSaveTest.kt` covers the save helpers (parts, retry, after-commit and
rollback actions), the batch gate, id assignment on rollback, and the converters including the FILETIME sentinels. The
proxy-driver tests (`UnitOfWorkTest`, `BackgroundWritesTest`, ...) stay Java and keep exercising the statement path.

## The ninth batch: `events`, `eventlist`, `ext`, `logging`, `socialbot`

Five small-to-medium packages in one batch: `net.swordie.ms.events` (`Events`), `net.swordie.ms.eventlist` (all ten
classes), `net.swordie.ms.ext` (`ServerExtension`, `ServerHooks`), `net.swordie.ms.logging` (`TradeTransaction`,
`TransactionLogger`) and `net.swordie.ms.socialbot` (`SocialBots`, `SocialBotFilter`, `SocialBotHooks`, `journey/*`).
Their Java directories are gone; 4,256 lines of Java became ~4,100 lines of Kotlin.

Most of it is mechanical, but four things are not:

* **`Events` stays an `object` of `@JvmStatic` functions.** Seventeen files import it and call
  `Events.onMobDeath(field, mob)`; there is no state worth an instance. Two `sic`s are kept: `JobMedalModule.check`
  and `ReactorItemEvents.onItemDropped` both return a value the Java dropped, and `fieldOwnershipManager` is still
  dereferenced without a null check in `onMobDamaged` (the field is set before any mob can be damaged).
* **The record-shaped classes keep their accessor names.** `WinterSchedule` is a plain class with private
  `startDate`/`ddayDate`/`endDate` and `start()`/`dday()`/`end()` accessors plus `equals`/`hashCode`, because
  `WinterSchedule.CLIENT` is compared with `equals` and the web route, the tests and `RewardDisplay` all call the
  accessors. The same pattern is used for `WinterProgress` (fields renamed `daysCounted`, `killsThisWeek`, … with the
  old getter names), `WinterCountdown.Settings`/`Ctx`/`View`/`CheckIn`/`Pass`, `WinterAccounts.Decision`/`Done`,
  `RewardDisplay.Entry`/`DisplayList` and `WinterRewardStore.StaleRevisionException`. Kotlin gives a property and a
  same-named function the same JVM signature for a getter, so a field and an accessor can never both be `countdownDays`.
* **`ext.ServerHooks.Hooks` is still an interface with default bodies.** `WebsiteExtension` implements it as
  `ServerHooks.Hooks` and calls `Hooks.super.onServerStarted()`, and about a dozen tests implement it anonymously; an
  abstract class would break both. `ServerHooks` itself is an object with `@JvmStatic` `load`/`loadOnly`.
* **`TransactionLogger` resolves its dao lazily.** A `by lazy` field replaces the Java static initialiser, so
  `TradeTransactionDao` isn't class-initialised before the database exists (a deliberate, small deviation: the first
  logged transaction instead of the class load pays for it).

`WinterCountdown` is the one large file (1,460 Java lines). It is a straight port: the account row still decides inside
its own transaction with the row locked, the items are still prepared before the commit and written in it, and the
kill counter is still per-account in memory and flushed at logout. `internal`-only members became public where the Java
tests in `net.swordie.ms.eventlist` reach them (`context`, `view`, `use`, `useRewards`, `claimGifts`, the button ids).

Seven Java test files (`DisplayClockTest`, `RewardDisplayTest`, `RewardDisplaySenderTest`, `WinterScheduleTest`,
`WinterCountdownTest`, `WinterCountdownAccountsIntegrationTest`, `WinterRewardStoreIntegrationTest`) and the web API's
`WinterCountdownRoute` still compile against the same names.

## Still Maven-only

The fat jar (`bin/maplestory-<version>.jar`, with the log4j `Multi-Release` manifest entry and the merged
`META-INF/services`) is a Maven Shade product. `./kotlin package` makes an executable jar with the dependencies kept
as jars inside it, which runs the same `net.swordie.ms.Server` main class; the build output paths in the scripts
(`Start Server.bat` looks for `bin/maplestory-*.jar`) still expect the Maven jar, so keep building with Maven for
release jars until that is moved over.
