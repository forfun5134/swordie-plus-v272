package net.swordie.webapi.routes;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ForbiddenException;
import net.swordie.ms.Server;
import net.swordie.ms.client.User;
import net.swordie.ms.enums.AccountType;
import net.swordie.orm.connection.HikariCPDataSource;

import java.sql.Connection;
import java.sql.SQLException;

public abstract class BaseResource {

    public User authorize(String token, int userId) {
        if (token == null) {
            throw new BadRequestException("Your session has expired. Please relog in order to continue.");
        }

        var user = Server.getInstance().getUserFromAuthToken(token);
        if (user == null || userId != user.getId()) {
            throw new ForbiddenException("Invalid token");
        }

        return user;
    }

    public User authorize(String token) {
        if (token == null) {
            throw new BadRequestException("Your session has expired. Please relog in order to continue.");
        }

        var user = Server.getInstance().getUserFromAuthToken(token);
        if (user == null) {
            throw new ForbiddenException("Invalid token");
        }

        return user;
    }

    /** @return the logged-in user, if their account type is Admin */
    protected User requireAdmin(String token) {
        User user = authorize(token);
        if (user.getAccountType() != AccountType.Admin) {
            throw new ForbiddenException("This page is for admin accounts only.");
        }
        return user;
    }

    /** @return a connection to the server's database; the pool's connections don't commit on their own */
    protected Connection connection() throws SQLException {
        return HikariCPDataSource.getConnection();
    }

    /** @return this test server shares the live server's database, so it saves no settings */
    protected boolean sharesLiveDatabase() {
        return Server.sharesLiveDatabase();
    }

}
