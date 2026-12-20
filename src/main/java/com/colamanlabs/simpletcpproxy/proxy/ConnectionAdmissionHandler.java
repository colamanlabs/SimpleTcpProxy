package com.colamanlabs.simpletcpproxy.proxy;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 서버(boss) 채널 파이프라인에서 새 연결을 워커에 배정하기 전에 받아 본다.
 * 비어 있는 워커가 없으면 그 연결을 즉시 닫고, 있으면 다음 단계(워커 배정·등록)로 넘긴다.
 * <p>
 * ServerBootstrap.handler() 로 등록한 핸들러는 Netty 의 연결 등록 처리(ServerBootstrapAcceptor)보다 앞에 놓인다.
 * boss 스레드는 1개뿐이고 워커 배정(WorkerAssigner.next)도 같은 boss 스레드에서 이어서 일어나므로,
 * 여기서 확인한 빈 워커를 다른 연결이 먼저 가져가는 일은 없다.
 */
public class ConnectionAdmissionHandler extends ChannelInboundHandlerAdapter
{
    private static final Logger log = LoggerFactory.getLogger(ConnectionAdmissionHandler.class);

    private final WorkerAssigner workerAssigner;

    public ConnectionAdmissionHandler(WorkerAssigner workerAssigner)
    {
        this.workerAssigner = workerAssigner;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg)
    {
        Channel childChannel = (Channel) msg;
        if (workerAssigner.hasFreeWorker() == false)
        {
            log.warn("빈 워커 스레드가 없어 연결을 거부합니다: {} (워커 {}개 모두 사용 중)",
                    childChannel.remoteAddress(), workerAssigner.getWorkerCount());
            // 아직 이벤트 루프에 등록되지 않은 채널이므로 close() 대신 closeForcibly() 로 닫는다
            childChannel.unsafe().closeForcibly();
            return;
        }
        ctx.fireChannelRead(msg);
    }
}
