package net.swordie.ms.client.character;

import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.util.ResetClock;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** How many player reports a character made today, kept in a server-only record as "date,count". */
public final class ClaimReports {
    public static final int PER_DAY = 15;

    private ClaimReports() {
    }

    public static int usedToday(Char chr) {
        String rec = chr.getQuestManager().getHiddenRecord(GameConstants.CLAIM_REPORTS_QR);
        if (rec == null || rec.isEmpty()) {
            return 0;
        }
        String[] v = rec.split(",");
        try {
            if (v.length == 2 && LocalDate.parse(v[0]).equals(ResetClock.today())) {
                return Integer.parseInt(v[1]);
            }
        } catch (DateTimeParseException | NumberFormatException e) {
            return 0;
        }
        return 0;
    }

    public static boolean canReport(Char chr) {
        return usedToday(chr) < PER_DAY;
    }

    /** @return the reports made today, this one included */
    public static int add(Char chr) {
        int used = usedToday(chr) + 1;
        chr.getQuestManager().setHiddenRecord(GameConstants.CLAIM_REPORTS_QR, ResetClock.today() + "," + used);
        return used;
    }
}
