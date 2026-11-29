package net.swordie.ms.world;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/** The update's pull step against a fake git: what it refuses, and what the check counts. */
public class SourceUpdateTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private Path clone;
    private final Map<String, SourceUpdate.Run> answers = new HashMap<>();
    private final List<String> ran = new ArrayList<>();
    private boolean gitMissing;
    private SourceUpdate.Run newHead;
    private static final String HEAD = "log -1 --format=%h%x1f%cI%x1f%s HEAD";

    private final SourceUpdate.Git git = (timeout, args) -> {
        if (gitMissing) {
            throw new IOException("Cannot run program \"git\"");
        }
        String cmd = String.join(" ", args);
        ran.add(cmd);
        if (cmd.startsWith(HEAD) && ran.contains("pull --ff-only") && newHead != null) {
            return newHead;
        }
        for (var e : answers.entrySet()) {
            if (cmd.startsWith(e.getKey())) {
                return e.getValue();
            }
        }
        return new SourceUpdate.Run(0, "", false);
    };

    private static SourceUpdate.Run ok(String out) {
        return new SourceUpdate.Run(0, out, false);
    }

    private static SourceUpdate.Run fail(String out) {
        return new SourceUpdate.Run(1, out, false);
    }

    @Before
    public void cleanCloneOnMainTrackingOrigin() throws IOException {
        clone = tmp.newFolder("server").toPath();
        Files.createDirectory(clone.resolve(".git"));
        answers.put("status", ok(""));
        answers.put("symbolic-ref", ok("main\n"));
        answers.put("rev-parse --abbrev-ref", ok("origin/main\n"));
        answers.put(HEAD, ok("abc1234\u001f2026-11-27T10:00:00+01:00\u001fOld\n"));
        answers.put("log -1 --format=%h%x1f%cI%x1f%s @{u}", ok("def5678\u001f2026-11-28T09:00:00+01:00\u001fNew\n"));
        answers.put("rev-list --left-right", ok("0\t2\n"));
        answers.put("log -n", ok("def5678\u001f2026-11-28T09:00:00+01:00\u001fNew\n"
                + "bcd2345\u001f2026-11-27T12:00:00+01:00\u001fMiddle\n"));
    }

    private boolean restartBusy;
    private long now = 1_000_000_000L;

    @Before
    public void freshSharedCheckOnAFakeClock() {
        SourceUpdate.forgetSharedCheck();
        SourceUpdate.clock = () -> now++;
    }

    @After
    public void realClock() {
        SourceUpdate.forgetSharedCheck();
        SourceUpdate.clock = System::nanoTime;
    }

    private SourceUpdate update(boolean pullSource) {
        return new SourceUpdate(clone, pullSource, git, () -> restartBusy);
    }

    @Test
    public void aBuildOrRestartInProgressStopsThePull() {
        restartBusy = true;
        assertEquals("A build or restart is in progress; try again when it's done.", refusal(update(true)));
        assertTrue(ran.isEmpty());
    }

    private long fetches() {
        return ran.stream().filter("fetch --quiet"::equals).count();
    }

    @Test
    public void theSharedCheckIsReusedForAMinuteUnlessRefreshed() {
        SourceUpdate u = update(true);
        assertEquals(2, u.sharedCheck(false).get("behind"));
        answers.put("rev-list --left-right", ok("0\t5\n"));
        assertEquals(2, u.sharedCheck(false).get("behind"));
        assertEquals(1, fetches());
        assertEquals(5, u.sharedCheck(true).get("behind"));
        assertEquals(2, fetches());
        now += SourceUpdate.CHECK_REUSE.toNanos();
        answers.put("rev-list --left-right", ok("0\t7\n"));
        assertEquals(7, u.sharedCheck(false).get("behind"));
        assertEquals(3, fetches());
        assertEquals(false, update(false).sharedCheck(false).get("pullSource"));
        assertEquals(3, fetches());
    }

    @Test
    public void aPullForgetsTheSharedCheck() {
        answers.put("pull", ok("Already up to date.\n"));
        SourceUpdate u = update(true);
        u.sharedCheck(false);
        u.pull();
        u.sharedCheck(false);
        assertEquals(2, fetches());
    }

    @Test
    public void aCallerThatWaitedTakesTheCheckThatFinishedAfterItAsked() throws Exception {
        SourceUpdate.clock = System::nanoTime;
        CountDownLatch inFetch = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        List<String> calls = Collections.synchronizedList(new ArrayList<>());
        SourceUpdate slow = new SourceUpdate(clone, true, (timeout, args) -> {
            String cmd = String.join(" ", args);
            calls.add(cmd);
            if (cmd.equals("fetch --quiet") && inFetch.getCount() > 0) {
                inFetch.countDown();
                try {
                    release.await();
                } catch (InterruptedException e) {
                    throw new IOException(e);
                }
            }
            return git.run(timeout, args);
        }, () -> false);
        Thread first = new Thread(() -> slow.sharedCheck(true));
        first.start();
        inFetch.await();
        Thread second = new Thread(() -> slow.sharedCheck(true));
        second.start();
        while (second.getState() != Thread.State.BLOCKED && second.isAlive()) {
            Thread.onSpinWait();
        }
        release.countDown();
        first.join();
        second.join();
        assertEquals(1, calls.stream().filter("fetch --quiet"::equals).count());
    }

    private String refusal(SourceUpdate u) {
        return assertThrows(RestartManager.Refused.class, u::pull).getMessage();
    }

    @Test
    public void localChangesStopThePullAndAreNamed() {
        StringBuilder status = new StringBuilder(" M src/A.java\nR  old.txt -> new.txt\n");
        for (int i = 0; i < 12; i++) {
            status.append(" M f").append(i).append(".txt\n");
        }
        answers.put("status", ok(status.toString()));
        String why = refusal(update(true));
        assertTrue(why, why.contains("src/A.java, new.txt, f0.txt"));
        assertTrue(why, why.contains("and 4 more"));
        assertFalse(ran.contains("pull --ff-only"));
    }

    @Test
    public void aBranchWithoutUpstreamIsRefused() {
        answers.put("rev-parse --abbrev-ref", fail("fatal: no upstream configured for branch 'main'"));
        assertTrue(refusal(update(true)).contains("no upstream"));
        assertFalse(ran.contains("pull --ff-only"));
        assertEquals("The branch main has no upstream to pull from.", update(true).check(false).get("error"));
    }

    @Test
    public void aDivergedBranchIsRefused() {
        answers.put("pull", fail("hint: Diverging branches can't be fast-forwarded\nfatal: Not possible to fast-forward, "
                + "aborting."));
        assertTrue(refusal(update(true)).contains("isn't a fast-forward"));
        answers.put("rev-list --left-right", ok("1\t2\n"));
        Map<String, Object> check = update(true).check(false);
        assertEquals(1, check.get("ahead"));
        assertTrue(String.valueOf(check.get("error")).contains("can't fast-forward"));
    }

    @Test
    public void behindCountsTheCommitsThePullBrings() {
        Map<String, Object> check = update(true).check(true);
        assertTrue(ran.contains("fetch --quiet"));
        assertEquals(true, check.get("git"));
        assertEquals("main", check.get("branch"));
        assertEquals("origin/main", check.get("upstream"));
        assertEquals(2, check.get("behind"));
        assertEquals(0, check.get("ahead"));
        assertEquals(Map.of("id", "abc1234", "title", "Old", "date", "2026-11-27T10:00:00+01:00"), check.get("head"));
        assertEquals("def5678", ((Map<?, ?>) check.get("latest")).get("id"));
        assertEquals(2, ((List<?>) check.get("commits")).size());
        assertNull(check.get("error"));
    }

    @Test
    public void aPullThatWorksReportsTheNewHead() {
        answers.put("pull", ok("Fast-forward\n"));
        answers.put("rev-list --count", ok("2\n"));
        newHead = ok("def5678\u001f2026-11-28T09:00:00+01:00\u001fNew\n");
        Map<String, Object> res = update(true).pull();
        assertEquals(2, res.get("commits"));
        assertEquals(true, res.get("pulled"));
        assertEquals("def5678", ((Map<?, ?>) res.get("to")).get("id"));
        assertTrue(ran.contains("rev-list --count abc1234..def5678"));
        assertEquals(Map.of("files", 0, "insertions", 0, "deletions", 0), res.get("diff"));
        assertNull(res.get("compareUrl"));
    }

    @Test
    public void thePullAndTheCheckCountTheChangedLinesAndLinkTheCompare() {
        answers.put("pull", ok("Fast-forward\n"));
        answers.put("rev-list --count", ok("2\n"));
        answers.put("ls-remote --get-url", ok("https://bob:s3cret@gitlab.com/agentshawnx/swordie-plus-v272.git\n"));
        answers.put("diff --shortstat abc1234..def5678", ok(" 3 files changed, 40 insertions(+), 7 deletions(-)\n"));
        answers.put("diff --shortstat HEAD..@{u}", ok(" 1 file changed, 1 insertion(+)\n"));
        newHead = ok("def5678\u001f2026-11-28T09:00:00+01:00\u001fNew\n");
        Map<String, Object> res = update(true).pull();
        assertEquals(Map.of("files", 3, "insertions", 40, "deletions", 7), res.get("diff"));
        assertEquals("https://gitlab.com/agentshawnx/swordie-plus-v272/-/compare/abc1234...def5678",
                res.get("compareUrl"));
        newHead = null;
        Map<String, Object> check = update(true).check(false);
        assertEquals(Map.of("files", 1, "insertions", 1, "deletions", 0), check.get("diff"));
        assertEquals("https://gitlab.com/agentshawnx/swordie-plus-v272/-/compare/abc1234...def5678",
                check.get("compareUrl"));
    }

    @Test
    public void aFailedDiffOrAnUnknownRemoteGivesNull() {
        answers.put("diff --shortstat", fail("fatal: bad revision"));
        answers.put("ls-remote --get-url", ok("https://example.org/x/y.git\n"));
        Map<String, Object> check = update(true).check(false);
        assertNull(check.get("diff"));
        assertNull(check.get("compareUrl"));
        answers.put("rev-parse --abbrev-ref", fail("fatal: no upstream configured for branch 'main'"));
        check = update(true).check(false);
        assertNull(check.get("diff"));
        assertNull(check.get("compareUrl"));
    }

    @Test
    public void loginsWithSlashesAndAtsInThePasswordAreTakenOut() {
        assertEquals("fatal: 'https://gitlab.com/x/y.git/' failed",
                SourceUpdate.scrub("fatal: 'https://bob:p/a@ss:w@gitlab.com/x/y.git/' failed"));
        assertEquals("https://gitlab.com:8443/x", SourceUpdate.scrub("https://b@b:p@@/@gitlab.com:8443/x"));
        assertEquals("ssh://[::1]/r", SourceUpdate.scrub("ssh://u:p@w@[::1]/r"));
        assertEquals("https://gitlab.com", SourceUpdate.scrub("https://u:p/q@gitlab.com"));
        assertEquals("gitlab.com:owner/repo.git", SourceUpdate.scrub("git@gitlab.com:owner/repo.git"));
        assertEquals("from gitlab.com:o/r.git", SourceUpdate.scrub("from bob:p/w@x@gitlab.com:o/r.git"));
        assertEquals("https://gitlab.com/o/r", SourceUpdate.webRepo("https://bob:p/w@x@gitlab.com/o/r.git"));
        assertEquals("Already up to date.", SourceUpdate.scrub("Already up to date."));
    }

    @Test
    public void remoteUrlsBecomeTheirWebPage() {
        assertEquals("https://github.com/owner/repo", SourceUpdate.webRepo("git@github.com:owner/repo.git"));
        assertEquals("https://github.com/owner/repo", SourceUpdate.webRepo("https://user:pass@github.com/owner/repo/"));
        assertEquals("https://gitlab.com/group/sub/repo",
                SourceUpdate.webRepo("ssh://git@gitlab.com:22/group/sub/repo.git"));
        assertEquals("https://gitlab.com/a/b", SourceUpdate.webRepo("https://GitLab.com/a/b"));
        assertNull(SourceUpdate.webRepo("http://gitlab.com/a/b"));
        assertNull(SourceUpdate.webRepo("https://gitlab.example.com/a/b"));
        assertNull(SourceUpdate.webRepo("D:/repos/swordie"));
        assertNull(SourceUpdate.webRepo("https://github.com/onlyowner"));
        assertNull(SourceUpdate.webRepo(""));
    }

    @Test
    public void aFolderThatIsNotACloneSaysWhereTheSourceIs() throws IOException {
        Files.delete(clone.resolve(".git"));
        assertTrue(refusal(update(true)).contains(SourceUpdate.SOURCE_URL));
        Map<String, Object> check = update(true).check(true);
        assertEquals(false, check.get("git"));
        assertTrue(String.valueOf(check.get("error")).contains(SourceUpdate.SOURCE_URL));
        assertTrue(ran.isEmpty());
    }

    @Test
    public void pullSourceOffRunsNoGit() {
        SourceUpdate off = update(false);
        assertFalse(off.pullSource());
        assertTrue(refusal(off).contains("update.pullSource=false"));
        assertTrue(ran.isEmpty());
    }

    @Test
    public void missingGitIsRefused() {
        gitMissing = true;
        assertTrue(refusal(update(true)).contains("Git isn't installed"));
        assertEquals(false, update(true).check(true).get("git"));
    }

    @Test
    public void credentialsInRemoteUrlsAreTakenOut() {
        answers.put("fetch", fail("fatal: unable to access 'https://bob:s3cret@gitlab.com/x/y.git/': timeout"));
        String error = String.valueOf(update(true).check(true).get("error"));
        assertFalse(error, error.contains("s3cret") || error.contains("bob"));
        assertTrue(error, error.contains("https://gitlab.com/x/y.git/"));
        assertEquals("ssh://host/r", SourceUpdate.scrub("ssh://git@host/r"));
    }
}
