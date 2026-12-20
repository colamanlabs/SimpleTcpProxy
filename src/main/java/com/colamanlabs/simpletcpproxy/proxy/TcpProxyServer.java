package com.colamanlabs.simpletcpproxy.proxy;

import com.colamanlabs.simpletcpproxy.config.ProxyProperties;
import com.colamanlabs.simpletcpproxy.config.ProxyPropertiesValidator;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.MultiThreadIoEventLoopGroup;
import io.netty.channel.nio.NioIoHandler;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.ThreadPerTaskExecutor;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Netty 기반 TCP 프록시 서버.
 * 클라이언트 연결을 받아, 받은 바이트를 그대로 origin 서버로 전달하고 응답을 다시 클라이언트로 돌려준다.
 * 클라이언트 쪽은 Netty, origin 쪽은 legacy Socket API(java.net.Socket)로 통신한다.
 * <p>
 * 워커 스레드 1개는 클라이언트 1명만 맡고, 그 클라이언트의 요청과 응답을 모두 처리한다.
 * 그래서 로그의 스레드 이름(worker-0001 ...)만으로 한 클라이언트의 전체 흐름을 추적할 수 있다.
 * <p>
 * 워커 스레드는 클라이언트가 배정될 때 하나씩 생겨 max-worker-thread-count 까지 늘어난다.
 * 동시 접속 상한은 이 값이며, 모든 워커가 사용 중이면 새 연결은 즉시 거부한다.
 */
@Component
public class TcpProxyServer
{
    private static final Logger log = LoggerFactory.getLogger(TcpProxyServer.class);

    private final ProxyProperties proxyProperties;

    private final EventLoopGroup bossGroup;

    private final EventLoopGroup workerGroup;

    /**
     * 워커 스레드 1개에 클라이언트 1명만 배정하는 chooser (workerGroup 에 끼워져 있다)
     */
    private final WorkerAssigner workerAssigner;

    public TcpProxyServer(ProxyProperties proxyProperties)
    {
        // 잘못된 설정이면 스레드를 만들기 전에 예외로 시작을 막는다
        ProxyPropertiesValidator.validate(proxyProperties);

        this.proxyProperties = proxyProperties;

        // Netty 4.1 의 new NioEventLoopGroup(1) 과 같다. 4.2 에서는 NioEventLoopGroup 이 deprecated 이므로
        // MultiThreadIoEventLoopGroup 으로 만든다. (이름과 달리 스레드는 boss-thread-count 개)
        this.bossGroup = new MultiThreadIoEventLoopGroup(proxyProperties.getBossThreadCount(),
                new ProxyThreadFactory(proxyProperties.getBossThreadPrefix()), NioIoHandler.newFactory());

        // 이벤트 루프를 최대 개수만큼 만들어 두지만, 각 루프의 스레드는 첫 클라이언트가 배정될 때 생긴다
        WorkerAssignerFactory workerAssignerFactory = new WorkerAssignerFactory();
        this.workerGroup = new MultiThreadIoEventLoopGroup(proxyProperties.getMaxWorkerThreadCount(),
                new ThreadPerTaskExecutor(new ProxyThreadFactory(proxyProperties.getWorkerThreadPrefix())),
                workerAssignerFactory, NioIoHandler.newFactory());
        this.workerAssigner = workerAssignerFactory.getAssigner();
    }

    /**
     * 포트를 열고 클라이언트 연결을 받기 시작한다.
     * 애플리케이션 준비가 끝난 뒤 ApplicationReadyInitializer 가 호출한다.
     */
    public void start()
    {
        ServerBootstrap bootstrap = new ServerBootstrap();
        bootstrap.group(bossGroup, workerGroup);
        bootstrap.channel(NioServerSocketChannel.class);
        bootstrap.option(ChannelOption.SO_BACKLOG, proxyProperties.getSoBacklog());
        // 서버 채널에서 새 연결을 워커에 배정하기 전에 빈 워커가 있는지 확인한다
        bootstrap.handler(new ConnectionAdmissionHandler(workerAssigner));
        bootstrap.childHandler(new ProxyFrontendInitializer(proxyProperties, workerAssigner));
        bootstrap.childOption(ChannelOption.TCP_NODELAY, true);

        try
        {
            Channel serverChannel = bootstrap.bind(proxyProperties.getListenPort()).sync().channel();
            log.info("TCP 프록시 시작: listen={}, origin={}:{}, maxWorkerThreadCount={}, originReadTimeoutMillis={}",
                    serverChannel.localAddress(),
                    proxyProperties.getOriginHost(),
                    proxyProperties.getOriginPort(),
                    workerAssigner.getWorkerCount(),
                    proxyProperties.getOriginReadTimeoutMillis());
        }
        catch (InterruptedException e)
        {
            shutdownGroups();
            // 인터럽트 상태를 되살리고, 이벤트 리스너에서 던질 수 있는 unchecked 예외로 감싼다
            Thread.currentThread().interrupt();
            throw new IllegalStateException("TCP 프록시 시작 중 인터럽트되었습니다", e);
        }
        catch (RuntimeException e)
        {
            // 포트 사용 중 등으로 bind 에 실패하면 스레드가 남지 않도록 정리한다
            shutdownGroups();
            throw e;
        }
    }

    @PreDestroy
    public void stop()
    {
        log.info("TCP 프록시 종료 중");
        long startMillis = System.currentTimeMillis();
        shutdownGroups();
        log.info("TCP 프록시 종료 완료 ({} ms)", System.currentTimeMillis() - startMillis);
    }

    private void shutdownGroups()
    {
        long quietPeriodSeconds = proxyProperties.getShutdownQuietPeriodSeconds();
        long timeoutSeconds = proxyProperties.getShutdownTimeoutSeconds();

        // boss·worker 를 함께 종료 요청한 뒤 둘 다 끝나기를 기다린다
        Future<?> bossTermination = bossGroup.shutdownGracefully(quietPeriodSeconds, timeoutSeconds, TimeUnit.SECONDS);
        Future<?> workerTermination = workerGroup.shutdownGracefully(quietPeriodSeconds, timeoutSeconds, TimeUnit.SECONDS);
        bossTermination.syncUninterruptibly();
        workerTermination.syncUninterruptibly();
    }
}
