package net.swordie.ms.loaders;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntSupplier;

/** Skill.wz RidingSkillInfo.img: the Mount collection's models, which the numeric skill images (and skills.dat) don't have. */
public final class RidingSkillData {

    private static final Logger log = LogManager.getLogger();

    private static final int FEMALE = 1;

    private RidingSkillData() {
    }

    record Vehicle(int normal, int female) {
        int forGender(int gender) {
            return gender == FEMALE && female > 0 ? female : normal;
        }
    }

    private static final class Loaded {
        static final Map<Integer, Vehicle> VEHICLES = load();
    }

    /** At server start: read lazily, the first login after a restart waited for it. */
    public static void preload() {
        Loaded.VEHICLES.size();
    }

    public static int getVehicleId(int skillId, IntSupplier gender, int fallback) {
        Vehicle vehicle = Loaded.VEHICLES.get(skillId);
        return vehicle == null ? fallback : vehicle.forGender(gender.getAsInt());
    }

    private static Map<Integer, Vehicle> load() {
        try {
            var image = new WzFile(ServerConstants.WZ_DIR + "/Skill.wz").getChild("RidingSkillInfo.img");
            if (image != null) {
                Map<Integer, Vehicle> vehicles = read(image);
                log.info("Loaded {} riding skill models", vehicles.size());
                return vehicles;
            }
            log.warn("Skill.wz RidingSkillInfo.img is missing; mounts keep their own skill's vehicleID");
        } catch (RuntimeException e) {
            log.warn("Could not read Skill.wz RidingSkillInfo.img; mounts keep their own skill's vehicleID", e);
        }
        return Map.of();
    }

    static Map<Integer, Vehicle> read(WzObject<?, ?> image) {
        Map<Integer, Vehicle> vehicles = new HashMap<>();
        for (var node : image) {
            String name = node.getName();
            if (name.isEmpty() || !name.chars().allMatch(Character::isDigit)) {
                continue;
            }
            int skillId = Integer.parseInt(name);
            int normal = ((WzProperty<?>) node.getChild("vehicleID", 0)).getIntValue();
            int female = ((WzProperty<?>) node.getChild("vehicleIDForFemale", 0)).getIntValue();
            if (skillId > 0 && normal > 0) {
                vehicles.put(skillId, new Vehicle(normal, female));
            }
        }
        return Map.copyOf(vehicles);
    }
}
