package net.swordie.ms.world.shop.cashshop;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.DataTable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** The style coupon table the Cash Shop opens with (resources/data/cash-style-coupons-272.tsv, GMS v272 rows). */
public final class StyleCouponTable {
    private static final Logger log = LogManager.getLogger(StyleCouponTable.class);
    private static final Supplier<List<Coupon>> COUPONS = DataTable.cached("cash-style-coupons-272", StyleCouponTable::build);

    private static volatile long loadedAt;

    private record Style(int id, int weight) {
    }

    private record Gender(int gender, int styleType, List<Style> styles) {
    }

    private record Coupon(int item, int revision, int styleType, long start, long end, List<Gender> genders) {
    }

    private StyleCouponTable() {
    }

    private static List<Coupon> build(DataTable data) {
        loadedAt = System.currentTimeMillis();
        List<Coupon> coupons = new ArrayList<>();
        for (DataTable.Row row : data.rows()) {
            try {
                List<Gender> genders = new ArrayList<>();
                for (String g : row.str("styles").split("\\|")) {
                    String[] f = g.split(";", 3);
                    List<Style> styles = new ArrayList<>();
                    for (String s : f[2].split(",")) {
                        String[] p = s.split("\\*");
                        styles.add(new Style(Integer.parseInt(p[0]), Integer.parseInt(p[1])));
                    }
                    genders.add(new Gender(Integer.parseInt(f[0]), Integer.parseInt(f[1]), styles));
                }
                coupons.add(new Coupon(row.i("item"), row.i("revision"), row.i("styleType"),
                        Long.parseLong(row.str("start")), Long.parseLong(row.str("end")), genders));
            } catch (RuntimeException e) {
                log.error("cash-style-coupons-272 line {}: {}", row.line(), e.toString());
            }
        }
        return coupons;
    }

    /** When the table was read (epoch ms); GMS sends its table's load time with it. */
    public static long loadedAt() {
        COUPONS.get();
        return loadedAt;
    }

    /** int n, n x (int revision, int item, int style type, FILETIME start, FILETIME end, int n, n x gender list). */
    public static void encode(OutPacket out) {
        List<Coupon> coupons = COUPONS.get();
        out.encodeInt(coupons.size());
        for (Coupon c : coupons) {
            out.encodeInt(c.revision());
            out.encodeInt(c.item());
            out.encodeInt(c.styleType());
            out.encodeLong(c.start());
            out.encodeLong(c.end());
            out.encodeInt(c.genders().size());
            for (Gender g : c.genders()) {
                out.encodeByte(g.gender());
                out.encodeInt(g.styleType());
                out.encodeInt(g.styles().size());
                for (Style s : g.styles()) {
                    out.encodeInt(s.id());
                    out.encodeInt(s.weight());
                }
            }
        }
    }
}
