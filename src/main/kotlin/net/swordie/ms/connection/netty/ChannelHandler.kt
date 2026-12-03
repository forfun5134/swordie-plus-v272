package net.swordie.ms.connection.netty

import io.netty.channel.ChannelHandlerContext
import io.netty.channel.ChannelPipeline
import io.netty.channel.SimpleChannelInboundHandler
import io.netty.handler.timeout.IdleState
import io.netty.handler.timeout.IdleStateEvent
import io.netty.handler.timeout.IdleStateHandler
import net.swordie.ms.Server
import net.swordie.ms.ServerConstants
import net.swordie.ms.client.Client
import net.swordie.ms.client.User
import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.CharacterMutation
import net.swordie.ms.client.character.union.ChampionRaid
import net.swordie.ms.connection.InPacket
import net.swordie.ms.constants.ServerFeatures
import net.swordie.ms.enums.ChatType
import net.swordie.ms.handlers.ClientRequestLock
import net.swordie.ms.handlers.Handler
import net.swordie.ms.handlers.header.InHeader
import net.swordie.ms.util.ErrorLogger
import net.swordie.ms.util.HandleTimeInfo
import net.swordie.ms.util.PerfLog
import net.swordie.ms.util.Util
import net.swordie.ms.world.TransferInfo
import net.swordie.orm.dao.SworDaoFactory
import net.swordie.orm.dao.UserDao
import org.apache.logging.log4j.LogManager
import java.io.File
import java.io.IOException
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap

/**
 * The game connection's pipeline head: reads the [InPacket]s [PacketDecoder] produced, finds the handler registered for
 * the opcode, invokes it, and keeps the connection's state (character, login, saves) in step.
 *
 * Handlers are found by scanning `src/main/java/net/swordie/ms/handlers` for `@Handler` methods at start-up
 * ([initHandlers]), which is why a hot-load can re-register them.
 *
 * The dispatcher is `open` because the tests build it directly (`new ChannelHandler(false)`); everything on the
 * inheritance path from [SimpleChannelInboundHandler] has to stay visible to Netty.
 */
class ChannelHandler : SimpleChannelInboundHandler<InPacket> {

    constructor(autoRelease: Boolean) : super(autoRelease)

    override fun userEventTriggered(ctx: ChannelHandlerContext, evt: Any) {
        if (evt is IdleStateEvent && evt.state() == IdleState.READER_IDLE) {
            val client = ctx.channel().attr(NettyClient.CLIENT_KEY).get()
            log.info("Closing a connection that sent nothing for too long: {}", ctx.channel().remoteAddress())
            if (client != null) {
                client.close()
            } else {
                ctx.close()
            }
            return
        }
        super.userEventTriggered(ctx, evt)
    }

    override fun channelInactive(ctx: ChannelHandlerContext) {
        log.debug("[ChannelHandler] | Channel inactive.")

        val client = ctx.channel().attr(NettyClient.CLIENT_KEY).get() as Client?
        if (client != null && client.fieldTestGate) {
            log.info(
                "[Test] {} field test: connection closed at {}. Out held back: {}. Out not on the allow list: {}. In not handled: {}",
                client.logWho(), System.currentTimeMillis() % LOG_CLOCK, client.fieldTestHeldSummary(),
                client.fieldTestNotListedSummary(), client.fieldTestUnhandledSummary(),
            )
        }
        if (client != null) {
            val user = client.user
            // a Champion Raid hands the session back to the character that entered it
            val chr = ChampionRaid.onDisconnect(client.chr)
            if (chr != null && !chr.isChangingChannel && client === chr.client) {
                // the client is gone without getting a new connection, and that is not expected
                LogoutsInProgress.run(chr.user?.id ?: 0, chr::logout)
            } else if (chr != null) {
                // changing channel, or the client changed (this runs after handleMigrateIn)
                // Remove the character from the channel of the connection that just closed; if a new connection already
                // owns the character, chr.getClient() would remove it from the new channel instead.
                client.channelInstance?.removeChar(chr)
                val worldId = chr.world.worldId.`val`
                val transfer = Server.getInstance().getTransferInfo(chr.id, worldId)
                transfer?.setState(TransferInfo.State.Removed)
                saveOnClose(chr.user, chr)
            } else if (user != null && user.currentChr != null) {
                // login: handleMigrateIn was too early, just save the user
                var world = user.currentWorld
                if (world == null) {
                    world = user.currentChr.world
                }
                if (world != null) {
                    val transfer = Server.getInstance().getTransferInfo(user.currentChr.id, world.worldId.`val`)
                    transfer?.setState(TransferInfo.State.Removed)
                }
                saveOnClose(user, null)
            } else if (user != null) {
                // from character select => alt+f4/crash: save the user, and make it wait before logging in again
                LogoutsInProgress.run(user.id) {
                    saveOnClose(user, null)
                    Server.getInstance().removeUser(user)
                }
            }
        }
        val nettyClient = ctx.channel().attr(NettyClient.CLIENT_KEY).get()
        nettyClient?.close()
    }

    override fun channelRead0(ctx: ChannelHandlerContext, inPacket: InPacket) {
        val client = ctx.channel().attr(NettyClient.CLIENT_KEY).get() as Client
        val chr = client.chr
        var op = inPacket.decodeShort()
        if (op >= InHeader.BEGIN_USER.value && client.encryptedHeaderToNormalHeaders.isNotEmpty()) {
            op = client.encryptedHeaderToNormalHeaders.getOrDefault(op, -1)
        }
        TempSkillBarWatch.onIn(client, op, inPacket.getLength())
        SwitchCharWatch.onIn(client, op, inPacket.getLength())
        val inHeader = InHeader.getInHeaderByOp(op)
        if (client.fieldTestGate && (inHeader == null || inHeader.name !in NettyClient.FIELD_TEST_IN_ALLOW)) {
            // v271 field test: the in-game In numbers are still v265's, so nothing is handled; the first of each is logged
            if (client.noteUnhandledByFieldTest(op.toInt() and OP_MASK)) {
                if (FieldGateMode.isHold() || inHeader == null) {
                    log.info(
                        "[Test] {} field test: In {} (v265 name {}), {} bytes at {}, not handled | {}",
                        client.logWho(), op.toInt() and OP_MASK, inHeader, inPacket.getUnreadAmount(),
                        System.currentTimeMillis() % LOG_CLOCK, inPacket,
                    )
                } else {
                    log.warn(
                        "[Test] {} field test: In {} ({}) is not on the allow list",
                        client.logWho(), op.toInt() and OP_MASK, inHeader,
                    )
                }
            }
            if (FieldGateMode.isHold() || inHeader == null) {
                ClientRequestLock.release(client, op)
                return
            }
        }
        if (client.fieldTestGate && client.noteHandledByFieldTest(op.toInt() and OP_MASK)) {
            log.info(
                "[Test] {} field test: In {} {}, {} bytes at {}, handled | {}",
                client.logWho(), op.toInt() and OP_MASK, inHeader, inPacket.getUnreadAmount(),
                System.currentTimeMillis() % LOG_CLOCK, inPacket,
            )
        }
        if (chr != null && chr.isDebugMode && ClientRequestLock.isLocking(Short.toUnsignedInt(op))) {
            // debug mode: the requests the client then waits on an answer for (a stuck one locks portals, NPCs, items)
            chr.chatMessage(
                ChatType.Mob,
                "[request] " + (inHeader?.name ?: "?") + " (" + Short.toUnsignedInt(op) + ")",
            )
        }
        if (inHeader == null) {
            handleUnknown(inPacket, op, chr)
            return
        }
        if (Server.DEBUG && !InHeader.isSpamHeader(inHeader)) {
            log.debug(
                "[In]\t| {}, {}/0x{}, {}\t| {}", inHeader, op, Integer.toHexString(op.toInt()).uppercase(),
                client.logWho(), inPacket,
            )
        }
        if (chr == null && op >= InHeader.BEGIN_USER.value) {
            // leftover packets from in game after logging out
            return
        }

        val method = handlers[inHeader]
        val start = System.currentTimeMillis()
        val perf = PerfLog.start()
        val nanos = System.nanoTime()
        try {
            if (chr != null && CharacterMutation.isQuarantined(chr)) {
                client.close()
                return
            }
            if (method == null) {
                handleUnknown(inPacket, op, chr)
            } else {
                val clazz = method.parameterTypes[0]
                try {
                    if (method.parameterTypes.size == 3) {
                        method.invoke(this, chr, inPacket, inHeader)
                    } else if (clazz == Client::class.java) {
                        method.invoke(this, client, inPacket)
                    } else if (clazz == Char::class.java) {
                        method.invoke(this, chr, inPacket)
                    } else {
                        log.error("Unhandled first param type of handler {}, type = {}", method.name, clazz)
                    }
                    if (inPacket.getUnreadAmount() > 0) {
                        InLayoutLog.leftover(inHeader, op.toInt() and OP_MASK, inPacket)
                    }
                } catch (e: IllegalAccessException) {
                    handlerFailed(client, inHeader, op, inPacket, chr, e)
                } catch (e: InvocationTargetException) {
                    handlerFailed(client, inHeader, op, inPacket, chr, e)
                }
            }
        } finally {
            PacketMetrics.INSTANCE.received(inHeader.name, System.nanoTime() - nanos)
            inPacket.release()
            PerfLog.end("packet", inHeader.name, perf)
            if (Server.DEBUG_PACKET_TIMES) {
                addTimeInfo(inHeader, start)
            }
        }
    }

    /** A handler that threw: metrics, the layout log, and (once per header and cause) a log line. */
    private fun handlerFailed(
        client: Client,
        inHeader: InHeader,
        op: Short,
        inPacket: InPacket,
        chr: Char?,
        e: ReflectiveOperationException,
    ) {
        val cause = (e as? InvocationTargetException)?.cause ?: e
        PacketMetrics.INSTANCE.failed(inHeader.name, cause)
        if (InLayoutLog.isPastEnd(e)) {
            InLayoutLog.pastEnd(inHeader, op.toInt() and OP_MASK, inPacket)
        }
        val details = Server.DEBUG || inHeader.isAlwaysShowExceptions ||
            (Server.SHOW_EXCEPTIONS && !inHeader.isIgnoreShowExceptions)
        if (!details) {
            logHandlerErrorOnce(inHeader, chr, cause)
        } else {
            if (inHeader == InHeader.MIGRATE_IN) {
                ErrorLogger.logAsClientError(cause)
            }
            log.error("ChannelHandler.channelRead0", cause)
        }
        ClientRequestLock.releaseFailed(client, op)
    }

    private fun addTimeInfo(header: InHeader, start: Long) {
        val timeTaken = System.currentTimeMillis() - start
        timeInfo.computeIfAbsent(header) { HandleTimeInfo(it) }.addInfo(timeTaken)
    }

    private fun handleUnknown(inPacket: InPacket, opCode: Short, chr: Char?) {
        val header = InHeader.getInHeaderByOp(opCode)
        if (chr != null) {
            // a dropped request the client waits on would leave it locked
            ClientRequestLock.release(chr.client, opCode)
        }
        if (!InHeader.isSpamHeader(header)) {
            log.debug(
                "Unhandled opcode {}/0x{}, packet {}",
                opCode, Integer.toHexString(opCode.toInt()).uppercase(), inPacket,
            )
            // keep samples of unnamed/unhandled packets to help identify them (logs/unknown_packets.log)
            UnknownPacketLog.record("in", opCode.toInt(), header, inPacket, chr)
        }
    }

    /** A handler failure without the details flags: one line per header and cause, without the stack. */
    private fun logHandlerErrorOnce(inHeader: InHeader, chr: Char?, cause: Throwable) {
        val key = "$inHeader $cause"
        if (loggedHandlerErrors.size < LOGGED_HANDLER_ERRORS_MAX && loggedHandlerErrors.add(key)) {
            val at = cause.stackTrace
            log.error(
                "Handler {} failed for character {}: {} at {}",
                inHeader, chr?.id ?: 0, cause, if (at.isNotEmpty()) at[0] else "?",
            )
        }
    }

    override fun exceptionCaught(ctx: ChannelHandlerContext, cause: Throwable) {
        if (cause is IOException) {
            log.debug("Client forcibly closed the game.")
        } else {
            log.error("ChannelHandler.exceptionCaught", cause)
        }
    }

    companion object {
        private val log = LogManager.getRootLogger()

        /** The test log lines show the clock modulo this, and the opcode as an unsigned short. */
        private const val LOG_CLOCK = 100000
        private const val OP_MASK = 0xFFFF

        private val userDao: UserDao = SworDaoFactory.getByClass(User::class.java) as UserDao

        /** Handling time per In header, for the shutdown report; every event loop writes it. */
        @JvmField
        val timeInfo: MutableMap<InHeader, HandleTimeInfo> = ConcurrentHashMap()

        /** Handler failures already logged without details (header and cause), so each shows once. */
        private val loggedHandlerErrors: MutableSet<String> = ConcurrentHashMap.newKeySet()
        private const val LOGGED_HANDLER_ERRORS_MAX = 1000

        /**
         * The `@Handler` methods by opcode; re-registered by the hot-load while packets are handled.
         *
         * A field rather than a property: the tests swap entries through
         * `ChannelHandler.class.getDeclaredField("handlers")`, so the name has to stay on the class.
         */
        private val handlers: MutableMap<InHeader, Method> = ConcurrentHashMap()

        @JvmStatic
        fun initHandlers(mayOverride: Boolean) {
            val start = System.currentTimeMillis()
            val files = HashSet<File>()
            Util.findAllFilesInDirectory(files, File(ServerConstants.HANDLERS_DIR))
            for (file in files) {
                try {
                    val className = file.path
                        .replace(Regex("[\\\\|/]"), ".")
                        .split("src\\.main\\.java\\.".toRegex())[1]
                        .replace(Regex("\\.java"), "")
                    val clazz = Class.forName(className)
                    for (method in clazz.methods) {
                        val handler = method.getAnnotation(Handler::class.java) ?: continue
                        val header = handler.op
                        if (header != InHeader.NO) {
                            if (handlers.containsKey(header) && !mayOverride) {
                                throw IllegalArgumentException(
                                    String.format(
                                        "Multiple handlers found for header %s! Had method %s, but also found %s.",
                                        header, handlers[header]!!.name, method.name,
                                    ),
                                )
                            }
                            handlers[header] = method
                        }
                        for (h in handler.ops) {
                            handlers[h] = method
                        }
                    }
                } catch (e: ClassNotFoundException) {
                    log.error("Could not load a handler class", e)
                }
            }
            log.info("Initialized {} handlers in {}ms.", handlers.size, System.currentTimeMillis() - start)
        }

        /** Puts the reaper for connections that never speak first into the pipeline (0 = off). */
        @JvmStatic
        fun addIdleReaper(pipeline: ChannelPipeline) {
            addIdleReaper(pipeline, ServerFeatures.getInt(ServerFeatures.Feature.CONNECTION_IDLE_SECONDS))
        }

        @JvmStatic
        fun addIdleReaper(pipeline: ChannelPipeline, idleSeconds: Int) {
            if (idleSeconds > 0) {
                pipeline.addFirst(SilentSinceConnectReaper(idleSeconds))
            }
        }

        /** A failed save is logged and the connection is still cleaned up; the rows it missed stay unsaved. */
        private fun saveOnClose(user: User?, chr: Char?) {
            try {
                userDao.saveOrUpdate(user, chr)
            } catch (e: Exception) {
                log.error(
                    "Save on disconnect failed for login " + (user?.id ?: 0) +
                        (chr?.let { ", character ${chr.id}" } ?: "") + ": " + e.message,
                )
            }
        }
    }

    /** Closes a connection that never sent anything before [idleSeconds]; removed as soon as one packet arrives. */
    private class SilentSinceConnectReaper(idleSeconds: Int) : IdleStateHandler(idleSeconds, 0, 0) {

        override fun channelRead(ctx: ChannelHandlerContext, msg: Any) {
            super.channelRead(ctx, msg)
            if (ctx.pipeline().context(this) != null) {
                ctx.pipeline().remove(this)
            }
        }
    }
}
