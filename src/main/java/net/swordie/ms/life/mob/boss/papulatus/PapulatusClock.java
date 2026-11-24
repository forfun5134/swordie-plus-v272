package net.swordie.ms.life.mob.boss.papulatus;

import net.swordie.ms.connection.Encodable;
import net.swordie.ms.connection.OutPacket;

/**
 * What PAPULATUS_CLOCK tells the client about Papulatus's clock face during the seal time (GMS v272, 2016 Channel 1
 * 20:31:34-20:32:35): it opens, its hands move, its pieces change, or it closes.
 */
public final class PapulatusClock implements Encodable {

    /** The first byte; the client reads by it. */
    enum Type {
        Start, Move, Pieces, Off
    }

    private final Type type;
    private int seconds;
    private int hour;
    private int minute;
    private int[] pieceTypes = new int[0];
    private boolean[] sealed = new boolean[0];

    private PapulatusClock(Type type) {
        this.type = type;
    }

    /** The face opens for {@code seconds} with the hands at hour:minute; each piece has a type and a sealed flag. */
    public static PapulatusClock start(int seconds, int hour, int minute, int[] pieceTypes, boolean[] sealed) {
        var clock = new PapulatusClock(Type.Start);
        clock.seconds = seconds;
        clock.hour = hour;
        clock.minute = minute;
        clock.pieceTypes = pieceTypes.clone();
        clock.sealed = sealed.clone();
        return clock;
    }

    /** The hands move on by hours or minutes (a Time Travel Item picked up); the client turns them. */
    public static PapulatusClock move(int hours, int minutes) {
        var clock = new PapulatusClock(Type.Move);
        clock.hour = hours;
        clock.minute = minutes;
        return clock;
    }

    /** The pieces again, after one was sealed. */
    public static PapulatusClock pieces(int[] pieceTypes, boolean[] sealed) {
        var clock = new PapulatusClock(Type.Pieces);
        clock.pieceTypes = pieceTypes.clone();
        clock.sealed = sealed.clone();
        return clock;
    }

    /** The face closes: a seal time won, or a player leaving a Papulatus map. */
    public static PapulatusClock off() {
        return new PapulatusClock(Type.Off);
    }

    @Override
    public void encode(OutPacket outPacket) {
        outPacket.encodeByte(type.ordinal());
        switch (type) {
            case Start -> {
                outPacket.encodeInt(seconds);
                outPacket.encodeInt(hour);
                outPacket.encodeInt(minute);
                encodePieces(outPacket);
            }
            case Move -> {
                outPacket.encodeInt(hour);
                outPacket.encodeInt(minute);
            }
            case Pieces -> encodePieces(outPacket);
            case Off -> {
            }
        }
    }

    private void encodePieces(OutPacket outPacket) {
        outPacket.encodeInt(pieceTypes.length);
        for (int i = 0; i < pieceTypes.length; i++) {
            outPacket.encodeInt(pieceTypes[i]);
            outPacket.encodeByte(sealed[i]);
        }
    }
}
