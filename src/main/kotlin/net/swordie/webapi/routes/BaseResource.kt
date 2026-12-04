package net.swordie.webapi.routes

import jakarta.ws.rs.BadRequestException
import jakarta.ws.rs.ForbiddenException
import net.swordie.ms.Server
import net.swordie.ms.client.User
import net.swordie.ms.enums.AccountType
import net.swordie.orm.connection.HikariCPDataSource
import java.sql.Connection
import java.sql.SQLException

abstract class BaseResource {

    fun authorize(token: String?, userId: Int): User {
        if (token == null) {
            throw BadRequestException("Your session has expired. Please relog in order to continue.")
        }

        val user = Server.getInstance().getUserFromAuthToken(token)
        if (user == null || userId != user.getId()) {
            throw ForbiddenException("Invalid token")
        }

        return user
    }

    fun authorize(token: String?): User {
        if (token == null) {
            throw BadRequestException("Your session has expired. Please relog in order to continue.")
        }

        val user = Server.getInstance().getUserFromAuthToken(token)
        if (user == null) {
            throw ForbiddenException("Invalid token")
        }

        return user
    }

    /** @return the logged-in user, if their account type is Admin */
    protected fun requireAdmin(token: String?): User {
        val user = authorize(token)
        if (user.getAccountType() != AccountType.Admin) {
            throw ForbiddenException("This page is for admin accounts only.")
        }
        return user
    }

    /** @return a connection to the server's database; the pool's connections don't commit on their own */
    @Throws(SQLException::class)
    protected fun connection(): Connection = HikariCPDataSource.getConnection()

    /** @return this test server shares the live server's database, so it saves no settings */
    protected fun sharesLiveDatabase(): Boolean = Server.sharesLiveDatabase()
}
