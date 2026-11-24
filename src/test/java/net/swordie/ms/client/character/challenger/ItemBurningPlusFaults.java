package net.swordie.ms.client.character.challenger;

/** Lets tests outside this package make an 11-stage start fail after its commit (ItemBurningPlus.useFaults). */
public final class ItemBurningPlusFaults {
    private ItemBurningPlusFaults() {
    }

    /** @return what puts the real hooks back */
    public static Runnable failGive() {
        ItemBurningPlus.Faults real = ItemBurningPlus.useFaults(point -> {
            if (point.equals(ItemBurningPlus.FAULT_GIVE)) {
                throw new IllegalStateException("the gear can't reach the character");
            }
        });
        return () -> ItemBurningPlus.useFaults(real);
    }
}
