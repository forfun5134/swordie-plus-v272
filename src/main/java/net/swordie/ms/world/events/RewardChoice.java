package net.swordie.ms.world.events;

/**
 * The player's pick for a reward that offers one: an item id the server checks against the milestone's choices. It
 * never carries stats; the server makes the item from its own data.
 *
 * @param itemId the chosen item, 0 for none
 */
public record RewardChoice(int itemId) {
    public static final RewardChoice NONE = new RewardChoice(0);

    public static RewardChoice of(int itemId) {
        return new RewardChoice(itemId);
    }

    public boolean isNone() {
        return itemId == 0;
    }
}
