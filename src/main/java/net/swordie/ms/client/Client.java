package net.swordie.ms.client;

import net.swordie.ms.Server;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.netty.SendTrail;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.connection.crypto.TripleDESCipher;
import net.swordie.ms.connection.netty.LoginOrder;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.packet.ClientSocket;
import net.swordie.ms.connection.packet.Login;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.enums.ResolutionType;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.World;

import java.util.*;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Created by Sjonnie on 2/18/2017.
 */
public class Client extends NettyClient {
    public static final int MAX_UNACKED_PINGS = 12; // 2 minutes (120 seconds)

	/*
    How2update key:
    Find CryptoPP::Init (55 8b ec 6a ff 68 ? ? ? ? 64 a1 00 00 00 00 50 51 56 a1 ? ? ? ? 33 c5 50 8d ? ? 64 a3 00 00 00 00 8b f1 89 75 f0 e8 ? ? ? ? c7 06 ? ? ? ? 8b ce)
    Put BP on that
    Check stack
     */
	private static final String TRIPLE_DES_KEY = "N3x@nGLEUH@ckEr!";

	private Char chr;
	private Lock lock;
	private Account account;
	private volatile SendTrail sendTrail;
	private User user;
	private int channel;
	private byte worldId;
	private boolean authorized;
	private Channel channelInstance;
	private byte[] machineID;
	private int displayFormat;
	private volatile Integer displayRevisionSent;
	private final Object displayLock = new Object();
	private Map<Short, Short> encryptedHeaderToNormalHeaders = new HashMap<>();
	private int oldChannel;
	private long ping;
	private long lastPingTime;
	private boolean waitingForAliveAck;
	private int unackedPings;
	private ScheduledFuture pingSender;
	private boolean inGame;
	private ResolutionType resolution;
	private final Object fieldInitializationLock = new Object();
	private volatile List<Packet> fieldInitializationPackets;
	private volatile boolean loginSequence;

	public Client(io.netty.channel.Channel channel, byte[] sendSeq, byte[] recvSeq) {
		super(channel, sendSeq, recvSeq);
		lock = new ReentrantLock(true);
	}

	/** Character projections must wait for both the channel cipher and the client's CharacterData. */
	public void beginFieldInitialization() {
		synchronized (fieldInitializationLock) {
			if (fieldInitializationPackets != null) throw new IllegalStateException("Field initialization already started");
			fieldInitializationPackets = new ArrayList<>();
		}
	}

	/** A login's packets are held from here to {@link #finishLoginSequence()} and sent in GMS's order. */
	public void beginLoginSequence() {
		synchronized (fieldInitializationLock) {
			beginFieldInitialization();
			loginSequence = true;
		}
	}

	public void finishLoginSequence() {
		List<Packet> held;
		synchronized (fieldInitializationLock) {
			if (!loginSequence) {
				return;
			}
			loginSequence = false;
			held = fieldInitializationPackets;
			fieldInitializationPackets = null;
			if (held != null) {
				for (var packet : LoginOrder.INSTANCE.sort(held)) super.write(packet);
			}
		}
	}

	@Override
	public void write(Packet packet) {
		if (loginSequence) {
			synchronized (fieldInitializationLock) {
				if (loginSequence && packet.getHeader() != OutHeader.OPCODE_ENCRYPTION.getValue()) {
					if (packet.getHeader() == OutHeader.SET_FIELD.getValue() && getChr() == null) {
						throw new IllegalStateException("SET_FIELD requires an attached character");
					}
					fieldInitializationPackets.add(packet);
					return;
				}
			}
		}
		if (fieldInitializationPackets != null) {
			synchronized (fieldInitializationLock) {
				if (fieldInitializationPackets != null) {
					int opcode = packet.getHeader();
					if (opcode == OutHeader.SET_FIELD.getValue()) {
						if (getChr() == null) throw new IllegalStateException("SET_FIELD requires an attached character");
						super.write(packet);
						for (var update : fieldInitializationPackets) super.write(update);
						fieldInitializationPackets = null;
						return;
					}
					if (opcode != OutHeader.CHANNEL_ENTER_FLAG.getValue() && opcode != OutHeader.OPCODE_ENCRYPTION.getValue()) {
						fieldInitializationPackets.add(packet);
						return;
					}
				}
			}
		}
		super.write(packet);
	}

	@Override
	protected void sent(Packet packet) {
		SendTrail trail = getSendTrail();
		if (trail == null) {
			return;
		}
		Char c = getChr();
		trail.record(packet.getHeader(), packet.size(), c == null ? 0 : c.getFieldID(), System.currentTimeMillis());
	}

	/** The login's trail, null before login; the first call of a connection marks where it starts. */
	public SendTrail getSendTrail() {
		SendTrail trail = sendTrail;
		if (trail != null && !trail.isDropped()) {
			return trail;
		}
		User u = user;
		if (u == null) {
			return null;
		}
		long now = System.currentTimeMillis();
		trail = Server.getInstance().getSendTrail(u.getId());
		trail.markConnection(now);
		sendTrail = trail;
		return trail;
	}

	public void setAccount(Account account) {
		this.account = account;
	}

	public Lock getLock() {
		return lock;
	}

	public void write(byte[] data) {
		write(new OutPacket(data));
	}

	public void sendPing() {
		lastPingTime = System.currentTimeMillis();
		waitingForAliveAck = true;
		unackedPings++;
		if (unackedPings < MAX_UNACKED_PINGS) {
			write(inGame ? new OutPacket(OutHeader.PING_CHECK_RESULT) : Login.sendAliveReq());
		} else {

			//Needs to be above remove user, cause else you can somehow stay in game when disconnected. Somehow this doesn't get ran if it's below the if getUser()
			close();

			if (getUser() != null) {
				Server.getInstance().removeUser(user);
			}
		}
	}

	public void setPing(long ping) {
		this.ping = ping;
	}

	public long getPing() {
		return ping;
	}

	public long getLastPingTime() {
		return lastPingTime;
	}

	public boolean isWaitingForAliveAck() {
		return waitingForAliveAck;
	}

	public Account getAccount() {
		return account;
	}

	public void setChannel(int channel) {
		this.channel = channel;
	}

	public int getChannel() {
		return channel;
	}

	public byte getWorldId() {
		return worldId;
	}

	public void setWorldId(byte worldId) {
		this.worldId = worldId;
	}

	public Char getChr() {
		return chr;
	}

	@Override
	public String logWho() {
		Char c = chr;
		return c == null ? "-" : c.getName();
	}

	public void setChr(Char chr) {
		this.chr = chr;
	}

	public void setAuthorized(boolean authorized) {
		this.authorized = authorized;
	}

	public boolean isAuthorized() {
		return authorized;
	}

	public void setChannelInstance(Channel channelInstance) {
		this.channelInstance = channelInstance;
	}

	public Channel getChannelInstance() {
		return channelInstance;
	}

	public World getWorld() {
		return Server.getInstance().getWorldById(getWorldId());
	}

	/**
	 * The v271 login knows only the first 10 bytes of the machine id (CHECK_SPW_REQUEST's hwid string); a shorter
	 * stored id is compared as a prefix of the game connection's 16 bytes. An empty stored id is one the login couldn't
	 * know (a macOS client sends no hwid): any id passes and the caller's IP check stands alone.
	 */
	public boolean hasCorrectMachineID(byte[] machineID) {
		byte[] own = getMachineID();
		if (own == null || machineID == null) {
			return own == machineID;
		}
		if (own.length == 0) {
			return true;
		}
		if (own.length < machineID.length) {
			return Arrays.equals(own, 0, own.length, machineID, 0, own.length);
		}
		return Arrays.equals(machineID, own);
	}

    /** The reward display format the client's hook announced at MIGRATE_IN; 0 = none. */
    public int getDisplayFormat() {
        return displayFormat;
    }

    public void setDisplayFormat(int displayFormat) {
        this.displayFormat = displayFormat;
    }

    /** @return the revision of the last reward display list sent on this connection, null when none was */
    public Integer getDisplayRevisionSent() {
        return displayRevisionSent;
    }

    /** Held while a reward display list is computed, compared, written and recorded, so the last one written is the one recorded. */
    public Object getDisplayLock() {
        return displayLock;
    }

    public void setDisplayRevisionSent(Integer displayRevisionSent) {
        this.displayRevisionSent = displayRevisionSent;
    }

    public void setMachineID(byte[] machineID) {
        this.machineID = machineID;
    }

    public byte[] getMachineID() {
        return machineID;
    }

	public void sendOpcodeEncryption() {
		byte[] key = new byte[24];

		System.arraycopy(TRIPLE_DES_KEY.getBytes(), 0, key, 0, 16);
		System.arraycopy(key, 0, key, 16, 8);

		TripleDESCipher cipher = new TripleDESCipher(key);
		StringBuilder content = new StringBuilder();

		List<Integer> possibleNums = new ArrayList<>();
		for (int i = InHeader.BEGIN_USER.getValue(); i < 9999; i++) {
			possibleNums.add(i);
		}

		for (short header = InHeader.BEGIN_USER.getValue(); header < InHeader.NO.getValue(); header++) {
			int randNum = Util.getRandomFromCollection(possibleNums);
			possibleNums.remove((Integer) randNum);
			String num = String.format("%04d", randNum);
			encryptedHeaderToNormalHeaders.put((short) randNum, header);
			content.append(num);
		}

		var contentBytes = content.toString().getBytes();
		byte[] encryptedBuf = cipher.encrypt(contentBytes);

		write(ClientSocket.opcodeEncryption(4, encryptedBuf));
	}

	public Map<Short, Short> getEncryptedHeaderToNormalHeaders() {
		return encryptedHeaderToNormalHeaders;
	}

	public void setOldChannel(int oldChannel) {
        this.oldChannel = oldChannel;
    }

    public int getOldChannel() {
        return oldChannel;
    }

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.sendTrail = null;
		this.user = user;
	}

	@Override
	public void close() {
		synchronized (fieldInitializationLock) {
			if (fieldInitializationPackets != null) {
				fieldInitializationPackets.forEach(Packet::release);
				fieldInitializationPackets = null;
			}
		}
		EventManager.stopTimer(pingSender);
		pingSender = null;
		super.close();
	}

	public void startPingSending() {
		startPingSending(0);
	}

	public void startGamePing(long initialDelay) {
		inGame = true;
		if (net.swordie.ms.ServerSettings.getBoolean("test.noGamePing", false)) {
			return;
		}
		pingSender = EventManager.addFixedRateEvent(this::sendPing, initialDelay, 10000);
	}

	public void startPingSending(long initialDelay) {
		if (net.swordie.ms.ServerSettings.getBoolean("test.noPing", false)) {
			return; // the login client doesn't answer 32 in test 2
		}
		pingSender = EventManager.addFixedRateEvent(this::sendPing, initialDelay, 10000);
	}

	public void resetUnackedPings() {
		unackedPings = 0;
	}

	public ResolutionType getResolution() {
		return resolution;
	}

	public void setResolution(ResolutionType resolution) {
		this.resolution = resolution;
	}

	public void requestResolution() {
		write(UserLocal.sendClientResolution());
	}
}
