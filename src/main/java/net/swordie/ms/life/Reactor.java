package net.swordie.ms.life;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.ReactorPool;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.EnterType;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.loaders.ReactorData;
import net.swordie.ms.loaders.containerclasses.ReactorInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;

import java.util.concurrent.TimeUnit;

/**
 * Created on 4/21/2018.
 */
public class Reactor extends Life {

    private byte state;
    private String name = "";
    private int ownerID;
    private int properEventIdx;
    private int reactorTime;
    private boolean phantomForest;
    private int hitCount;
    private short hitDelay;

    public Reactor(int templateId) {
        super(templateId);
    }

    public byte getState() {
        return state;
    }

    public void setState(byte state) {
        this.state = state;
    }

    public void increaseState() {
        this.state++;
    }
    
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getOwnerID() {
        return ownerID;
    }

    public void setOwnerID(int ownerID) {
        this.ownerID = ownerID;
    }

    public int getProperEventIdx() {
        return properEventIdx;
    }

    public void setProperEventIdx(int properEventIdx) {
        this.properEventIdx = properEventIdx;
    }

    public void setReactorTime(int reactorTime) {
        this.reactorTime = reactorTime;
    }

    public int getReactorTime() {
        return reactorTime;
    }

    public void setPhantomForest(boolean phantomForest) {
        this.phantomForest = phantomForest;
    }

    public boolean isPhantomForest() {
        return phantomForest;
    }

    public void init() {
        setState((byte) 0);
        if (!getHomePosition().equals(new Position(0, 0))) {
            setPosition(getHomePosition());
        }

        ReactorInfo ri = ReactorData.getReactorInfoByID(getTemplateId());
        if (ri != null && (getName() == null || getName().isEmpty())) {
            setName(ri.getViewName()); // the name it has in the map comes first
        }
    }

    @Override
    public void broadcastSpawnPacket(Char onlyChar, EnterType enterType) {
        if (onlyChar == null) {
            getField().broadcastPacket(ReactorPool.reactorEnterField(this));
        } else {
            onlyChar.write(ReactorPool.reactorEnterField(this));
        }
    }
    
    @Override
    public void broadcastLeavePacket() {
        Field field = getField();
        field.broadcastPacket(ReactorPool.reactorLeaveField(this));
        Reactor reactor = (Reactor) deepCopy();
        if (field.isChannelField() && !reactor.isHarvestable()) {
            reactor.init();
            // the map's reactorTime (seconds) when it has one
            int respawnSeconds = getReactorTime() > 0 ? getReactorTime() : 5;
            EventManager.addEvent(() -> field.spawnLife(reactor, null), respawnSeconds, TimeUnit.SECONDS);
        }
    }

    public void broadcastChangeState() {
        broadcastChangeState(null, (short) 0, (byte) 0);
    }

    public void broadcastChangeState(Char onlyChar, short delay, int stateLength) {
        if (onlyChar == null) {
            getField().broadcastPacket(ReactorPool.reactorChangeState(this, delay, stateLength));
        } else {
            onlyChar.write(ReactorPool.reactorChangeState(this, delay, stateLength));
        }
    }

    public Life deepCopy() {
        Reactor copy = new Reactor(getTemplateId());
        copy.setLifeType(getLifeType());
        copy.setX(getX());
        copy.setY(getY());
        copy.setMobTime(getMobTime());
        copy.setFlip(isFlip());
        copy.setLimitedName(getLimitedName());
        copy.setPosition(getPosition().deepCopy());
        copy.setHomePosition(getPosition().deepCopy());
        copy.setName(getName());
        copy.setReactorTime(getReactorTime());
        copy.setPhantomForest(isPhantomForest());
        return copy;
    }

    public int getHitCount() {
        return hitCount;
    }

    public void setHitCount(int hitCount) {
        this.hitCount = hitCount;
    }

    public void incHitCount() {
        setHitCount(getHitCount() + 1);
    }

    /** The delay (ms) the client sent with its last hit; GMS shows the next state after it. */
    public short getHitDelay() {
        return hitDelay;
    }

    public void setHitDelay(short hitDelay) {
        this.hitDelay = hitDelay;
    }

    public boolean isHarvestable() {
        var id = getTemplateId();
        return id >= GameConstants.HARVEST_HERB_START && id <= GameConstants.HARVEST_VEIN_END + 1;
    }
}
