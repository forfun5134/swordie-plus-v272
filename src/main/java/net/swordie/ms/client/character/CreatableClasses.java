package net.swordie.ms.client.character;

import net.swordie.ms.loaders.DataTable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/** The classes the character creation screen offers, from resources/data/creatable-classes.tsv. */
public final class CreatableClasses {
    private record Data(Set<Integer> finalJobs, Set<String> loginJobs, Map<Integer, Integer> tiers,
                        List<Entry> entries) {
    }

    /** A row of the table; gender 0 male, 1 female, -1 either (the creation screen's choice). */
    public record Entry(String className, int finalJob, String loginJob, String status, String shortName, int gender) {
        public boolean isParked() {
            return "parked".equals(status);
        }
    }

    private static final Supplier<Data> DATA = DataTable.cached("creatable-classes", t -> {
        Set<Integer> finalJobs = new HashSet<>();
        Set<String> loginJobs = new HashSet<>();
        Map<Integer, Integer> tiers = new HashMap<>();
        List<Entry> entries = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            tiers.put(r.i("final_job"), r.i("tiers", 4));
            String gender = r.str("gender").trim();
            entries.add(new Entry(r.str("class").trim(), r.i("final_job"), r.str("login_job").trim(),
                    r.str("status").trim(), r.str("short").trim(),
                    "male".equals(gender) ? 0 : "female".equals(gender) ? 1 : -1));
            if (!"parked".equals(r.str("status").trim())) {
                finalJobs.add(r.i("final_job"));
                loginJobs.add(r.str("login_job").trim());
            }
        }
        return new Data(finalJobs, loginJobs, tiers, List.copyOf(entries));
    });

    private CreatableClasses() {
    }

    /** @return whether the class that ends as this job is offered (not parked) */
    public static boolean isFinalJob(int finalJob) {
        return DATA.get().finalJobs().contains(finalJob);
    }

    /** @return whether the class made from this LoginJob name is offered (not parked) */
    public static boolean isLoginJob(String name) {
        return DATA.get().loginJobs().contains(name);
    }

    /** @return every row, parked ones too, in the table's order */
    public static List<Entry> entries() {
        return DATA.get().entries();
    }

    /** @return the gender the creation screen makes this LoginJob's classes with (0 male, 1 female), male if either */
    public static int genderOf(String loginJob) {
        for (Entry e : entries()) {
            if (e.loginJob().equals(loginJob) && e.gender() >= 0) {
                return e.gender();
            }
        }
        return 0;
    }

    /** @return the job advancements of the class that ends as this job, or 0 if it isn't listed */
    public static int tiers(int finalJob) {
        return DATA.get().tiers().getOrDefault(finalJob, 0);
    }
}
