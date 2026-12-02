package net.swordie.orm.migration;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.ServerSettings;
import net.swordie.ms.connection.db.DbBackup;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Created on 02/06/2021.
 * MigrationManager to automatically run scripts placed in sql\\migration\\
 *
 * @author Asura
 */
public class MigrationManager {
    private static final Logger log = LogManager.getLogger();

    private static final MigrationVersionDao migrationVersionDao = new MigrationVersionDao();

    private static final String SQL_MIGRATION_FOLDER_PATH = ServerConstants.DIR + "/sql/migration";
    public static final String MIGRATION_HISTORY_TABLE_NAME = "migration_history";
    private static final String FILE_VERSION_FORMAT = "V%d_";
    private static final Pattern FILE_VERSION = Pattern.compile("^V(\\d+)_.*\\.sql$");
    /**
     * 271.5's own migrations number from here, apart from the main line v272 continues, so a 271.5 database taken to
     * v272 still runs v272's files below it. Each line counts its latest version on its own.
     */
    private static final int SIDE_LINE_START = 1000;

    private List<MigrationVersion> versions = new ArrayList<>();


    /**
     * Sets up an empty database from sql/init first ({@link DatabaseSetup}), then runs the migrations it lacks.
     *
     * @return Migration was successful
     */
    public static boolean start() {
        return DatabaseSetup.setUpIfEmpty() && new MigrationManager().migrate();
    }

    /**
     * Updates database by checking for new Migration files in sql/migration folder.
     *
     * @return
     */
    private boolean migrate() {
        var startTime = Util.getCurrentTime(); // for Time

        populateMigrationVersions();
        var pending = pendingScripts(getLatestVersion(0, SIDE_LINE_START), SIDE_LINE_START);
        pending.addAll(pendingScripts(getLatestVersion(SIDE_LINE_START, Integer.MAX_VALUE), Integer.MAX_VALUE));
        if (!pending.isEmpty() && !backupFirst(pending.size())) {
            return false;
        }
        var result = executeMigrationScripts(pending);

        var success = result.isSuccess();
        var executedScripts = result.getSuccessfulExecutes();
        var failureScript = result.getFailureScript();

        if (success) {
            if (executedScripts > 0) {
                log.info(String.format("Migrated database in %dms", Util.getCurrentTime() - startTime));
                log.info(String.format("[Migration] Successfully migrated. Executed %d files.", executedScripts));
            } else {
                log.info("[Migration] Database is up-to-date.");
            }
        } else {
            log.error(String.format("[Migration] Failed to Migrate!"));
            log.error(String.format("[Migration] Ran %d Successful scripts. Failed at %s", executedScripts, failureScript));
        }

        return success;
    }

    /**
     * The migration files of one line not run yet, in order: every version in sql/migration above the line's latest
     * one and below its end. Gaps in the numbering are skipped whatever their size (renumbered files leave some).
     */
    private List<Pending> pendingScripts(int latestMigrationVersion, int end) {
        List<Pending> ret = new ArrayList<>();
        for (var version : versionsBetween(knownFileNames(), latestMigrationVersion, end)) {
            var files = findMigrationFileNames(version);
            var done = getMigrationByVersion(version).stream().map(MigrationVersion::getScriptName).toList();
            for (var file : files) {
                if (!done.contains(file.getName())) {
                    ret.add(new Pending(version, file));
                }
            }
        }
        return ret;
    }

    /** The versions of these migration file names (V{n}_name.sql) above latest and below end, ascending. */
    static List<Integer> versionsBetween(Collection<String> fileNames, int latest, int end) {
        return fileNames.stream().map(FILE_VERSION::matcher).filter(Matcher::matches)
                .map(m -> Integer.parseInt(m.group(1))).filter(v -> v > latest && v < end).distinct().sorted()
                .toList();
    }

    private record Pending(int version, File file) {
    }

    /**
     * A backup of the database before new migrations run (db.backup.beforeMigration). Without mysqldump it warns and
     * goes on; a dump that fails stops the start, since nothing could undo a bad migration then.
     */
    private boolean backupFirst(int count) {
        if (!ServerSettings.getBoolean("db.backup.beforeMigration", true)) {
            return true;
        }
        try {
            DbBackup.backup(DbBackup.Kind.MIGRATION);
            return true;
        } catch (DbBackup.NotAvailableException e) {
            log.warn("[Migration] " + count + " new file(s) run without a backup first: " + e.getMessage());
            return true;
        } catch (IOException e) {
            log.error("[Migration] the backup before " + count + " new file(s) failed, so none were run: "
                    + e.getMessage() + ". Fix it, or set db.backup.beforeMigration=false in server.properties.");
            return false;
        }
    }

    /** Runs the pending files in order and stops at the first one that fails. */
    private MigrationResult executeMigrationScripts(List<Pending> pending) {
        var success = true;
        var successfullyExecutedScripts = 0;
        var failureScript = "";
        for (var p : pending) {
            success = executeMigrationScript(p.version(), p.file());
            if (!success) {
                failureScript = p.file().getName();
                log.error(String.format("[Migration] Failed to execute %s", failureScript));
                break;
            }
            successfullyExecutedScripts++;
        }
        return new MigrationResult(success, successfullyExecutedScripts, failureScript);
    }

    /**
     * Executes a File's queries and if successful, updates the Migration History table to show that this migration file has been run.
     *
     * @param version
     * @param file
     * @return
     */
    private boolean executeMigrationScript(int version, File file) {
        // log.info(String.format("[Migration] Executing %s", filename));

        var success = DatabaseManager.executeFile(file); // Execute the file on the DatabaseManager

        // If file was executed successfully, Add the migration file details into migration_history. So we know it has been successfully executed.
        if (success) {
            addMigrationHistory(version, file.getName());
        }

        return success;
    }

    /**
     * Add Migration File Details into the 'migration_history' table.
     * Allowing us to track which files have been executed on the database.
     *
     * @param version
     * @param filename
     */
    private void addMigrationHistory(int version, String filename) {
        var query = "INSERT INTO migration_history(version, script_name, executed_at) values (?, ?, ?);";
        DatabaseManager.executeQuery(query, version, filename, LocalDateTime.now());
    }

    /**
     * Find all the SQL files corresponding to the version given.
     *
     * @param version
     * @return
     */
    private List<File> findMigrationFileNames(int version) {
        var versionString = String.format(FILE_VERSION_FORMAT, version); // Assuming file name goes along V{number}_{description}.sql structure
        File dir = new File(SQL_MIGRATION_FOLDER_PATH);

        // Grab sql/migration folder
        File[] files = dir.listFiles();
        List<File> ret = new ArrayList<>();
        if (files != null) {
            // Loop through all files in the migration folder
            for (var file : files) {

                // if the filename starts with V{version}_ than it is the correct SQL file, thus add it to the File List
                if (file.getName().startsWith(versionString) && file.getName().endsWith(".sql")) {
                    ret.add(file);
                }
            }
        }

        return ret;
    }

    /**
     * The migration_history rows of the files in sql/migration. Rows naming a file this server doesn't have come from
     * another branch's migrations (a v271.5 database records its own V287 and up under other names) and are left
     * out, so its newest row can't hide this branch's files below that number.
     */
    private void populateMigrationVersions() {
        var known = knownFileNames();
        var all = migrationVersionDao.getMigrationVersions();
        versions = all.stream().filter(v -> known.contains(v.getScriptName())).collect(Collectors.toList());
        var foreign = all.stream().filter(v -> !known.contains(v.getScriptName())).toList();
        if (!foreign.isEmpty()) {
            var newest = foreign.stream().max(Comparator.comparingInt(MigrationVersion::getVersion)).get();
            log.info(String.format("[Migration] %d migration_history row(s) name files sql/migration doesn't have "
                    + "(newest %s): they come from another branch, so this branch's own files decide what runs.",
                    foreign.size(), newest.getScriptName()));
        }
    }

    private static Set<String> knownFileNames() {
        var files = new File(SQL_MIGRATION_FOLDER_PATH).listFiles((dir, name) -> name.endsWith(".sql"));
        return files == null ? Set.of() : Arrays.stream(files).map(File::getName).collect(Collectors.toSet());
    }

    /**
     * Obtain all the Successfully Executed Migration File Details by version.
     *
     * @param version
     * @return
     */
    private List<MigrationVersion> getMigrationByVersion(int version) {
        return versions.stream().filter(mv -> mv.getVersion() == version).collect(Collectors.toList());
    }

    /**
     * Gets the latest version of the line from start to end according to the database (start - 1 without one).
     * Checks if there are more files in the sql/migration/ folder than have been executed.
     * If there are more. return previous version.
     */
    private int getLatestVersion(int start, int end) {
        var latestVersion = versions.stream().map(MigrationVersion::getVersion).filter(v -> v >= start && v < end)
                .max(Integer::compare).orElse(Math.max(0, start - 1));

        // Compare Successfully Executed Migration Files of the latest version  with  All Files of the latest version.
        if (findMigrationFileNames(latestVersion).size() > getMigrationByVersion(latestVersion).size()) {
            // If not ALL files have been successfully executed, we redo that version. Thus see the current MigrationVersion as latestVersion - 1.
            return latestVersion - 1;
        }

        return latestVersion;
    }
}
