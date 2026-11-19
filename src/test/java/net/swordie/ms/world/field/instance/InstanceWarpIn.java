package net.swordie.ms.world.field.instance;

import net.swordie.ms.client.character.Char;

/** Lets tests outside this package warp a character into an instance the way Instance.setup does. */
public final class InstanceWarpIn {

    private InstanceWarpIn() {
    }

    public static void warpIn(Instance instance, Char chr, int fieldId) {
        instance.warpIn(chr, fieldId, 0, 0);
    }
}
