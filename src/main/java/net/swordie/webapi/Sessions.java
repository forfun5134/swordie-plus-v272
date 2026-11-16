package net.swordie.webapi;

import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.orm.dao.SworDaoFactory;
import net.swordie.orm.dao.UserDao;

public final class Sessions {

    private static final UserDao userDao = (UserDao) SworDaoFactory.getByClass(User.class);
    private static final long CLOSE_WAIT_MS = 10_000;
    private static final long POLL_MS = 100;

    private Sessions() {
    }

    public static boolean online(int userId) {
        return Balances.liveUser(userId) != null;
    }

    public static boolean disconnect(int userId) {
        User user = Balances.liveUser(userId);
        if (user == null) {
            return false;
        }
        Char chr = user.getCurrentChr();
        userDao.saveOrUpdate(user, chr);
        user.dropClient();
        long until = System.currentTimeMillis() + CLOSE_WAIT_MS;
        while (online(userId) && System.currentTimeMillis() < until) {
            try {
                Thread.sleep(POLL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return true;
    }
}
