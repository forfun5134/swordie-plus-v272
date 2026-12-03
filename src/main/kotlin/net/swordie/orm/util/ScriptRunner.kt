package net.swordie.orm.util

/*
 * Slightly modified version of the com.ibatis.common.jdbc.ScriptRunner class
 * from the iBATIS Apache project. Only removed dependency on Resource class
 * and a constructor
 */
/*
 *  Copyright 2004 Clinton Begin
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

import org.apache.logging.log4j.LogManager
import java.io.IOException
import java.io.LineNumberReader
import java.io.PrintWriter
import java.io.Reader
import java.sql.Connection
import java.sql.SQLException
import java.sql.Statement

/**
 * Tool to run database scripts
 *
 * The Java's `try`/`finally` blocks are written out, not turned into `use {}`: kotlinc cannot resolve `use` against
 * `java.sql.Connection` (it is not `AutoCloseable` from Kotlin's side without the JDK's own types on the classpath
 * here), and `statement.close()` is already wrapped in its own swallow-the-exception `try`.
 */
class ScriptRunner(
    private val connection: Connection,
    private val autoCommit: Boolean,
    private val stopOnError: Boolean,
) {

    private var logWriter: PrintWriter? = PrintWriter(System.out)
    private var errorLogWriter: PrintWriter? = PrintWriter(System.err)

    private var delimiter: String = DEFAULT_DELIMITER
    private var fullLineDelimiter: Boolean = false

    fun setDelimiter(delimiter: String, fullLineDelimiter: Boolean) {
        this.delimiter = delimiter
        this.fullLineDelimiter = fullLineDelimiter
    }

    /**
     * Setter for logWriter property
     *
     * @param logWriter
     * - the new value of the logWriter property
     */
    fun setLogWriter(logWriter: PrintWriter?) {
        this.logWriter = logWriter
    }

    /**
     * Setter for errorLogWriter property
     *
     * @param errorLogWriter
     * - the new value of the errorLogWriter property
     */
    fun setErrorLogWriter(errorLogWriter: PrintWriter?) {
        this.errorLogWriter = errorLogWriter
    }

    /**
     * Runs an SQL script (read in using the Reader parameter)
     *
     * @param reader
     * - the source of the script
     */
    @Throws(IOException::class, SQLException::class)
    fun runScript(reader: Reader) {
        try {
            val originalAutoCommit = connection.autoCommit
            try {
                if (originalAutoCommit != this.autoCommit) {
                    connection.autoCommit = this.autoCommit
                }
                runScript(connection, reader)
            } finally {
                connection.autoCommit = originalAutoCommit
            }
        } catch (e: IOException) {
            throw e
        } catch (e: SQLException) {
            throw e
        } catch (e: Exception) {
            throw RuntimeException("Error running script.  Cause: " + e, e)
        }
    }

    /**
     * Runs an SQL script (read in using the Reader parameter) using the
     * connection passed in
     *
     * @param conn
     * - the connection to use for the script
     * @param reader
     * - the source of the script
     * @throws SQLException
     * if any SQL errors occur
     * @throws IOException
     * if there is an error reading from the Reader
     */
    @Throws(IOException::class, SQLException::class)
    private fun runScript(conn: Connection, reader: Reader) {
        var command: StringBuffer? = null
        try {
            val lineReader = LineNumberReader(reader)
            var line: String? = null
            while (lineReader.readLine().also { line = it } != null) {
                if (command == null) {
                    command = StringBuffer()
                }
                var trimmedLine = line!!.trim()
                // "statement; -- comment": the comment used to hide the ';', so the statement was glued to the
                // following lines (and the comment then commented out everything after it)
                val lastDelim = line!!.lastIndexOf(getDelimiter())
                if (!fullLineDelimiter && lastDelim >= 0
                    && line!!.substring(lastDelim + getDelimiter().length).trim().startsWith("--")
                ) {
                    line = line!!.substring(0, lastDelim + getDelimiter().length)
                    trimmedLine = line!!.trim()
                }
                if (trimmedLine.startsWith("--")) {
                    println(trimmedLine)
                } else if (trimmedLine.length < 1
                    || trimmedLine.startsWith("//")
                ) {
                    // Do nothing
                } else if (trimmedLine.length < 1
                    || trimmedLine.startsWith("--")
                ) {
                    // Do nothing
                } else if (!fullLineDelimiter
                    && trimmedLine.endsWith(getDelimiter())
                    || fullLineDelimiter
                    && trimmedLine == getDelimiter()
                ) {
                    command!!.append(
                        line!!.substring(0, line!!.lastIndexOf(getDelimiter()))
                    )
                    command!!.append(" ")
                    val statement = conn.createStatement()

                    println(command!!)

                    var hasResults = false
                    if (stopOnError) {
                        hasResults = statement.execute(command!!.toString())
                    } else {
                        try {
                            statement.execute(command!!.toString())
                        } catch (e: SQLException) {
                            e.fillInStackTrace()
                            printlnError("Error executing: " + command!!)
                            printlnError(e)
                        }
                    }

                    if (autoCommit && !conn.autoCommit) {
                        conn.commit()
                    }

                    val rs = statement.resultSet
                    if (hasResults && rs != null) {
                        val md = rs.metaData
                        val cols = md.columnCount
                        for (i in 0 until cols) {
                            val name = md.getColumnLabel(i)
                            print("$name\t")
                        }
                        println("")
                        while (rs.next()) {
                            for (i in 0 until cols) {
                                val value = rs.getString(i)
                                print("$value\t")
                            }
                            println("")
                        }
                    }

                    command = null
                    try {
                        statement.close()
                    } catch (e: Exception) {
                        // Ignore to workaround a bug in Jakarta DBCP
                    }
                    Thread.yield()
                } else {
                    command!!.append(line)
                    command!!.append(" ")
                }
            }
            if (command != null && command!!.toString().trim().isNotEmpty()) {
                // a statement without its closing delimiter: it was never run, so the script didn't do its job
                throw SQLException(
                    "The script ends with a statement that has no '" + getDelimiter() + "': "
                            + command!!.toString().trim()
                )
            }
            if (!autoCommit) {
                conn.commit()
            }
        } catch (e: SQLException) {
            e.fillInStackTrace()
            printlnError("Error executing: " + command)
            printlnError(e)
            throw e
        } catch (e: IOException) {
            e.fillInStackTrace()
            printlnError("Error executing: " + command)
            printlnError(e)
            throw e
        } finally {
            conn.rollback()
            flush()
        }
    }

    private fun getDelimiter(): String = delimiter

    private fun print(o: Any?) {
        if (logWriter != null) {
            log.info(o)
        }
    }

    private fun println(o: Any?) {
        if (logWriter != null) {
            logWriter!!.println(o)
        }
    }

    private fun printlnError(o: Any?) {
        if (errorLogWriter != null) {
            errorLogWriter!!.println(o)
        }
    }

    private fun flush() {
        if (logWriter != null) {
            logWriter!!.flush()
        }
        if (errorLogWriter != null) {
            errorLogWriter!!.flush()
        }
    }

    companion object {
        private val log = LogManager.getLogger(ScriptRunner::class.java)

        private const val DEFAULT_DELIMITER = ";"
    }
}
