package net.swordie.webapi;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.client.User;
import net.swordie.ms.util.UserUtil;
import net.swordie.orm.dao.SworDaoFactory;
import net.swordie.orm.dao.UserDao;

public final class AccountEmail {

    public static final int MAX_LENGTH = 255;

    public interface Owners {
        Integer ownerOf(String email);
    }

    private AccountEmail() {
    }

    public static Owners database() {
        UserDao userDao = (UserDao) SworDaoFactory.getByClass(User.class);
        return email -> {
            User user = userDao.getByEmail(email);
            return user == null ? null : user.getId();
        };
    }

    public static String check(Object value, int userId, Owners owners) {
        String email = value instanceof String s ? UserUtil.optionalEmail(s) : null;
        if (email == null || email.length() > MAX_LENGTH || !UserUtil.isValidEmail(email)) {
            throw new BadRequestException("That is an invalid email.");
        }
        Integer owner = owners.ownerOf(email);
        if (owner != null && owner != userId) {
            throw new ClientErrorException("This email is already in use.", Response.Status.CONFLICT);
        }
        return email;
    }
}
