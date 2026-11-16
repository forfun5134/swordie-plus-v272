package net.swordie.ms.world.field.fieldeffect;

/** Where a scene illustration is drawn (Effect/BasicEff.img JobChanged6thBack is sent with 1, JobChanged6thFront with 2). */
public enum IllustrationLayer {
    DEFAULT(0),
    BACK(1),
    FRONT(2);

    private final int val;

    IllustrationLayer(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}
