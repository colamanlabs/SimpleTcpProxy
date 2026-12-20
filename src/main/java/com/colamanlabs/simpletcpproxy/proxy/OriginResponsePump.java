package com.colamanlabs.simpletcpproxy.proxy;

import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import io.netty.channel.EventLoop;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.concurrent.TimeUnit;

/**
 * origin Socket 에서 응답을 읽어 가공 없이 그대로 클라이언트 채널로 돌려준다.
 * <p>
 * 클라이언트를 맡은 워커 스레드(이벤트 루프)에서 실행되므로, 요청과 응답을 같은 스레드가 처리한다.
 * 한 번 실행할 때 origin 응답을 최대 soTimeout(origin-read-timeout-millis) 동안 블로킹으로 기다리고,
 * 끝나면 자기 자신을 다시 예약한다. (scheduleNext)
 * 그 사이 워커는 Netty I/O(클라이언트 요청 수신 → origin 전달)를 처리한다.
 * <p>
 * 클라이언트 채널이나 origin Socket 이 닫히면 더 이상 자신을 다시 넣지 않고 끝난다.
 */
public class OriginResponsePump implements Runnable
{
    private static final Logger log = LoggerFactory.getLogger(OriginResponsePump.class);

    /**
     * 한 번에 읽을 최대 바이트 수
     */
    private static final int READ_BUFFER_SIZE = 8192;

    private final Socket originSocket;

    private final Channel inboundChannel;

    /**
     * 클라이언트가 느려 쓰기 대기열이 찼을 때, 다시 확인하기까지 기다리는 시간 (밀리초)
     */
    private final int retryDelayMillis;

    public OriginResponsePump(Socket originSocket, Channel inboundChannel, int retryDelayMillis)
    {
        this.originSocket = originSocket;
        this.inboundChannel = inboundChannel;
        this.retryDelayMillis = retryDelayMillis;
    }

    @Override
    public void run()
    {
        EventLoop worker = inboundChannel.eventLoop();

        if ( (inboundChannel.isActive() == false) || (originSocket.isClosed() == true) )
        {
            // 연결이 끝났으므로 다시 예약하지 않고 끝낸다
            return;
        }

        if (worker.isShuttingDown() == true)
        {
            // 서버 종료 중에는 계속 작업을 넣으면 워커가 끝나지 않으므로 연결을 닫고 끝낸다
            closeBoth();
            return;
        }

        if (inboundChannel.isWritable() == false)
        {
            // 클라이언트가 느리면 origin 읽기를 잠시 멈춘다 (흐름 제어)
            worker.schedule(this, retryDelayMillis, TimeUnit.MILLISECONDS);
            return;
        }

        ByteBuf buffer = inboundChannel.alloc().buffer(READ_BUFFER_SIZE);
        try
        {
            int length = buffer.writeBytes(originSocket.getInputStream(), READ_BUFFER_SIZE);
            if (length == -1)
            {
                buffer.release();
                log.debug("origin 연결 종료: {}", originSocket.getRemoteSocketAddress());
                closeBoth();
                return;
            }

            log.debug("응답 전달 origin -> client: {} bytes ({})", length, inboundChannel.remoteAddress());
            inboundChannel.writeAndFlush(buffer);
            scheduleNext(worker);
        }
        catch (SocketTimeoutException e)
        {
            // 대기 시간 안에 응답이 없었다. 클라이언트 요청을 처리할 수 있게 워커에 양보한 뒤 다시 읽는다
            buffer.release();
            scheduleNext(worker);
        }
        catch (IOException e)
        {
            buffer.release();
            if (originSocket.isClosed() == true)
            {
                // 클라이언트가 먼저 끊어 Socket 이 닫힌 경우
                log.debug("origin 읽기 종료: {}", originSocket.getRemoteSocketAddress());
            }
            else
            {
                log.warn("origin 읽기 실패: {} ({})", originSocket.getRemoteSocketAddress(), e.toString());
            }
            closeBoth();
        }
    }

    /**
     * 다음 읽기를 예약한다.
     * <p>
     * execute() 로 바로 다시 넣으면 Netty 가 작업 큐를 비울 때까지(최대 1초) 작업만 계속 돌려
     * 클라이언트 I/O 처리가 그만큼 밀린다.
     * schedule() 로 넣은 작업은 다음 루프 회차에서야 꺼내지므로, 한 번 읽을 때마다 반드시 I/O 처리 차례가 돌아온다.
     */
    private void scheduleNext(EventLoop worker)
    {
        worker.schedule(this, 0, TimeUnit.NANOSECONDS);
    }

    private void closeBoth()
    {
        SocketCloser.closeQuietly(originSocket);
        ChannelCloser.closeOnFlush(inboundChannel);
    }
}
