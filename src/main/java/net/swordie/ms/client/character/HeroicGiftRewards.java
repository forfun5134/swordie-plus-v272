package net.swordie.ms.client.character;

import java.util.List;

/** v271 descriptions, with the one-coupon/permanent-unless-listed rules.
 * Exact item variants are selected from local WZ metadata; see heroic-v271-gifts.md. */
public final class HeroicGiftRewards {
    private HeroicGiftRewards() {}
    public record RewardItem(int itemId, int quantity, long durationMillis) {}
    public record Stage(int number, int boxId, int minimumLevel, long mesos,
                        List<RewardItem> items, int nextBoxId) {
        public Stage { items = List.copyOf(items); }
    }
    private static final List<Stage> STAGES = List.of(
            new Stage(1,2434258,30,50_000_000L,List.of(
                    new RewardItem(5040015,1,7*86_400_000L),new RewardItem(2000019,500,0)),0),
            new Stage(2,2434259,100,50_000_000L,List.of(
                    new RewardItem(2350000,1,0),new RewardItem(2000019,500,0),new RewardItem(2049702,3,0)),0),
            new Stage(3,2434260,150,100_000_000L,List.of(
                    new RewardItem(2350000,1,0),new RewardItem(2000019,500,0),new RewardItem(2049702,3,0)),0),
            new Stage(4,2434261,200,200_000_000L,List.of(
                    new RewardItem(2435902,30,0),new RewardItem(2048723,5,0)),0));
    public static List<Stage> stages() { return STAGES; }
    public static int acquisitionQuestId() { return 501044; }
    public static Stage forBox(int id) { return STAGES.stream().filter(s -> s.boxId()==id).findFirst().orElse(null); }
}
