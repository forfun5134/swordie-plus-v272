package net.swordie.ms.world;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.ServerSettings;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import java.util.regex.Pattern;

/**
 * Downloads the newest code before an update: in a server folder that is a git clone whose branch has an upstream,
 * git pull --ff-only (POST /admin/control/pull, allowed by update.pullSource, default true). Anything that would make
 * the pull unsafe (local changes to tracked files, no upstream, a branch that went its own way, no git) refuses it.
 * The update and restart themselves never run git.
 */
public final class SourceUpdate {

    private static final Logger log = LogManager.getLogger(SourceUpdate.class);

    public static final String SETTING = "update.pullSource";
    public static final String SOURCE_URL = "https://gitlab.com/agentshawnx/swordie-plus-v272";
    static final Duration FETCH_TIMEOUT = Duration.ofSeconds(30);
    static final Duration PULL_TIMEOUT = Duration.ofMinutes(2);
    static final Duration LOCAL_TIMEOUT = Duration.ofSeconds(15);
    static final int MAX_DIRTY_SHOWN = 10;
    static final int MAX_COMMITS = 30;
    static final int MAX_DIRTY_LISTED = 100;
    /** Field separator in git log formats. */
    private static final String SEP = "\u001f";
    private static final String LOG_FORMAT = "--format=%h%x1f%cI%x1f%s";
    /** A host (name, IPv4 or [IPv6]) and what may follow it. */
    private static final String HOST = "(?:[a-z0-9.-]+|\\[[0-9a-f:.]+\\])";
    /** scheme://anything@host: the last @ in the URL before a host, so a password may hold / and @. */
    private static final Pattern URL_LOGIN = Pattern.compile("(?i)\\b([a-z][a-z0-9+.-]*://)[^\\s'\"<>]*@(?=" + HOST
            + "(?:[:/?#'\"\\s<>)]|$))");
    /** scp-style user[:pass]@host:path, not inside a scheme URL. */
    private static final Pattern SCP_LOGIN = Pattern.compile("(?i)(?<![^\\s'\"(=\\[])(?:(?!://)[^\\s'\"<>])*@(?="
            + HOST + ":(?!//))");
    private static final Pattern NOT_FAST_FORWARD = Pattern.compile("(?i)fast-forward|diverg");
    private static final Pattern FILES_CHANGED = Pattern.compile("(\\d+) files? changed");
    private static final Pattern INSERTIONS = Pattern.compile("(\\d+) insertions?\\(\\+\\)");
    private static final Pattern DELETIONS = Pattern.compile("(\\d+) deletions?\\(-\\)");
    /** https://[login@]host[:port]/path, ssh://[login@]host[:port]/path, or scp-style [login@]host:path. */
    private static final Pattern REMOTE_URL = Pattern.compile("(?i)^(?:(?:https|ssh|git\\+ssh)://(?:[^@/]+@)?"
            + "([^/:@]+)(?::\\d+)?/|(?:[^@/:]+@)?([^/:@]+):(?!//))([^?#]+?)(?:\\.git)?/*$");
    private static final List<String> COMPARE_HOSTS = List.of("gitlab.com", "github.com");

    /** Runs git in the server folder; IOException when git can't be started. */
    public interface Git {
        Run run(Duration timeout, String... args) throws IOException;
    }

    public record Run(int exit, String output, boolean timedOut) {
        boolean ok() {
            return exit == 0 && !timedOut;
        }

        String firstLine() {
            String s = output.strip();
            int nl = s.indexOf('\n');
            return (nl < 0 ? s : s.substring(0, nl)).strip();
        }

        String lastLine() {
            String[] lines = output.strip().split("\r?\n");
            return lines[lines.length - 1].strip();
        }
    }

    public record Commit(String id, String title, String date) {
        Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", id);
            m.put("title", title);
            m.put("date", date);
            return m;
        }
    }

    /** How long GET /update/check reuses its last answer. */
    static final Duration CHECK_REUSE = Duration.ofSeconds(60);
    /** Held by every pull and every shared check, so a fetch never runs during a pull and one check runs at a time. */
    private static final Object GIT_LOCK = new Object();
    private static Map<String, Object> lastCheck;
    private static long lastCheckAt;
    static LongSupplier clock = System::nanoTime;

    private final Path dir;
    private final boolean pullSource;
    private final Git git;
    private final BooleanSupplier restartBusy;

    SourceUpdate(Path dir, boolean pullSource, Git git) {
        this(dir, pullSource, git, RestartManager::busy);
    }

    SourceUpdate(Path dir, boolean pullSource, Git git, BooleanSupplier restartBusy) {
        this.dir = dir;
        this.pullSource = pullSource;
        this.git = git;
        this.restartBusy = restartBusy;
    }

    /** The server's own folder, with update.pullSource as set now. */
    public static SourceUpdate forServer() {
        Path dir = Path.of(ServerConstants.DIR);
        return new SourceUpdate(dir, ServerSettings.getBoolean(SETTING, true), (timeout, args) -> runGit(dir, timeout,
                args));
    }

    public boolean pullSource() {
        return pullSource;
    }

    /** @return credentials taken out of URLs (https://user:pass@host -> https://host) */
    static String scrub(String text) {
        return text == null ? null : SCP_LOGIN.matcher(URL_LOGIN.matcher(text).replaceAll("$1")).replaceAll("");
    }

    private boolean isClone() {
        return Files.exists(dir.resolve(".git"));
    }

    private Run git(Duration timeout, String... args) throws IOException {
        Run r = git.run(timeout, args);
        return new Run(r.exit(), scrub(r.output() == null ? "" : r.output()), r.timedOut());
    }

    /** @return the tracked files with local changes */
    private List<String> dirty() throws IOException {
        Run r = git(LOCAL_TIMEOUT, "status", "--porcelain", "--untracked-files=no");
        if (!r.ok()) {
            throw new RestartManager.Refused("git status failed: " + r.lastLine());
        }
        List<String> files = new ArrayList<>();
        for (String line : r.output().split("\r?\n")) {
            if (line.length() > 3) {
                String path = line.substring(3).trim();
                int arrow = path.indexOf(" -> ");
                files.add(arrow < 0 ? path : path.substring(arrow + 4));
            }
        }
        return files;
    }

    private String branch() throws IOException {
        Run r = git(LOCAL_TIMEOUT, "symbolic-ref", "--short", "-q", "HEAD");
        return r.ok() && !r.firstLine().isEmpty() ? r.firstLine() : null;
    }

    private String upstream() throws IOException {
        Run r = git(LOCAL_TIMEOUT, "rev-parse", "--abbrev-ref", "--symbolic-full-name", "@{u}");
        return r.ok() && !r.firstLine().isEmpty() ? r.firstLine() : null;
    }

    private Commit commit(String rev) throws IOException {
        Run r = git(LOCAL_TIMEOUT, "log", "-1", LOG_FORMAT, rev, "--");
        return r.ok() ? parseCommit(r.firstLine()) : null;
    }

    private static Commit parseCommit(String line) {
        String[] parts = line.split(SEP, 3);
        return parts.length < 3 ? null : new Commit(parts[0], parts[2], parts[1]);
    }

    /** @return {files, insertions, deletions} of git diff --shortstat over the range, or null when git fails */
    private Map<String, Object> diff(String range) throws IOException {
        Run r = git(LOCAL_TIMEOUT, "diff", "--shortstat", range, "--");
        if (!r.ok()) {
            return null;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("files", count(FILES_CHANGED, r.output()));
        m.put("insertions", count(INSERTIONS, r.output()));
        m.put("deletions", count(DELETIONS, r.output()));
        return m;
    }

    private static int count(Pattern p, String text) {
        var m = p.matcher(text);
        return m.find() ? parseInt(m.group(1)) : 0;
    }

    /** @return the web page comparing from...to on the upstream's GitLab or GitHub, or null */
    private String compareUrl(Commit from, Commit to) throws IOException {
        if (from == null || to == null || from.id().equals(to.id())) {
            return null;
        }
        Run r = git(LOCAL_TIMEOUT, "ls-remote", "--get-url");
        String repo = r.ok() ? webRepo(r.firstLine()) : null;
        if (repo == null) {
            return null;
        }
        String compare = repo.startsWith("https://gitlab.com/") ? "/-/compare/" : "/compare/";
        return repo + compare + from.id() + "..." + to.id();
    }

    /** @return https://gitlab.com/owner/repo (or github.com) for a remote there, no login or .git; else null */
    static String webRepo(String remoteUrl) {
        if (remoteUrl == null) {
            return null;
        }
        var m = REMOTE_URL.matcher(scrub(remoteUrl.strip()));
        if (!m.matches()) {
            return null;
        }
        String host = (m.group(1) != null ? m.group(1) : m.group(2)).toLowerCase(Locale.ROOT);
        String path = m.group(3).replaceAll("^/+", "");
        if (!COMPARE_HOSTS.contains(host) || !path.contains("/") || path.contains("..")) {
            return null;
        }
        return "https://" + host + "/" + path;
    }

    private static String dirtyMessage(List<String> files) {
        String shown = String.join(", ", files.subList(0, Math.min(MAX_DIRTY_SHOWN, files.size())));
        int more = files.size() - MAX_DIRTY_SHOWN;
        return "The server folder has local changes, so the newest code wasn't downloaded and nothing was built: "
                + shown + (more > 0 ? " and " + more + " more" : "")
                + ". Commit or undo them (git stash), or set update.pullSource=false to build the code as it is.";
    }

    private static String notCloneMessage() {
        return "This server folder isn't a git clone, so the update can't download the newest code. Download the newest "
                + "source from GitLab (" + SOURCE_URL + ") or clone it with git, or set update.pullSource=false to build "
                + "the code as it is.";
    }

    private static String noGitMessage(IOException e) {
        return "Git isn't installed or isn't on PATH (" + e.getMessage() + "). Install Git for Windows, or set "
                + "update.pullSource=false to build the code as it is.";
    }

    /**
     * Pulls the newest code (fast-forward only).
     *
     * @return {pulled, from, to, commits, diff, compareUrl, message}
     * @throws RestartManager.Refused with the reason, when nothing was pulled and the update must stop
     */
    public Map<String, Object> pull() {
        synchronized (GIT_LOCK) {
            try {
                return pullNow();
            } finally {
                lastCheck = null;
            }
        }
    }

    private Map<String, Object> pullNow() {
        if (!pullSource) {
            throw new RestartManager.Refused("Downloading the newest code is off on this server (update.pullSource="
                    + "false); Update builds the code as it is.");
        }
        if (restartBusy.getAsBoolean()) {
            throw new RestartManager.Refused("A build or restart is in progress; try again when it's done.");
        }
        if (!isClone()) {
            throw new RestartManager.Refused(notCloneMessage());
        }
        try {
            List<String> dirty = dirty();
            if (!dirty.isEmpty()) {
                throw new RestartManager.Refused(dirtyMessage(dirty));
            }
            String branch = branch();
            if (branch == null) {
                throw new RestartManager.Refused("The server folder isn't on a branch (a detached HEAD), so there is "
                        + "nothing to pull. Check out a branch, or set update.pullSource=false.");
            }
            String upstream = upstream();
            if (upstream == null) {
                throw new RestartManager.Refused("The branch " + branch + " has no upstream to pull from. Set one with "
                        + "git branch --set-upstream-to=origin/" + branch + ", or set update.pullSource=false.");
            }
            Commit from = commit("HEAD");
            Run pull = git(PULL_TIMEOUT, "pull", "--ff-only");
            if (pull.timedOut()) {
                throw new RestartManager.Refused("git pull took longer than " + PULL_TIMEOUT.toSeconds()
                        + " seconds and was stopped; nothing was built.");
            }
            if (!pull.ok()) {
                if (NOT_FAST_FORWARD.matcher(pull.output()).find()) {
                    throw new RestartManager.Refused("The branch " + branch + " has commits that " + upstream
                            + " doesn't have, so the pull isn't a fast-forward and nothing was built. Rebase or reset "
                            + "the branch onto " + upstream + ", or set update.pullSource=false.");
                }
                throw new RestartManager.Refused("git pull failed, nothing was built: " + pull.lastLine());
            }
            Commit to = commit("HEAD");
            int count = 0;
            if (from != null && to != null && !from.id().equals(to.id())) {
                Run n = git(LOCAL_TIMEOUT, "rev-list", "--count", from.id() + ".." + to.id());
                count = n.ok() ? parseInt(n.firstLine()) : 0;
            }
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("pulled", count > 0);
            res.put("from", from == null ? null : from.toMap());
            res.put("to", to == null ? null : to.toMap());
            res.put("commits", count);
            res.put("diff", from == null || to == null ? null : diff(from.id() + ".." + to.id()));
            res.put("compareUrl", compareUrl(from, to));
            res.put("message", count > 0 ? "Downloaded " + count + " new commit" + (count == 1 ? "" : "s") + " from "
                    + upstream + "." : "The code is already the newest on " + upstream + ".");
            log.info("[Update] git pull on " + branch + ": " + res.get("message"));
            return res;
        } catch (IOException e) {
            throw new RestartManager.Refused(noGitMessage(e));
        }
    }

    /**
     * {@link #check} with a fetch, one at a time and never during a pull; the last answer is reused for
     * {@link #CHECK_REUSE} unless refresh. A caller that waited for a check that finished after it asked takes that one.
     */
    public Map<String, Object> sharedCheck(boolean refresh) {
        long asked = clock.getAsLong();
        synchronized (GIT_LOCK) {
            boolean fresh = lastCheck != null && (lastCheckAt - asked > 0
                    || !refresh && clock.getAsLong() - lastCheckAt < CHECK_REUSE.toNanos());
            if (!fresh) {
                lastCheck = check(true);
                lastCheckAt = clock.getAsLong();
            }
            Map<String, Object> res = new LinkedHashMap<>(lastCheck);
            res.put("pullSource", pullSource);
            return res;
        }
    }

    /** Forgets the shared check (tests). */
    static void forgetSharedCheck() {
        synchronized (GIT_LOCK) {
            lastCheck = null;
        }
    }

    /**
     * What an update would bring: git fetch (with fetch true), then the counts against the upstream.
     *
     * @return {pullSource, git, branch, upstream, behind, ahead, dirty, head, latest, commits, diff, compareUrl, error}
     */
    public Map<String, Object> check(boolean fetch) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("pullSource", pullSource);
        res.put("git", false);
        res.put("branch", null);
        res.put("upstream", null);
        res.put("behind", 0);
        res.put("ahead", 0);
        res.put("dirty", List.of());
        res.put("head", null);
        res.put("latest", null);
        res.put("commits", List.of());
        res.put("diff", null);
        res.put("compareUrl", null);
        res.put("error", null);
        if (!isClone()) {
            res.put("error", notCloneMessage());
            return res;
        }
        try {
            Commit head = commit("HEAD");
            res.put("git", true);
            res.put("head", head == null ? null : head.toMap());
            List<String> dirty = dirty();
            res.put("dirty", dirty.subList(0, Math.min(dirty.size(), MAX_DIRTY_LISTED)));
            String branch = branch();
            res.put("branch", branch);
            String upstream = branch == null ? null : upstream();
            res.put("upstream", upstream);
            if (upstream == null) {
                res.put("error", branch == null ? "The server folder isn't on a branch (a detached HEAD)."
                        : "The branch " + branch + " has no upstream to pull from.");
                return res;
            }
            String error = null;
            if (fetch) {
                Run f = git(FETCH_TIMEOUT, "fetch", "--quiet");
                if (f.timedOut()) {
                    error = "git fetch took longer than " + FETCH_TIMEOUT.toSeconds() + " seconds; the counts are from "
                            + "the last fetch.";
                } else if (!f.ok()) {
                    error = "git fetch failed (" + f.lastLine() + "); the counts are from the last fetch.";
                }
            }
            Run counts = git(LOCAL_TIMEOUT, "rev-list", "--left-right", "--count", "HEAD...@{u}");
            if (counts.ok()) {
                String[] parts = counts.firstLine().split("\\s+");
                if (parts.length == 2) {
                    res.put("ahead", parseInt(parts[0]));
                    res.put("behind", parseInt(parts[1]));
                }
            }
            Commit latest = commit("@{u}");
            res.put("latest", latest == null ? null : latest.toMap());
            Run commits = git(LOCAL_TIMEOUT, "log", "-n", String.valueOf(MAX_COMMITS), LOG_FORMAT, "HEAD..@{u}", "--");
            List<Map<String, Object>> list = new ArrayList<>();
            if (commits.ok()) {
                for (String line : commits.output().split("\r?\n")) {
                    Commit c = line.isBlank() ? null : parseCommit(line.strip());
                    if (c != null) {
                        list.add(c.toMap());
                    }
                }
            }
            res.put("commits", list);
            res.put("diff", diff("HEAD..@{u}"));
            res.put("compareUrl", compareUrl(head, latest));
            if (error == null && (int) res.get("ahead") > 0 && (int) res.get("behind") > 0) {
                error = "The branch " + branch + " has commits that " + upstream + " doesn't have, so an update can't "
                        + "fast-forward it.";
            }
            res.put("error", error);
        } catch (IOException e) {
            res.put("git", false);
            res.put("error", noGitMessage(e));
        } catch (RestartManager.Refused e) {
            res.put("error", e.getMessage());
        }
        return res;
    }

    private static int parseInt(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static Run runGit(Path dir, Duration timeout, String... args) throws IOException {
        List<String> cmd = new ArrayList<>();
        cmd.add("git");
        cmd.addAll(List.of(args));
        File out = File.createTempFile("swordie-git", ".txt");
        try {
            ProcessBuilder pb = new ProcessBuilder(cmd).directory(dir.toFile()).redirectErrorStream(true)
                    .redirectOutput(out);
            pb.environment().put("GIT_TERMINAL_PROMPT", "0");
            pb.environment().put("GCM_INTERACTIVE", "never");
            Process proc = pb.start();
            boolean done;
            try {
                done = proc.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                done = false;
            }
            if (!done) {
                proc.destroyForcibly();
            }
            String text = new String(Files.readAllBytes(out.toPath()), StandardCharsets.UTF_8);
            return new Run(done ? proc.exitValue() : -1, text, !done);
        } finally {
            if (!out.delete()) {
                out.deleteOnExit();
            }
        }
    }
}
