package net.swordie.ms.connection;

import io.netty.util.internal.OutOfDirectMemoryError;
import net.swordie.ms.connection.api.ApiOutHeader;
import net.swordie.ms.connection.netty.OutShapeLog;
import net.swordie.ms.connection.packet.ActorNote;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.function.Consumer;

public class OutPacket extends Packet {
    private static boolean dumped = false;
    private byte[] baos;
    private int baosPtr = 0;
    private boolean loopback = false;
    private boolean encryptedByShanda = false;
    private short op;
    private ActorNote actorNote;
    private String headerName;
    private StringBuilder shape;
    private int quiet;
    private static final Logger log = LogManager.getRootLogger();

    /**
     * Creates a new OutPacket with a given op. Immediately encodes the op.
     *
     * @param op The opcode of this OutPacket.
     */
    public OutPacket(short op) {
        super(new byte[]{});
        try {
            baos = new byte[16];
        } catch (OutOfDirectMemoryError e) {
            if (!dumped) {
                HeapDumper.dumpHeap("hd", false);
                dumped = true;
            }
            log.error("OutPacket.OutPacket", e);
        }
        encodeShort(op);
        this.op = op;
        if (OutShapeLog.ON) {
            shape = new StringBuilder(32);
        }
    }

    private void tok(String t) {
        if (shape != null && quiet == 0) {
            shape.append(t);
        }
    }

    /** Starts recording field widths for this packet (OutShapeLog does it for every packet while it is on). */
    public OutPacket recordShape() {
        if (shape == null) {
            shape = new StringBuilder(32);
        }
        return this;
    }

    /** The field widths written so far (see OutShapeLog), once: later calls return null. */
    public synchronized String takeShape() {
        if (shape == null) {
            return null;
        }
        String s = shape.toString();
        shape = null;
        return s;
    }

    /**
     * Creates a new OutPacket with a given op. Immediately encodes the op.
     *
     * @param op The opcode of this OutPacket.
     */
    public OutPacket(int op) {
        this((short) op);
    }

    /**
     * Creates a new OutPacket, and initializes the data as empty.
     */
    public OutPacket() {
        this(new byte[16]);
    }

    /**
     * Creates a new OutPacket with given data.
     *
     * @param data The data this packethas to be initialized with.
     */
    public OutPacket(byte[] data) {
        super(data);
        baos = data;
    }

    /**
     * Creates a new OutPacket with a given header. Immediately encodes the header's short value.
     *
     * @param header The header of this OutPacket.
     */
    public OutPacket(OutHeader header) {
        this(header.getValue());
        this.headerName = header.name();
    }

    /** The OutHeader this packet was made with, for log lines (null when made from a number). */
    public String getHeaderName() {
        return headerName;
    }

    public OutPacket(ApiOutHeader requestTokenResult) {
        this(requestTokenResult.getVal());
    }

    /**
     * Returns the header of this OutPacket.
     *
     * @return the header of this OutPacket.
     */
    @Override
    public int getHeader() {
        return op;
    }

    public ActorNote getActorNote() {
        return actorNote;
    }

    public OutPacket setActorNote(ActorNote actorNote) {
        this.actorNote = actorNote;
        return this;
    }

    /**
     * Encodes a single byte to this OutPacket.
     *
     * @param b The int to encode as a byte. Will be downcast, so be careful.
     */
    public void encodeByte(int b) {
        encodeByte((byte) b);
    }

    /**
     * Encodes a byte to this OutPacket.
     *
     * @param b The byte to encode.
     */
    public void encodeByte(byte b) {
        tok("1");
        if (baosPtr >= baos.length) {
            byte[] newBaos = new byte[baos.length * 2];
            System.arraycopy(baos, 0, newBaos, 0, baos.length);
            baos = newBaos;
        }
        baos[baosPtr++] = b;
    }

    /**
     * Encodes a byte array to this OutPacket.
     * Named like this to prevent autocompletion of "by" to "byteArray" or similar names.
     *
     * @param bArr The byte array to encode.
     */
    public void encodeArr(byte[] bArr) {
        tok("A" + bArr.length + ";");
        quiet++;
        for (byte b : bArr) {
            encodeByte(b);
        }
        quiet--;
    }

    /**
     * Encodes a byte array to this OutPacket.
     *
     * @param arr the byte array, in string format (may contain '|' and whitespace to seperate bytes)
     */
    public void encodeArr(String arr) {
        encodeArr(Util.getByteArrayByString(arr));
    }

    /**
     * Encodes a character to this OutPacket in the client's code page (see {@link ClientText}).
     *
     * @param c The character to encode
     */
    public void encodeChar(char c) {
        encodeArr(ClientText.bytes(String.valueOf(c)));
    }

    /**
     * Encodes a boolean to this OutPacket.
     *
     * @param b The boolean to encode (0/1)
     */
    public void encodeByte(boolean b) {
        encodeByte(b ? 1 : 0);
    }

    /**
     * Encodes a short to this OutPacket, in little endian.
     *
     * @param s The short to encode.
     */
    public void encodeShort(short s) {
        tok("2");
        quiet++;
        encodeByte(s & 0xFF);
        encodeByte((s >>> 8) & 0xFF);
        quiet--;
    }

    public void encodeShortBE(short s) {
        tok("2");
        quiet++;
        encodeByte((s >>> 8) & 0xFF);
        encodeByte(s & 0xFF);
        quiet--;
    }

    public void encodeIntBE(int i) {
        tok("4");
        quiet++;
        encodeShort((i >>> 16) & 0xFFFF);
        encodeShort(i & 0xFFFF);
        quiet--;
    }

    /**
     * Encodes an integer to this OutPacket, in little endian.
     *
     * @param i The integer to encode.
     */
    public void encodeInt(int i) {
        tok("4");
        quiet++;
        encodeShort(i & 0xFFFF);
        encodeShort((i >>> 16) & 0xFFFF);
        quiet--;
    }

    /**
     * Encodes a long to this OutPacket, in little endian.
     *
     * @param l The long to encode.
     */
    public void encodeLong(long l) {
        tok("8");
        quiet++;
        encodeInt((int) (l & 0xFFFFFFFFL));
        encodeInt((int) ((l >>> 32L) & 0xFFFFFFFFL));
        quiet--;
    }

    /**
     * Encodes a long to this OutPacket, in little endian.
     *
     * @param l The long to encode.
     */
    public void encodeLongBE(long l) {
        tok("8");
        quiet++;
        encodeIntBE((int) ((l >>> 32L) & 0xFFFFFFFFL));
        encodeIntBE((int) (l & 0xFFFFFFFFL));
        quiet--;
    }

    public void encodeDouble(double d) {
        tok("d");
        quiet++;
        encodeLong(Double.doubleToRawLongBits(d));
        quiet--;
    }

    /**
     * Encodes a String to this OutPacket.
     * Structure: short(size) + char array of <code>s</code>.
     *
     * @param s The String to encode.
     */
    public void encodeString(String s) {
        if (s == null) {
            s = "";
        }
        byte[] b = ClientText.bytes(s);
        if (b.length > Short.MAX_VALUE) {
            log.error("Tried to encode a string that is too big.");
            return;
        }
        tok("S");
        quiet++;
        encodeShort((short) b.length);
        encodeArr(b);
        quiet--;
    }

    /**
     * Writes a String into a field of exactly <code>length</code> bytes: cut at a whole character, zero padded.
     *
     * @param s      The String to encode.
     * @param length The size of the field in bytes.
     */
    public void encodeString(String s, short length) {
        tok("A" + length + ";");
        quiet++;
        byte[] b = ClientText.bytes(s, length);
        encodeArr(b);
        for (int i = b.length; i < length; i++) {
            encodeByte((byte) 0);
        }
        quiet--;
    }

    /** Writes a String into a field of exactly <code>size</code> bytes whose last byte is always a terminating zero. */
    public void encodeFixedString(String s, int size) {
        tok("A" + size + ";");
        quiet++;
        byte[] b = ClientText.bytes(s, size - 1);
        encodeArr(b);
        encodeArr(new byte[size - b.length]);
        quiet--;
    }

    @Override
    public void setData(byte[] nD) {
        super.setData(nD);
        baos = nD;
    }

    @Override
    public byte[] getData() {
        // array might be bigger than what was written
        byte[] retArr = new byte[baosPtr];
        System.arraycopy(baos, 0, retArr, 0, baosPtr);
        return retArr;
    }

    @Override
    public Packet clone() {
        OutPacket copy = new OutPacket(getData());
        copy.setExtraSection(hasExtraSection());
        return copy;
    }

    /**
     * Writes the extra section a packet ends with: the bytes the body writes, then their length as an int. The frame
     * header flags the packet, and the client reads those bytes from a window of their own.
     */
    public void encodeExtraSection(Consumer<OutPacket> body) {
        int start = baosPtr;
        body.accept(this);
        encodeInt(baosPtr - start);
        setExtraSection(true);
    }

    /**
     * Returns the length of the ByteArrayOutputStream.
     *
     * @return The length of baos.
     */
    @Override
    public int getLength() {
        return baosPtr;
    }

    @Override
    public int size() {
        return baosPtr;
    }

    public boolean isLoopback() {
        return loopback;
    }

    public boolean isEncryptedByShanda() {
        return encryptedByShanda;
    }

    @Override
    public String toString() {
        return String.format("%s, %s/0x%s\t| %s", OutHeader.getOutHeaderByOp(op), op, Integer.toHexString(op).toUpperCase()
                , Util.readableByteArray(Arrays.copyOfRange(getData(), 2, getData().length)));
    }

    public void encodeShort(int value) {
        encodeShort((short) value);
    }

    /** The client's compact signed int (DecodeCSInt): zigzag, 7 bits a byte, low first, high bit = more. */
    public void encodeCompactInt(int value) {
        tok("c");
        quiet++;
        int z = (value << 1) ^ (value >> 31);
        while ((z & ~0x7F) != 0) {
            encodeByte((z & 0x7F) | 0x80);
            z >>>= 7;
        }
        encodeByte(z);
        quiet--;
    }

    public void encodeString(String name, int length) {
        encodeString(name, (short) length);
    }

    public void encodeFT(FileTime fileTime) {
        if (fileTime == null) {
            encodeLong(0);
        } else {
            fileTime.encode(this);
        }
    }

    public void encodePosition(Position position) {
        if (position != null) {
            encodeShort(position.getX());
            encodeShort(position.getY());
        } else {
            encodeShort(0);
            encodeShort(0);
        }
    }

    public void encodeRectInt(Rect rect) {
        encodeInt(rect.getLeft());
        encodeInt(rect.getTop());
        encodeInt(rect.getRight());
        encodeInt(rect.getBottom());
    }

    public void encodeRectShort(Rect rect) {
        encodeShort(rect.getLeft());
        encodeShort(rect.getTop());
        encodeShort(rect.getRight());
        encodeShort(rect.getBottom());
    }

    public void encodePositionInt(Position position) {
        if (position != null) {
            encodeInt(position.getX());
            encodeInt(position.getY());
        } else {
            encodeInt(0);
            encodeInt(0);
        }
    }

    public void encodeFT(long currentTime) {
        encodeFT(new FileTime(currentTime));
    }

    public void encodeTime(boolean dynamicTerm, int time) {
        encodeByte(dynamicTerm);
        encodeInt(time);
    }

    public void encodeTime(int time) {
        encodeByte(false);
        encodeInt(time);
    }

    public void release() {
    }

    public void encodeFT(LocalDateTime localDateTime) {
        encodeFT(FileTime.fromDate(localDateTime));
    }

    public void encode(Encodable encodable) {
        encodable.encode(this);
    }

    public void setLoopback(boolean loopback) {
        this.loopback = loopback;
    }

    public int encodeEncryptedBuffer(byte[] buffer) {
        int randomKey = Util.getRandom(Integer.MAX_VALUE - 1);
        encodeSecureBuffer(randomKey, buffer);
        return randomKey;
    }

    /**
     * Writes the key, the length and the encrypted buffer (the client's secure buffer reader).
     */
    public void encodeSecureBuffer(int key, byte[] buffer) {
        encodeInt(key);
        encodeInt(buffer.length);
        encodeEncryptedBuffer(key, buffer);
    }

    /**
     * Encrypts the buffer the way the v272 client decrypts it (0x143de80c0): per 4 bytes xor 0xAAAABBBB, minus key >>> 7,
     * minus 0x369F144D, xor key, after adding offset * key; the bytes left over the same with byte constants.
     */
    public void encodeEncryptedBuffer(int key, byte[] buffer) {
        int size = buffer.length;
        byte[] resBuf = new byte[buffer.length];

        int i = 0;
        for (; i < size - (size % 4); i += 4) {
            byte[] curInt = new byte[4];
            System.arraycopy(buffer, i, curInt, 0, 4);

            int toInt = Util.toInt(curInt);
            toInt += i * key;
            toInt ^= 0xAAAABBBB;
            toInt -= key >>> 7;
            toInt -= 916395085; // hardcode-ok
            toInt ^= key;

            resBuf[i] = (byte) (toInt & 0xFF);
            resBuf[i + 1] = (byte) ((toInt >>> 8) & 0xFF);
            resBuf[i + 2] = (byte) ((toInt >>> 16) & 0xFF);
            resBuf[i + 3] = (byte) ((toInt >>> 24) & 0xFF);
        }

        for (; i < size; i++) {
            int curByte = buffer[i] & 0xFF;
            curByte += i * key;
            curByte ^= 0xAB;
            curByte -= key >>> 7;
            curByte -= 55;
            curByte ^= key >>> 1;

            resBuf[i] = (byte) (curByte & 0xFF);
        }

        encodeArr(resBuf);
    }
}
