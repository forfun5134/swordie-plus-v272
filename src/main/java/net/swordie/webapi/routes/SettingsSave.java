package net.swordie.webapi.routes;

import net.swordie.ms.connection.db.UnitOfWork;
import jakarta.ws.rs.WebApplicationException;
import net.swordie.ms.constants.DefinitionsExport;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.ReloadResult;
import net.swordie.ms.constants.ServerRates;
import net.swordie.ms.constants.ServerRates.Rate;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.ms.world.settings.WorldFeatureService.ApplyStatus;
import net.swordie.ms.world.settings.WorldFeatureService.State;
import net.swordie.ms.world.settings.WorldFeatureStore;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import net.swordie.ms.world.settings.WorldFeatureStore.StaleRevisionException;
import net.swordie.webapi.routes.SettingsWrites.Outcome;
import net.swordie.webapi.routes.SettingsWrites.Problem;
import net.swordie.webapi.routes.SettingsWrites.Retry;
import net.swordie.webapi.routes.SettingsWrites.SharedChange;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The one transaction shared settings, rates and an old launcher's world part are saved in, and what a save says. */
final class SettingsSave {
    private static final Logger log = LogManager.getLogger();

    static final String NOTHING_CHANGED = "Nothing changed.";
    static final String RATES_LATER = "The new rates take effect the next time the server starts (the buffed channel "
            + "settings within a minute).";
    private static final String KEPT = "couldn't be read back, so the ones in effect were kept (see the server log)";
    private static final String RELOAD_TO_APPLY = "reload this world's settings to put them in effect.";
    private static final String LOAD_SHARED_AGAIN = "Loading the shared settings again shows what is saved.";

    /** An old launcher's world part: it sends no revision. */
    record WorldPart(WorldFeatureService service, WorldConfig.Descriptor world, Map<Feature, Object> values) {
    }

    /** before is read under the world's lock; sent has each reset as the initial default. */
    record WorldSaved(WorldConfig.Descriptor world, Profile before, Map<Feature, Object> sent, State state) {
    }

    /** sharedRows and savedRates are as the transaction committed them; reload is null when no shared row changed. */
    record Saved(Outcome outcome, WorldSaved world, List<SharedChange> features, Map<Rate, Double> rates,
                 ReloadResult reload, Map<String, String> sharedRows, Map<Rate, Double> savedRates) {
        boolean reloadFailed() {
            return reload != null && !reload.ok();
        }
    }

    private record Written(WorldPart worldPart, long worldRevision, Profile worldBefore, Map<Feature, Object> worldSent,
                           Profile worldCommitted, List<SharedChange> features, Map<Rate, Double> rates,
                           Map<Rate, Double> ratesBefore, Map<String, String> sharedRows,
                           Map<Rate, Double> savedRates) {
        boolean changedWorld() {
            return worldCommitted != null && worldCommitted.revision() != worldRevision;
        }

        boolean changedAnything() {
            return changedWorld() || !features.isEmpty() || !rates.isEmpty();
        }
    }

    private SettingsSave() {
    }

    /** Lock order: the world's profile row, then server_features rows, then server_rates. */
    static Saved saveTogether(WorldFeatureService.Connections source, WorldPart worldPart,
                              Map<Feature, Object> features, Map<Rate, Double> rates, String actor) {
        Connection con;
        try {
            con = source.open();
        } catch (SQLException e) {
            log.error("Admin page: no database connection to save the settings", e);
            throw Problem.NOT_SAVED.refuse("The database couldn't be reached (" + e.getMessage() + "). Nothing was "
                    + "saved: try again.", Map.of());
        }
        try {
            Written written = write(con, worldPart, features, rates, actor);
            Outcome outcome = written.changedAnything() ? Outcome.SAVED : Outcome.UNCHANGED;
            boolean confirmed = true;
            try {
                con.commit();
            } catch (SQLException e) {
                log.error("Admin page: the database didn't confirm saving the settings; reading them back", e);
                UnitOfWork.rollback(con, e);
                outcome = readBack(source, written);
                confirmed = false;
            }
            return publish(con, written, outcome, confirmed, actor);
        } finally {
            try {
                con.close();
            } catch (SQLException e) {
                log.warn("Admin page: couldn't close the connection after saving the settings: " + e);
            }
        }
    }

    private static Written write(Connection con, WorldPart worldPart, Map<Feature, Object> features,
                                 Map<Rate, Double> rates, String actor) {
        try {
            con.setAutoCommit(false);
            long worldRevision = 0;
            Profile worldBefore = null;
            Map<Feature, Object> worldSent = Map.of();
            Profile worldCommitted = null;
            if (worldPart != null && !worldPart.values().isEmpty()) {
                int worldId = worldPart.world().worldId();
                worldRevision = WorldFeatureStore.lockRevision(con, worldId);
                SettingsWrites.catchUp(worldPart.service(), worldId, worldRevision);
                worldBefore = WorldFeatureStore.read(con, worldId);
                worldSent = SettingsWrites.withInitialDefaults(worldPart.values(), worldBefore);
                SettingsWrites.requireApplicable(worldPart.world(), worldBefore.saved(), worldSent);
                worldCommitted = WorldFeatureStore.save(con, worldId, worldRevision, worldSent, actor);
            }
            List<SharedChange> changes = SettingsWrites.sharedChanges(con, features);
            SettingsWrites.writeSharedChanges(con, changes, actor);
            Map<Rate, Double> ratesBefore = rates.isEmpty() ? Map.of() : SettingsWrites.lockRates(con, rates.keySet());
            Map<Rate, Double> changedRates = new EnumMap<>(Rate.class);
            rates.forEach((rate, value) -> {
                if (!value.equals(ratesBefore.getOrDefault(rate, rate.getDefaultValue()))) {
                    changedRates.put(rate, value);
                }
            });
            SettingsWrites.saveRates(con, changedRates, actor);
            return new Written(worldPart, worldRevision, worldBefore, worldSent, worldCommitted, changes,
                    changedRates, ratesBefore, ServerFeatures.readRaw(con), ServerRates.readSaved(con));
        } catch (WebApplicationException e) {
            UnitOfWork.rollback(con, e);
            throw e;
        } catch (SQLException | StaleRevisionException | RuntimeException e) {
            UnitOfWork.rollback(con, e);
            log.error("Admin page: could not save the settings", e);
            throw Problem.NOT_SAVED.refuse("The settings couldn't be saved (" + e.getMessage() + "). Nothing was "
                    + "saved: try again.", Map.of());
        }
    }

    /** After a commit that threw: what the database holds now says whether it happened. */
    private static Outcome readBack(WorldFeatureService.Connections source, Written written) {
        Outcome outcome = Outcome.UNCHANGED;
        WorldConfig.Descriptor world = null;
        if (written.worldCommitted() != null) {
            world = written.worldPart().world();
            outcome = SettingsWrites.worldReadBack(written.worldPart().service(), world.worldId(),
                    written.worldRevision(), written.worldSent());
        }
        if (!written.features().isEmpty() || !written.rates().isEmpty()) {
            outcome = outcome.and(sharedReadBack(source, written));
        }
        if (outcome == Outcome.NOT_SAVED) {
            throw Problem.NOT_SAVED.refuse("The database didn't save the settings. Nothing was saved: try again.",
                    Map.of());
        }
        if (outcome == Outcome.UNKNOWN) {
            throw unknown(world);
        }
        return outcome;
    }

    private static Outcome sharedReadBack(WorldFeatureService.Connections source, Written written) {
        try (Connection con = source.open()) {
            Map<String, String> raw = ServerFeatures.readRaw(con);
            Map<Rate, Double> rates = ServerRates.readSaved(con);
            if (!con.getAutoCommit()) {
                con.rollback();
            }
            Outcome outcome = Outcome.UNCHANGED;
            for (SharedChange change : written.features()) {
                outcome = outcome.and(SettingsWrites.readBack(change.before(), change.after(),
                        raw.get(change.feature().getKey())));
            }
            for (Map.Entry<Rate, Double> e : written.rates().entrySet()) {
                outcome = outcome.and(SettingsWrites.readBack(written.ratesBefore().get(e.getKey()), e.getValue(),
                        rates.get(e.getKey())));
            }
            return outcome;
        } catch (SQLException | RuntimeException e) {
            log.error("Admin page: the shared settings couldn't be read back after an unconfirmed save", e);
            return Outcome.UNKNOWN;
        }
    }

    private static Saved publish(Connection con, Written written, Outcome outcome, boolean confirmed, String actor) {
        WorldSaved world = null;
        if (written.worldPart() != null) {
            WorldPart part = written.worldPart();
            int worldId = part.world().worldId();
            if (written.changedWorld()) {
                log.info(String.format("[Admin] %s saved world %d's settings (revision %d): %s", actor, worldId,
                        written.worldCommitted().revision(), String.join("; ", worldChanges(written.worldBefore(),
                                written.worldCommitted(), written.worldSent()))));
            }
            // after an unconfirmed commit the readback already put what is saved in effect
            State state = written.changedWorld() && confirmed
                    ? part.service().applyReadBack(con, written.worldCommitted()) : part.service().state(worldId);
            world = new WorldSaved(part.world(), written.worldBefore(), written.worldSent(), state);
        }
        ReloadResult reload = null;
        if (!written.features().isEmpty()) {
            List<String> changed = new ArrayList<>();
            for (SharedChange change : written.features()) {
                changed.add(describe(change));
            }
            log.info(String.format("[Admin] %s saved the server features: %s", actor, String.join("; ", changed)));
            reload = ServerFeatures.reload();
        }
        if (!written.rates().isEmpty()) {
            List<String> saved = new ArrayList<>();
            written.rates().forEach((rate, value) -> saved.add(rate.getKey() + " x" + SettingsWrites.fmtRate(value)));
            log.info(String.format("[Admin] %s saved the server rates for the next start: %s", actor,
                    String.join(", ", saved)));
        }
        if (written.changedWorld() || !written.features().isEmpty()) {
            DefinitionsExport.writeActive();
        }
        return new Saved(outcome, world, written.features(), written.rates(), reload, written.sharedRows(),
                written.savedRates());
    }

    // ------------------------------------------------------------------------------------------------- messages

    /** @return the answer to a save the database didn't confirm and reading back couldn't settle */
    static WebApplicationException unknown(WorldConfig.Descriptor world) {
        Map<String, Object> details = new LinkedHashMap<>();
        if (world == null) {
            details.put(SettingsWrites.RETRY, Retry.LOAD_SHARED.name());
            return Problem.OUTCOME_UNKNOWN.refuse("The database didn't confirm saving the shared settings, and reading "
                    + "them back couldn't tell whether it happened. Load the shared settings again to see what is "
                    + "saved before saving again.", details);
        }
        String name = SettingsWrites.worldName(world);
        details.put("worldId", world.worldId());
        details.put(SettingsWrites.RETRY, Retry.RELOAD_WORLD.name());
        return Problem.OUTCOME_UNKNOWN.refuse("The database didn't confirm saving " + name + "'s settings, and reading "
                + "them back couldn't tell whether it happened. Reload " + name + "'s settings, which reads what is "
                + "saved and puts it in effect, then make your changes again.", details);
    }

    /** @return " Takes effect at the next start: ..." for these settings, or "" */
    private static String nextStartNote(List<Feature> later) {
        if (later.isEmpty()) {
            return "";
        }
        List<String> labels = new ArrayList<>();
        for (Feature f : later) {
            labels.add(f.getLabel());
        }
        return " Takes effect at the next start: " + String.join(", ", labels) + ".";
    }

    private static String notRunning(WorldConfig.Descriptor world) {
        return " " + SettingsWrites.worldName(world) + " isn't running in this start: its saved settings apply when a "
                + "start runs it.";
    }

    private static List<Feature> worldNextStart(State state) {
        return state.enabled() ? SettingsWrites.nextStart(state.profile().saved().values(), state.runtime()::get)
                : List.of();
    }

    /** @return what a world's state means for its saved settings, as a sentence after a message, or "" */
    static String statusNote(WorldConfig.Descriptor world, State state) {
        return switch (state.status()) {
            case APPLIED -> "";
            case PENDING_RESTART -> nextStartNote(worldNextStart(state));
            case WAITING_FOR_START -> notRunning(world);
            case SAVED_NOT_APPLIED -> " They " + KEPT + ": " + RELOAD_TO_APPLY;
        };
    }

    /** @return "label: value" for each sent world setting whose saved value changed */
    static List<String> worldChanges(Profile before, Profile after, Map<Feature, Object> sent) {
        List<String> changed = new ArrayList<>();
        for (Feature f : sent.keySet()) {
            Object value = after.saved().get(f);
            if (!value.equals(before.saved().get(f))) {
                changed.add(f.getLabel() + ": " + SettingsWrites.show(f, value));
            }
        }
        return changed;
    }

    private static String describe(SharedChange change) {
        Feature f = change.feature();
        return f.getLabel() + ": " + (change.after() == null
                ? "default (" + SettingsWrites.show(f, f.getDefaultValue()) + ")"
                : SettingsWrites.show(f, f.parse(change.after())));
    }

    /** The message for a save of shared settings, rates or an old launcher's batch: what changed and when. */
    static String message(Saved saved) {
        List<String> changed = new ArrayList<>();
        WorldSaved world = saved.world() != null && saved.world().before() != null ? saved.world() : null;
        if (world != null) {
            changed.addAll(worldChanges(world.before(), world.state().profile(), world.sent()));
        }
        for (SharedChange change : saved.features()) {
            changed.add(describe(change));
        }
        saved.rates().forEach((rate, value) -> changed.add(rate.getLabel() + " x" + SettingsWrites.fmtRate(value)));
        if (changed.isEmpty()) {
            return NOTHING_CHANGED;
        }
        String msg = "Saved: " + String.join("; ", changed) + ".";
        List<Feature> later = new ArrayList<>(world == null ? List.of() : worldNextStart(world.state()));
        later.addAll(SettingsWrites.nextStart(SettingsWrites.sharedSaved(saved.sharedRows()), ServerFeatures::get));
        if (saved.reloadFailed()) {
            // the next start applies what was saved (the idle limit and the save setting also the next good reload)
            msg += " The shared settings " + KEPT + "." + nextStartNote(later) + " " + LOAD_SHARED_AGAIN;
        } else if (world != null && world.state().status() == ApplyStatus.SAVED_NOT_APPLIED) {
            msg += " " + SettingsWrites.worldName(world.world()) + "'s settings " + KEPT + ": " + RELOAD_TO_APPLY;
        } else {
            msg += nextStartNote(later);
        }
        if (world != null && !world.state().enabled()) {
            msg += notRunning(world.world());
        }
        if (!saved.rates().isEmpty()) {
            msg += " " + RATES_LATER;
        }
        return msg;
    }
}
