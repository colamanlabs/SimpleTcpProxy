package com.colamanlabs.simpletcpproxy.proxy;

import com.colamanlabs.simpletcpproxy.config.ProxyProperties;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.socket.SocketChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * 클라이언트 연결(child channel)마다, 그 클라이언트에 배정된 워커 스레드에서 호출된다.
 * legacy Socket API 로 origin 서버에 연결하고, 요청 전달 핸들러를 붙이고, 응답 읽기 작업을 같은 워커에 넣는다.
 * 이후 이 클라이언트의 요청·응답은 모두 이 워커 스레드 하나가 처리한다.
 */
public class ProxyFrontendInitializer extends ChannelInitializer<SocketChannel>
{
    private static final Logger log = LoggerFactory.getLogger(ProxyFrontendInitializer.class);

    private final ProxyProperties proxyProperties;

    private final WorkerAssigner workerAssigner;

    public ProxyFrontendInitializer(ProxyProperties proxyProperties, WorkerAssigner workerAssigner)
    {
        this.proxyProperties = proxyProperties;
        this.workerAssigner = workerAssigner;
    }

    @Override
    protected void initChannel(SocketChannel inboundChannel)
    {
        // origin 연결 실패로 바로 닫히는 경우까지 포함해, 채널이 닫히면 항상 워커를 반납한다
        inboundChannel.closeFuture().addListener(new WorkerReleaseListener(workerAssigner));

        log.info("클라이언트 연결: {} (사용 중 워커 {}/{})",
                inboundChannel.remoteAddress(),
                workerAssigner.getBusyCount(),
                workerAssigner.getWorkerCount());

        InetSocketAddress originAddress = new InetSocketAddress(proxyProperties.getOriginHost(), proxyProperties.getOriginPort());
        Socket originSocket = new Socket();
        try
        {
            // 워커 스레드에서 블로킹으로 연결한다 (워커가 이 클라이언트 전용이므로 다른 클라이언트에는 영향이 없다)
            originSocket.connect(originAddress, proxyProperties.getConnectTimeoutMillis());
            originSocket.setTcpNoDelay(true);
            // 응답 읽기가 이 시간 이상 막히지 않게 해, 그 사이 워커가 클라이언트 요청도 처리할 수 있게 한다
            originSocket.setSoTimeout(proxyProperties.getOriginReadTimeoutMillis());
        }
        catch (IOException e)
        {
            log.warn("origin 연결 실패: {}:{} ({})", proxyProperties.getOriginHost(), proxyProperties.getOriginPort(), e.toString());
            SocketCloser.closeQuietly(originSocket);
            inboundChannel.close();
            return;
        }

        log.info("origin 연결: {} -> {}", inboundChannel.remoteAddress(), originSocket.getRemoteSocketAddress());

        inboundChannel.pipeline().addLast(new ProxyFrontendHandler(originSocket));

        // 응답 읽기도 같은 워커 스레드에서 돈다 (별도 스레드를 만들지 않는다)
        OriginResponsePump responsePump = new OriginResponsePump(originSocket, inboundChannel,
                proxyProperties.getOriginReadTimeoutMillis());
        inboundChannel.eventLoop().execute(responsePump);
    }
}
