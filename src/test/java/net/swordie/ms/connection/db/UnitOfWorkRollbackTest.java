package net.swordie.ms.connection.db;

import org.junit.Test;
import org.mockito.Mockito;

import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

/** A rollback after a failure: done, or when it fails too, kept on the failure that caused it. */
public class UnitOfWorkRollbackTest {

    @Test
    public void aFailedRollbackStaysWithTheFailure() throws SQLException {
        Connection con = Mockito.mock(Connection.class);
        SQLException rollbackFailure = new SQLException("connection lost");
        Mockito.doThrow(rollbackFailure).when(con).rollback();
        Exception failure = new IllegalStateException("save failed");

        UnitOfWork.rollback(con, failure);

        assertEquals(1, failure.getSuppressed().length);
        assertSame(rollbackFailure, failure.getSuppressed()[0]);
    }

    @Test
    public void aRollbackThatWorksLeavesTheFailureAlone() throws SQLException {
        Connection con = Mockito.mock(Connection.class);
        Exception failure = new IllegalStateException("save failed");

        UnitOfWork.rollback(con, failure);

        Mockito.verify(con).rollback();
        assertEquals(0, failure.getSuppressed().length);
    }
}
