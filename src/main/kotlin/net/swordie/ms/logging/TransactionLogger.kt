package net.swordie.ms.logging

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.items.Item
import net.swordie.orm.dao.SworDaoFactory
import net.swordie.orm.dao.TradeTransactionDao
import org.apache.logging.log4j.LogManager
import java.util.UUID
import java.util.concurrent.locks.ReentrantLock

/**
 * The trade log: items and mesos that change hands are queued here and written in small batches.
 *
 * The lock is re-entrant and covers the queue and the flush, because [addTradeTransaction] can be called from a field
 * thread while another one is flushing.
 */
object TransactionLogger {

    private const val MAX_QUEUE_SIZE = 1

    private val log = LogManager.getLogger()
    private val lock = ReentrantLock()

    /** Resolved on first use, not in the class initialiser: the dao factory is only ready once the DB is set up. */
    private val tradeTransactionDao: TradeTransactionDao by lazy {
        SworDaoFactory.getByClass(TradeTransaction::class.java) as TradeTransactionDao
    }

    private val transactionQueue = ArrayList<TradeTransaction>()

    @JvmStatic
    fun addTradeTransaction(tradeUuid: UUID, item: Item, from: Char, to: Char) {
        queue(TradeTransaction.fromTrade(tradeUuid, item, from, to))
    }

    @JvmStatic
    fun addTradeTransaction(tradeUuid: UUID, money: Long, from: Char, to: Char) {
        if (money == 0L) {
            return
        }
        queue(TradeTransaction.fromTrade(tradeUuid, money, from, to))
    }

    @JvmStatic
    fun addDropTransaction(item: Item, from: Char, to: Char) {
        queue(TradeTransaction.fromDrop(item, from, to))
    }

    @JvmStatic
    fun addDropTransaction(money: Long, from: Char, to: Char) {
        if (money == 0L) {
            return
        }
        queue(TradeTransaction.fromDrop(money, from, to))
    }

    private fun queue(tt: TradeTransaction) {
        lock.lock()
        try {
            transactionQueue.add(tt)
            if (transactionQueue.size >= MAX_QUEUE_SIZE) {
                flush()
            }
        } finally {
            lock.unlock()
        }
    }

    private fun flush() {
        lock.lock()
        try {
            tradeTransactionDao.saveOrUpdate(transactionQueue)
            transactionQueue.clear()
        } catch (e: RuntimeException) {
            // the trade or drop itself goes on; the rows stay queued for the next flush
            log.error("Could not write ${transactionQueue.size} trade log row(s): ${e.message}")
        } finally {
            lock.unlock()
        }
    }
}
