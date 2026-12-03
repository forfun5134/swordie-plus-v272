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
| `src/main/resources`        | `log4j.properties`, `log4j2.properties` and `META-INF/services` (the extensions) |
| `src/test/kotlin`           | Kotlin tests                                                                     |

The module uses the **Maven-like layout** (`layout: maven-like`), so `src/main/java`, `src/main/kotlin`,
`src/main/resources`, `src/test/java` and `src/test/kotlin` all keep the places they already had. Java and Kotlin
sources compile into one module, which is why the Java code can call the Kotlin classes and the other way round.

The resources only work from `src/main/resources`. They used to sit next to the Java sources (`src/main/java`, which
Maven's `<resources>` entry picked up), which the Toolchain does not read: `./kotlin package` then made a jar without
`log4j2.properties` and without the `ServiceLoader` file, so the server logged with log4j's fallback config and
`ServerHooks` found no `ServerExtension`. `pom.xml` now points `<resources>` at the standard directory too, so both
builds read the same files.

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

## The tenth batch: the root package (`Server` and its settings)

The nine classes of `net.swordie.ms` itself: `Server` (1,387 lines), `ServerConstants`, `ServerSettings`,
`ServerPropertiesFile`, `ServerPropertyTable`, `ServerConfig`, `ServerStatus`, `ConsoleLog` and `EnvOverrides`. Their
Java files are gone; `src/main/java/net/swordie/ms` now holds only the packages that are not Kotlin yet (`client`,
`connection`, `constants`, `enums`, `handlers`, `life`, `loaders`, `scripts`, `tools`, `world`; `jwzlib` followed in
the thirteenth batch, `tools` in the eleventh).

The setting classes stay `object`s of `@JvmStatic` functions: nothing calls them through an instance, and `ServerConstants`
in particular is read from Java as `ServerConstants.VERSION`, which a Kotlin `object` only answers with a real static
field:

* **`ServerConstants` mixes `const val` and `@JvmField`.** `const val` gives a real `static final` for the four
  `import static net.swordie.ms.ServerConstants.UNVERIFIED_OP` call sites (`HeaderCheck`, `InHeader`, `OutHeader` and
  `AllianceOpcodesV272Test`) and keeps `VERSION` usable in `case` labels and annotations. The fields that are read from
  `server.properties` at class load (`WZ_DIR`, `DAT_DIR`, `LOGIN_PORT`, the `WEB_*` switches) or are built from `DIR`
  (`BAT_DIR`, `LOG_DIR`, `HOTFIX_FILE`, …) cannot be compile-time constants, so they are `@JvmField val`s — same
  `static final` shape, initialised once in the object's initialiser. `CHECK_WZ_ON_LOGIN` is the only mutable one
  (`@JvmField var`, `static`), and so are `Server.DEBUG`/`DEBUG_MOVEMENT`/`DEBUG_PACKET_TIMES`/`OPCODE_ENCRYPTION`,
  which `!packetlog` and `LoginAcceptor` flip at runtime.
* **`Server` is an `open class` with `open` methods.** It still extends `java.util.Properties` (the Java did, for no
  reason anyone remembers; nothing reads a key from it), and `ServerIsPlayingTest`, `MigrateInTransferTest` and
  `MigrateInWaitTest` subclass or mock it with Mockito, which needs non-final classes and methods. The constructor stays
  public because `WorldSettingsStartupTest` and `WorldSettingsUpgradeAcceptanceTest` make a new `Server()` per start.
  `Server.getInstance()` is `@JvmStatic`.
* **The start steps stay a package-visible-by-Java `interface Startup`.** It is now `Server.Startup`, still reflected on
  as `Server.class.getName() + "$Startup"` by `WorldSettingsUpgradeAcceptanceTest` (the binary name is unchanged) and
  implemented by `RecordedStartup` in `WorldSettingsStartupTest`. Its methods are `open fun`s; the nested `LiveStartup`
  is an inner class, as the Java's was.
* **The state names changed, the accessors did not.** A Kotlin property and a same-named `fun` collide on the JVM
  (`getWorldRegistry()`/`val worldRegistry`), so the fields were renamed and the Java getter names kept:
  `shuttingDown`/`isInShutdown()`, `minsRemaining`/`getMinutesRemaining()`, `scheduledMinutes`/
  `getShutdownScheduledMinutes()`, `startedAt`/`getStartedTime()`, `shop`/`getCashShop()`, `dailyManager`/
  `getDailiesManager()`, `registry`/`getWorldRegistry()` and `tokenStore`/`getAuthTokens()`.
* **`ServerPropertiesFile.write` still takes the class's monitor.** The Java was `static synchronized` and
  `ServerPropertiesRoute` does `synchronized (ServerPropertiesFile.class) { read; write; read; }`; an `object`'s
  `@Synchronized` would lock `INSTANCE` instead and let a write slip into that critical section, so `write` does
  `synchronized(ServerPropertiesFile::class.java) { … }` explicitly.
* **`ServerPropertyTable.Setting` is a plain class with record accessors.** It keeps `key()`/`type()`/`choices()`/
  `section()`/`simple()`/`restart()`/`label()`/`description()`, `normalize(String)` and `equals`/`hashCode`/`toString`,
  because the web route and two tests build and read them; `Type.of` stays a `@JvmStatic` on the enum's companion.
  `ServerPropertiesFile`'s null-valued `Map<String, String?>` changes keep their meaning: a null removes the key's line.

What changed beyond the syntax:

* **`ServerSettings` reads `server.properties` and the defaults file exactly once**, in the object's initialiser, as the
  Java's static fields did. `setLive`, `current`, `defaultValue`, `fileValueInUse` and `isFromEnv` are unchanged.
* **`Server.java`'s one reflection trick stays reflection.** `loadWzData` reads `@Loader(varName = …)` off the dat
  loaders and calls `generateDatFiles` on the `DataClasses.datCreators`; both are Java classes with public statics, so
  the Kotlin port calls `getAnnotation`, `getMethod` and `invoke` the same way. `updateDatParts`, `checkAndCreateDat`,
  `readDatsVersion` and the `dats.parts` file are in the companion, where the Java's statics were.
* **`TestCharacterKit`-style test hooks are untouched.** `Server.test…` properties (`TEST_READ_MOSTLY`, `TEST_BOTS`,
  `LAUNCH_TOKEN_MINUTES`, `GAME_TOKEN_WRONG_ADDRESS`, `SHOW_EXCEPTIONS`) are `@JvmField`/`const val` so the Java tests
  read them as `Server.TEST_READ_MOSTLY` and `Server.LAUNCH_TOKEN_MINUTES`.
* **`ServerPropertyTableTest.everyKeyIsReadByTheServer` now walks `src/main/java` and `src/main/kotlin`.** It greps the
  sources for `ServerSettings.get…` and asserts every table key is read somewhere; with the settings moved to Kotlin the
  Java-only walk would have stopped seeing `ServerConstants` and the other readers. This is the first test change the
  rewrite needed, and it is a widening, not a loosening: the same assertion over more files.
* **One test read the old private field name.** `CharacterMadeRecordIntegrationTest` set `worldRegistry` on
  `Server.getInstance()` by reflection; it now asks for `registry`, the field's name in Kotlin (see above). The public
  name it relies on, `getWorldRegistry()`, did not change.
* **`RewardDisplaySender.worldsChanged` calls `getAllOnlineCharacters()`** instead of reading a Kotlin property as
  `allOnlineCharacters` (the Java bean name is what the rest of the code base uses).

Tests that cover this batch and still compile against the same names: `ServerPropertiesFileTest`, `ServerPropertyTableTest`,
`ServerPropertiesRouteTest`, `LauncherAdminRoutesTest`, `ConsoleLogTest`, `EnvOverridesTest`, `ServerIsPlayingTest`,
`LaunchTokenTest`, `TokenReloginTest`, `TestDataDirTest`, `ServerDatabaseStartupIntegrationTest`,
`WorldSettingsStartupTest` and `WorldSettingsUpgradeAcceptanceTest`.

## The eleventh batch: the offline tools

`net.swordie.ms.tools` (782 lines, three `main` programs, no production call sites): `ResetSim` (the reset-clock
simulator), `RollTest` (the cube/flame/Star Force rate harness) and `EquipDropCatalogGenerator` (the drop-catalog
generator). They stay in `src/main/kotlin/net/swordie/ms/tools`, so the `java -cp … net.swordie.ms.tools.X` lines in
the scripts and in `docs/equipment-drops/README.md` keep working; each becomes an `object` with a `@JvmStatic main`
(no `static void main` on a Kotlin class without a companion).

* **`RollTest.worldId` is `@JvmStatic`, and that is the whole point of the batch's one test.** `RollTestWorldTest`
  calls `RollTest.worldId(new String[]{…})` directly, so the entry point keeps the Java signature
  (`int worldId(String[])`, same `IllegalArgumentException` with the same "RollTest needs --world <id>" prefix).
* **A record became a class, because Java reads the *components*.** `ResetSim`'s `Key` was a local record; it is now a
  private class with the same `name()`/`turns()`/`value()`-shaped uses inside the file. `EquipDropCatalogGenerator`'s
  `Listed` and `Row` keep their field names, since the generator's own logic reads them (`l.tier`, `r.evidence`).
* **`Rows.sort(Comparator.comparing(Row::kind).thenComparingInt(Row::tier)…)` has no `thenBy` for an enum**; the port
  writes the comparison out (kind, then tier, then item id) rather than relying on `compareBy`'s selector types.
* **`Map.merge(k, 1, Integer::sum)` would count twice**: `Integer::sum` resolves to an `Int`-returning function that
  the `Map<String, Int>` merge then boxes, so the port passes `{ a, b -> a + b }` and keeps the plain `Map<String,
  Int>` (which is what the Java's `TreeMap<String, Integer>` was).
* **`StringData.getItemStringById` is a platform type that can be null** (`getOrDefault(id, null)`), so the generator
  keeps the Java's `info == null || name == null || name.isBlank()` guard instead of letting Kotlin call
  `isBlank()` on a null.
* **Reflection stayed reflection.** `RollTest` reads the package-private `Equip.rollFlameTier(int, FeatureValues)`
  through `getDeclaredMethod(...); isAccessible = true` and casts the `Int` back; `ResetSim` still calls the week keys
  by name (`Class.forName(...).declaredMethods`) so a class it can't load prints as a line instead of failing the run.
* **`EquipDropCatalogGenerator` calls `System.exit(0)` at the end**, as the Java did: the tool is a program, not a
  library, and it runs with the server's Hikari pool and loader threads alive.

`LockMonitorRulesTest` was widened with this batch: it walked `src/main/java` only for `synchronized (lock)` on a
`java.util.concurrent` lock field. The Kotlin spelling (`private val lock: ReentrantLock`, `var … = ReentrantLock()`)
has no modifier keyword in the position the Java pattern expects, so a Kotlin `lock` would have been invisible to the
rule. The test now walks both trees and applies the Kotlin pattern (`val`/`var` + `: ` type or `= ReentrantLock(`) to
`.kt` files, the Java pattern to `.java` files; `NettyClient.kt` and `TransactionLogger.kt` are clean under it.

## The twelfth batch: the test build fixes and the resources

Not a rewrite batch: the things that kept `./kotlin test` and `./kotlin package` from being trustworthy.

* **The resources moved to `src/main/resources`** (see "What is where"): `log4j.properties`, `log4j2.properties` and
  `META-INF/services/net.swordie.ms.ext.ServerExtension`. Maven read them from `src/main/java` through an explicit
  `<resources>` entry; the Toolchain reads the standard directory, so its jar had neither file. `pom.xml`'s
  `<resources>` now names `src/main/resources`, which is the file that used to say "everything in `src/main/java` that
  isn't a `.java`". Nothing else referenced the old paths.
* **`WriteTextIfChangedTest` did not compile.** It called `java.nio.file.attribute.FileTime.fromMillis(long)`, which
  that class does not have (it is Guava's `FileTime.fromMillis`; the JDK has `FileTime.from(Instant)`), so the whole
  test source set failed before any test ran. Both uses are now
  `FileTime.from(Instant.ofEpochMilli(1_000_000_000_000L))` and the assertions are unchanged: the test compares the
  file's `lastModifiedTime` before and after a write that should not happen.
* **`PerfLogGcTest` stays as it is**, and it is the test that proves the `PerfLog` port's GC listener works:
  `PerfLog.watchGcPauses()` must return more than zero (a JVM with only concurrent collectors would return 0, which
  is why the record skips them), and a `System.gc()` must show up in `PerfLog.runs("gc")` within five seconds.
* **The three tool Javadocs stopped pointing at files that do not exist.** `ResetSim` and `RollTest` said to run
  `tools/resetsim.sh` / `tools/rolltest.sh` with `target/classes` on the class path; there is no `tools/` script and
  `pom.xml` puts the classes in `bin/classes` (`<build><directory>` is `bin`). They now say
  `java -cp "bin/classes;<mvn dependency:build-classpath>"`, the same form `EquipDropCatalogGenerator` already used.

## The thirteenth batch: `net.swordie.ms.jwzlib` (the .wz reader and its key crypto)

All 24 files of the package (4,180 Java lines), in `src/main/kotlin/net/swordie/ms/jwzlib` and its `common`, `io` and
`util` sub-packages: the .wz reader itself (`WzFile`, `WzDirectory`, `WzImage`, `WzProperty`, `WzEmpty`, `WzObject`,
`WzDataException`), the two non-binary readers (`WzDataReader` for the 64-bit client's Data folder and its `.ms` packs,
`WzXmlReader` for an XML export), `WzMsPack` (the pack format and its ChaCha20), the input streams (`WzInputStream`,
`WzMappedInputStream`, `WzBufferInputStream`, `WzAsynchInputStream`), the string-key crypto (`WzTool`, `util.AES`,
`util.BitTool`), the canvas/sound types (`common.PNG`, `common.MP3`, `util.DDSLineReader`), and the little helpers
(`common.WzHeader`, `common.WzVersion`, `common.WzDataTool`, `util.GenericUtil`). This is the widest-reaching batch since
the packet layer: 74 files outside the package open a `WzFile`, 68 handle a `WzObject`, 67 test `instanceof
WzProperty<?>`.

* **The Java signatures that Java code depends on are kept as they are, down to the unchecked casts.** `WzProperty<E>`
  still has the `(String, E, Type)` and `(String, E, Type, boolean)` constructors (via `@JvmOverloads`; the Java tests
  build trees with `new WzProperty<>(name, value, WzProperty.Type.STRING)`), `getValue()` still returns `E?`,
  `getChildren()` returns `MutableMap<String, …>?` (Java tested it for null *and* called `.put()` on it — a test does
  `mission.getChildren().put(...)`), and `getChild(name, default)` / `getChild(default, names…)` still return a `T`
  that is really a `WzEmpty`. `WzEmpty` itself is still a `WzProperty` subclass, because `QuestData` checks
  `instanceof WzEmpty`.
* **`getPropertyType()` keeps its name.** A Kotlin `val pType` would have put an implicit `getPType()` on the class as
  well, so the field is private (plain fields, no accessor) and the getter is written out. The same applies to
  `WzImage`/`WzDirectory`/`WzFile`'s name/offset/size fields and to `PNG`/`MP3`, whose getters are the API
  (`getWidth()`, `getLength()`, …). Where a private `val` shared a name with a written-out getter — `WzImage.children`,
  `WzDirectory.images`/`directories`, `WzMsPack.path` — the field is renamed (`kids`, `imgs`, `dirs`, `packPath`).
* **`@JvmOverloads` is only on `WzProperty`'s constructor**, where Java needs the three-argument form. It is *not* on
  `getChild`: the one-argument overload it would generate reads as the plain `getChild(String)`, which Java callers use
  with a null result.
* **The whole `jwzlib` package still reads binary files byte for byte.** The ports keep the arithmetic that decides
  every string and every offset: `readOffset()`'s hash ($-1$'s complement, `0x581C3F6D`, `rotateLeft` by the low five
  bits, XOR with the int at the position, plus `2 * FILE_START`), the `0xAA`/`0xAAAA` string XOR counters, the
  little-endian UTF-16 code-unit XOR, `decodeBuffer`'s block XOR, `WzTool.generateKey`'s 0x200000-byte key (fixed AES
  key, per-version IVs, the last 15-byte block), and `AES` itself (tables, row shifts, `mul` on the log/antilog
  tables). A single wrong bit in any of these makes every string in every .wz garbage, so they were translated
  expression by expression rather than rewritten.
* **The .ms pack reader keeps its ChaCha20 and key derivation intact** (`WzMsPack`): the filler length, the salt
  scramble, the FNV-1a of the salt, the seed scramble (`d + 11 * (k / 11) + (c ^ (k >> 2)) + (a ^ b)`), the two 32-byte
  keys from the file name and salt, and the table reader that restarts its counter on a block boundary.
* **Kotlin's shifts take an `Int`**, so `WzTool.rotateLeft/rotateRight` and `DDSLineReader`'s alpha-block shifts write
  `.toInt()` at the call and keep the Java parameter type (`byte`). `WzProperty.getIntValue()` keeps the Java's explicit
  `UnsupportedOperationException` for a value type it cannot convert.
* **`WzObject` keeps its raw-ish generic contract** (`E : WzObject<*, *>`, `T : WzObject<*, *>`). Java writes
  `WzObject<?, ?>` in ~2,000 places and iterates it as `for (WzObject<?, ?> n : node)`, which needs the same two
  wildcards and an `Iterable<T>` whose `iterator()` is `Iterator<T>`; `resolve()` keeps the unchecked `this as E` (it
  is what makes `WzFile` a `WzObject<WzFile, …>` without a cast), and `clear()` keeps the "image means unparse,
  anything else clears its children" split.
* **`internal` replaced Java's package-private on the members only the package uses** (`putChild`, `setXmlSource`,
  `WzImage.getOffset`, `WzEmpty`'s constructor) and on the two reader classes themselves (`WzDataReader`,
  `WzXmlReader`, both package-private in the Java); `WzMsPack` and its nested types likewise. `WzObject.getPropertyValue`
  became `internal` where Java had `protected`: only `WzFile` reads it, on another node.
* **`WzBufInputStream` keeps the Java's odd little-endian `ByteBuffer`** with absolute `get(int)` (the order does not
  affect absolute byte gets, but the map order is part of what the class does), and `WzMappedInputStream` still keeps
  its `RandomAccessFile` open for `subMap` so an image is copied out of the map without a per-byte read.
* **`PNG` still decodes the four `.wz` canvas formats and both DXT ones** through `DDSLineReader` (its arithmetic,
  including the `int` parameters that are unsigned bytes and the `(char)` casts of `unpackRBG565`, is the upstream
  Java-DDS code kept as it was), and produces the same `TYPE_4BYTE_ABGR` raster with band order `{2, 1, 0, 3}`.
* **`WzTool.isList` is unchanged, quirk included**: it returns `readInteger() != 0x31474B50`, i.e. it says a file is a
  list when it *is* a `PKG1` package. Nothing calls it (the readers decide the layout themselves), so it is ported as
  it stands rather than fixed silently.
* **`WzFile.OPENED` still caches a file per name** (`computeIfAbsent`) and `WzFile.image` still parses an image while
  holding that file's monitor, because a binary .wz's images share one stream; the XML-export path still reads a single
  image's file without listing the export.
* **`BitToolTest` compiles against the same three methods** (`toInt16`, `toInt32`, `toInt64`, all `@JvmStatic` on the
  `object`), and the ~40 Java test files that build small `WzProperty` trees (`ReactorItemEventsTest`,
  `MobRequestStateTest`, `ErelLightErdaLinkTest`, …) still compile: same constructors, same `addChild`, same
  `getChildren().put`.

### The correction sweep over the `jwzlib` port

Nothing here could be compiled (no JDK, Maven or `kotlinc` in the sandbox), so the port was re-read line by line and
the following were fixed; they are the Kotlin traps that a Java translation hits in this package.

* **Generic inference on `WzProperty`**: `WzProperty(name, null, Type.NULL)` cannot infer `E`, and a bare `null` value
  (containers, `UOL`, sound, canvas) or a `Point`/`PNG`/`MP3` value picks nothing either. Every constructor call now
  names its type argument — `Any?` for containers and null-valued nodes, `Short`/`Int`/`Float`/`Double`/`String`/
  `Long`/`Point`/`PNG`/`MP3` where the stored value is known (the four property tags in `WzProperty.parse`, the
  extended tags, `WzXmlReader.readProperty`, `WzDataReader`, and `WzFile.addDataWzProperty`, which now switches on the
  boxed value type instead of passing it to an inferred constructor).
* **`getIntValue()`/`getLongValue()`** use `when (v) { is Int -> … }`: `v == null || v is String` leaves a smart cast
  that is not usable in the following branch.
* **No `!!` left in the package.** `WzObject.getChildByPath` returns null instead (`cur?.getChild(child) ?: return
  null`), `clear()` uses `getChildren()?.clear()` so a leaf stays a no-op instead of throwing as `!!` would, and
  `WzFile.logOnce`/`WzDataReader` use `?.`/local copies.
* **Definite assignment**: Java's zero-initialised fields became `private var` with defaults (`WzImage`, `WzDirectory`,
  `WzFile`), since Kotlin requires every constructor to initialise every property.
* **`const val` is not `static final`**: `AES`'s `ROUNDS`/`BLOCK_SIZE`/`KEY_LENGTH`/`COL_SIZE`/`NUM_COLS`/`ROOT` are
  `@JvmField val` in the companion (a `const` would be inlined into callers), and `WzDataReader.WRONG_VERSION` is a
  plain `val` because it concatenates `ServerConstants.VERSION`, which is not a constant expression.
* **Kotlin does not inherit nested types into a subclass's scope**, so `WzEmpty` spells out
  `WzProperty.Type.STRING`; the companion's `parse` is lexically inside `WzProperty` and can still write `Type.NULL`.
* **`+=` on an array element** (`x[a] += x[b]`) resolves to `plusAssign` if the element type has one; `WzMsPack`'s
  ChaCha20 quarter-round writes `x[a] = x[a] + x[b]`.
* **`ByteBuffer` has no property syntax** for its getters: `WzMappedInputStream`/`WzMsPack` read `getInt()` at a
  `0L` offset (`FileChannel.map`/`ByteBuffer.map` take a `long`), and `PNG.inflateData()` keeps `index` branch-local so
  no `val` is assigned twice.
* **A `val` assigned only inside `try` does not compile** — `WzMappedInputStream`'s and `WzXmlReader`'s helpers use the
  try-expression form (`= try { … } catch …`), and `ArrayDeque.peek()` is nullable, so its callers take a local.

## Verifying without the Toolchain (and what it found)

The Toolchain needs the internet for its JDK and dependencies. When only a `kotlinc` and a set of jars are available,
`dev/verify-compile.sh` compiles one or more packages directly:

```shell
JAVA_HOME=/path/to/jdk KOTLINC=/path/to/kotlinc JARS=/path/to/jars \
    dev/verify-compile.sh net/swordie/ms/enums moe/maple/miho
```

Packages that reach into the Java-only side of the tree used to be uncheckable this way. `kotlinc` reads `.java` files
on its command line, so the script takes them in `JAVA_DEPS` and type-checks both sides in one pass:

```shell
export JAVA_HOME=/path/to/jdk
JAVA_DEPS="src/main/java/net/swordie/ms/client/character/Char.java \
  src/main/java/net/swordie/ms/loaders/DataTable.java \
  src/main/java/net/swordie/ms/loaders/FieldData.java \
  src/main/java/net/swordie/ms/loaders/containerclasses/FieldInfo.java \
  src/main/java/net/swordie/ms/client/character/skills/temp/CharacterTemporaryStat.java \
  src/main/java/net/swordie/ms/constants/QuestConstants.java \
  src/main/java/net/swordie/ms/constants/ItemConstants.java \
  src/main/java/net/swordie/ms/client/character/skills/Option.java \
  src/main/java/net/swordie/ms/client/character/skills/info/ToBaseStat.java \
  src/main/java/net/swordie/ms/constants/BossConstants.java \
  src/main/java/net/swordie/ms/constants/OzConstants.java" \
  KOTLINC=/path/to/kotlinc JARS=/path/to/jars \
  dev/verify-compile.sh net/swordie/ms/enums:net/swordie/ms/util/ResetClock.kt:net/swordie/ms/util/FileTime.kt
```

That command is what proved this batch: **139 Kotlin enum files plus 11 Java dependency files, 0 errors in `enums`**.
The only remaining diagnostics are 9 inside `util/FileTime.kt` and `util/ResetClock.kt`, all from `OutPacket` and
`ServerFeatures` not being on the command line — the same pre-existing state as before this batch, not enum fallout.
Mixed compilation does not produce `.class` files for the Java inputs (that still needs `javac`), so it checks the
Kotlin side against the Java declarations rather than building a runnable tree.

**A converted class keeps its Java callers only if every member they name still exists.** Two checks matter, because
both have caught real breakage in this port:

* `Class.member` in Java (a field, a constant, a static call) — grep the Java tree for the class name and compare
  against the Kotlin declarations.
* `Class::member` — a method reference does not match `Class.member`, so a plain field grep misses it.
  `FeatureDates.WINTER_DATES::contains` in `WorldFeatureStore` was lost exactly this way; the field had to go back to
  `@JvmField val` (a Kotlin `val` compiles to a private field plus a getter, and only `@JvmField` gives Java a field).

A good check is to take the deleted `.java` out of git (`git show <commit>^:path`), extract its `public` members, and
confirm each one is declared in the Kotlin. Kotlin properties surface as `getX()`/`setX()` on the Java side, so
`var y` already covers `getY()`/`setY()`; a `val` never covers `setX()`.

**Running it for the first time found real errors that the line-by-line review had missed**, which is why it is now
part of the routine for every batch:

| Where | What was wrong | Fix |
| ----- | -------------- | --- |
| `moe.maple.miho.line.MutableLine` | declared `class`, so `Foothold` could not extend it — Kotlin classes are final by default | `open class` |
| `moe.maple.miho.line.ImmutableLine` | called `compX`/`compY`/`plot` without the `Line` companion receiver | `Line.compX(...)` |
| `moe.maple.miho.rect.PackedRect` | `x(rect)`/`y(rect)`/`w(rect)`/`h(rect)` return `Short`; Java widened implicitly, Kotlin does not | private `xi`/`yi`/`wi`/`hi` for the arithmetic, public signatures unchanged |
| `moe.maple.miho.space.PhysicalSpace2D` | the `bst`/`quad` imports were missing; `AbstractQuad` had no `stream()`; `streamQuads` used Kotlin's `flatMap` | imports, `stream() = values.stream()`, `java.util.Arrays.stream(quads)` |
| `net.swordie.ms.jwzlib.WzObject` | the Java's raw self-referential bound (`E extends WzObject`) is the *finite bound restriction* in Kotlin | `abstract class WzObject<E : WzObject<E, *>, T : WzObject<*, *>>` |
| `net.swordie.ms.jwzlib` | a star-projected `T` is not a `WzObject<*, *>` | the unchecked cast the Java made implicitly |
| `net.swordie.ms.jwzlib.WzXmlReader` | Kotlin does not see a Java interface's static `newFactory()` | `XMLInputFactory::class.java.getMethod("newFactory").invoke(null)` |
| `net.swordie.ms.connection.Packet` | `clone()` has to be `open`: `Any.clone()` is protected and final, and the Java overrode it in `InPacket`/`OutPacket` | `public open fun clone()` |
| `constants/FeatureDates` | `import java.util.Set` makes every `Set` in the file the Java type, so returning a Kotlin `setOf` is a type mismatch | drop the import, return a Kotlin `Set` |
| `constants/FeatureDates` | a `java.util.Set<Feature>` field cannot be initialised from `setOf`/`EnumSet.of` without a cast | no caller needed it: replaced by a `winterDates()` returning a Kotlin `Set` |
| `constants/FeatureValues` | `EnumMap`, `Collections` are not default imports | add `java.util.EnumMap` / `java.util.Collections` |

The enums batch also had to deal with the Kotlin keyword `val` (the Java field `val` is `v` here; `getVal()` keeps
the Java name) and with `Enum.name` being final (`MaplePlannerRowType`'s field is `rowName`, `DimensionalMirrorType`'s
is `name_`).

The rest of the enums (the 59 files with bodies) were generated from the Java by a throwaway converter and then
finished by hand. `dev/enum-fixups.py` keeps the hand part reproducible and lists what a mechanical translation cannot
get right:

| Where | What was wrong | Fix |
| ----- | -------------- | --- |
| every `byte` getter | Java widens `byte` to `int` in comparisons; Kotlin refuses `Int == Byte` | the field is stored as `Int`, `getVal()` narrows with `.toByte()`, call sites compare ints |
| `BossCooldown`, `DBChar`, `ExpIncreaseInfoFlags` | Java literals `0x80000000` and `0xFFFFFFFFFFFFFFFFL` do not fit Kotlin's `Int`/`Long` | `(0x80000000).toInt()`, `(0xFFFFFFFFFFFFFFFFUL).toLong()` |
| `DBChar` | Kotlin has no `&`/`\|`/`^` operators and no implicit `long`/`int` widening | `.and(...)`, `.or(...)`, `.xor(...)`, `!= 0L` |
| `BaseStat` | the parameter `Char` is `net.swordie.ms.client.character.Char`, not `kotlin.Char` | imported as `CChar` |
| `ResolutionType` | `toString()` in a Kotlin enum must `override` | `override fun toString()` |
| `DimensionalMirrorType`, `InvType` | a field named `name` / a method `toString` collides with `Enum` | `name_`, `override` |
| `BaseStat.getFromCTS` | a Java 21 `switch` whose arms are statements (`stats.put(...)`) | `when` with `stats[key] = value` arms |
| `WeatherEffNoticeType` | `DataTable.cached(...)` returns a `Supplier<Set<Integer>>` | explicit `Supplier<Set<Int>>` with typed lambda parameters |
| `ItemGrade`, `TSIndex`, `MaplePlannerTab` | the Java returns `null` from `Short`- and `String`-returning members | nullable Kotlin types; callers are Java, which never saw a `null`-safety marker |

## Still Maven-only

The fat jar (`bin/maplestory-<version>.jar`, with the log4j `Multi-Release` manifest entry and the merged
`META-INF/services`) is a Maven Shade product. `./kotlin package` makes an executable jar with the dependencies kept
as jars inside it, which runs the same `net.swordie.ms.Server` main class; the build output paths in the scripts
(`Start Server.bat` looks for `bin/maplestory-*.jar`) still expect the Maven jar, so keep building with Maven for
release jars until that is moved over.
