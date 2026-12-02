package net.swordie.ms.connection.netty;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import net.swordie.ms.Server;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.Client;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.packet.GmsLoginTables;
import net.swordie.ms.connection.packet.Login;
import net.swordie.ms.connection.packet.LoginContextPackets;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Random;

import static net.swordie.ms.connection.netty.NettyClient.CLIENT_KEY;

/**
 * Created by Sjonnie on 2/18/2017.
 */
public class LoginAcceptor implements Runnable{

    private static final Logger log = LogManager.getRootLogger();
    @Override
    public void run() {
        // Taken from http://netty.io/wiki/user-guide-for-4.x.html

        EventLoopGroup bossGroup = new NioEventLoopGroup();
        EventLoopGroup workerGroup = new NioEventLoopGroup();
        try {
            ServerBootstrap b = new ServerBootstrap();
            b.group(bossGroup, workerGroup);
            b.channel(NioServerSocketChannel.class);
            b.childHandler(new ChannelInitializer<SocketChannel>() {

                @Override
                protected void initChannel(SocketChannel ch) {

                    ChannelHandler.addIdleReaper(ch.pipeline());
                    ch.pipeline().addLast(new PacketDecoder(), new ChannelHandler(true), new PacketEncoder(), new InPacketReleaser());

                    byte[] siv = new byte[4];
                    byte[] riv = new byte[4];

                    Random random = new Random();
                    random.nextBytes(siv);
                    random.nextBytes(riv);

                    Client c = new Client(ch, siv, riv);
                    c.write(Login.sendConnect(riv, siv, false));

                    if (c.getIP().equalsIgnoreCase("127.0.0.1")) {
                        Server.DEBUG = true;
                    }

                    ch.attr(CLIENT_KEY).set(c);
                    ch.attr(Client.CRYPTO_KEY).set(new MapleCrypto());

                    if (!net.swordie.ms.ServerSettings.getBoolean("test.skipEarlyPackets", false)) {
                        c.write(Login.sendSecurityPacket());
                        c.write(Login.sendServerValues());
                        c.write(Login.sendServerEnvironment());
                        c.write(Login.sendWzCheckList());
                        c.write(Login.sendSecurityCodePacket());
                        GmsLoginTables.packets(LoginContextPackets.Slot.LOGIN_SERVER_AFTER_SECURITY_CODE).forEach(c::write);
                        c.write(Login.sendSecurityCodePacketAttach());
                    }

                    c.startPingSending();
                }
            });

            b.childOption(ChannelOption.TCP_NODELAY, true);
            b.childOption(ChannelOption.SO_KEEPALIVE, true);

            // Bind and start to accept incoming connections.
            String host = net.swordie.ms.ServerSettings.getString("test.bindAddress", "");
            ChannelFuture f = (host.isEmpty() ? b.bind(ServerConstants.LOGIN_PORT)
                    : b.bind(host, ServerConstants.LOGIN_PORT)).sync();
            log.info(String.format("Login listening on port %d%s", ServerConstants.LOGIN_PORT,
                    host.isEmpty() ? "" : " (" + host + " only)"));

            // Wait until the server socket is closed.
            // In this example, this does not happen, but you can do that to gracefully
            // shut down your server.
            f.channel().closeFuture().sync();
        } catch (InterruptedException e) {
            log.error("LoginAcceptor.initChannel", e);
        } finally {
            workerGroup.shutdownGracefully();
            bossGroup.shutdownGracefully();
        }
    }
}
