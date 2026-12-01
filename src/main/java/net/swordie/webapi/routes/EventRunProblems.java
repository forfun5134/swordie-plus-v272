package net.swordie.webapi.routes;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.world.events.BurningEventRefusal;
import net.swordie.ms.world.events.EventRunContract;
import net.swordie.webapi.routes.SettingsWrites.Problem;
import org.json.JSONObject;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * How the burning event run routes ({@link EventRunsRoute}, {@link EventRunSettingsRoute}) refuse a request: the
 * answer {err_msg, code, ...} with the field, track, world, run, setting and revisions the refusal is about. A refused
 * request writes nothing.
 */
final class EventRunProblems {
    static final String CODE = "code";
    static final String EXPECTED_REVISION = "expectedRevision";
    static final String CONTRACT = "contract";

    private EventRunProblems() {
    }

    /** A test server that shares the live database (test.readMostly) never changes event runs. */
    static void refuseWrites(boolean sharesLiveDatabase) {
        if (sharesLiveDatabase) {
            throw Problem.READ_ONLY_TEST_SERVER.refuse("This test server (test.readMostly) shares the live server's "
                    + "database and never changes event runs: change them on the live server. Nothing was saved.",
                    Map.of());
        }
    }

    static WebApplicationException outcomeUnknown(String message) {
        return Problem.OUTCOME_UNKNOWN.refuse(message, Map.of());
    }

    static WebApplicationException refused(BurningEventRefusal e) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put(CODE, e.reason().name());
        if (e.field() != null) {
            details.put("field", e.field().key());
        }
        if (e.track() != null) {
            details.put("track", e.track().name());
        }
        if (e.worldId() != null) {
            details.put("worldId", e.worldId());
        }
        if (e.runId() != null) {
            details.put("runId", e.runId());
        }
        if (e.key() != null) {
            details.put("key", e.key());
        }
        if (e.problem() != null) {
            details.put("problem", e.problem().name());
        }
        if (e.expectedRevision() != null) {
            details.put(EXPECTED_REVISION, e.expectedRevision());
        }
        if (e.revision() != null) {
            details.put("revision", e.revision());
        }
        return answer(status(e.reason()), e.getMessage(), details);
    }

    static Response.Status status(BurningEventRefusal.Reason reason) {
        return switch (reason) {
            case INVALID_NAME, NO_WORLDS, NO_TRACKS, BAD_CHRONOLOGY, START_IN_PAST, UNKNOWN_PROFILE, TRACK_UNAVAILABLE,
                 TERA_NEEDS_HYPER, NEEDS_CHALLENGER_WORLD, UNKNOWN_WORLD, INVALID_SETTING, UNKNOWN_SETTING, UNKNOWN_PRESET ->
                    Response.Status.BAD_REQUEST;
            case NOT_FOUND -> Response.Status.NOT_FOUND;
            case WORLD_NOT_OPEN, OVERLAP, STALE_REVISION, NOT_EDITABLE, NOT_CANCELLABLE, NOT_ACTIVE ->
                    Response.Status.CONFLICT;
        };
    }

    /** @return the answer {err_msg, ...details} with this status */
    static WebApplicationException answer(Response.Status status, String message, Map<String, Object> details) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put(SettingsWrites.ERROR_TEXT, message);
        body.putAll(details);
        return new WebApplicationException(message, Response.status(status).entity(body)
                .type(MediaType.APPLICATION_JSON_TYPE).build());
    }

    /** @return the contract a request asks for: the launcher 0.9.0 one when it names none */
    static int contract(Object asked) {
        if (asked == null || asked == JSONObject.NULL) {
            return EventRunContract.LAUNCHER_090;
        }
        if (!(asked instanceof Number n) || n.doubleValue() != n.intValue() || !EventRunContract.known(n.intValue())) {
            throw answer(Response.Status.BAD_REQUEST, "This server speaks the event run contracts "
                    + EventRunContract.LAUNCHER_090 + ", " + EventRunContract.PRESETS + ", "
                    + EventRunContract.REWARDS + " and " + EventRunContract.PASSES + ".", Map.of("field", CONTRACT));
        }
        return n.intValue();
    }

    /** @return the revision the request names as {@value #EXPECTED_REVISION} */
    static long expectedRevision(JSONObject body) {
        if (!(body.opt(EXPECTED_REVISION) instanceof Number revision)
                || revision.doubleValue() != revision.longValue()) {
            throw answer(Response.Status.BAD_REQUEST, "Send the run's revision as " + EXPECTED_REVISION + ".",
                    Map.of());
        }
        return revision.longValue();
    }
}
