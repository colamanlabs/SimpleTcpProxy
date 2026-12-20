package com.colamanlabs.simpletcpproxy.proxy;

import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 클라이언트 채널이 닫히면 그 채널이 쓰던 워커 스레드를 반납한다.
 */
public class WorkerReleaseListener implements ChannelFutureListener
{
    private static final Logger log = LoggerFactory.getLogger(WorkerReleaseListener.class);

    private final WorkerAssigner workerAssigner;

    public WorkerReleaseListener(WorkerAssigner workerAssigner)
    {
        this.workerAssigner = workerAssigner;
    }

    @Override
    public void operationComplete(ChannelFuture future)
    {
        workerAssigner.release(future.channel().eventLoop());
        log.info("워커 반납 (사용 중 워커 {}/{})", workerAssigner.getBusyCount(), workerAssigner.getWorkerCount());
    }
}
