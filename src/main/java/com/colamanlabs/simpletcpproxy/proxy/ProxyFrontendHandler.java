package com.colamanlabs.simpletcpproxy.proxy;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.util.ReferenceCountUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;

/**
 * 클라이언트 쪽 채널 핸들러.
 * 클라이언트가 보낸 데이터를 가공 없이 그대로 origin Socket 에 쓴다. (Netty 워커 스레드에서 블로킹 쓰기)
 * <p>
 * 연결마다 새 인스턴스를 만든다. (짝지어진 origin Socket 을 들고 있기 때문)
 */
public class ProxyFrontendHandler extends ChannelInboundHandlerAdapter
{
    private static final Logger log = LoggerFactory.getLogger(ProxyFrontendHandler.class);

    /**
     * 이 클라이언트 연결과 짝지어진 origin Socket
     */
    private final Socket originSocket;

    public ProxyFrontendHandler(Socket originSocket)
    {
        this.originSocket = originSocket;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg)
    {
        ByteBuf buffer = (ByteBuf) msg;
        try
        {
            int length = buffer.readableBytes();
            OutputStream out = originSocket.getOutputStream();

            // Netty 버퍼(ByteBuf)의 내용을 byte[] 로 옮긴 뒤 origin 에 쓴다
            byte[] data = new byte[length];
            buffer.readBytes(data);

            out.write(data);
            out.flush();
            log.debug("요청 전달 client -> origin: {} bytes ({})", length, ctx.channel().remoteAddress());
        }
        catch (IOException e)
        {
            log.warn("origin 쓰기 실패: {} ({})", originSocket.getRemoteSocketAddress(), e.toString());
            ctx.close();
        }
        finally
        {
            ReferenceCountUtil.release(buffer);
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx)
    {
        log.info("클라이언트 연결 종료: {}", ctx.channel().remoteAddress());
        // Socket 을 닫으면 OriginResponsePump 가 다음 실행에서 이를 보고 끝난다
        SocketCloser.closeQuietly(originSocket);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause)
    {
        log.warn("클라이언트 채널 오류: {}", ctx.channel().remoteAddress(), cause);
        ChannelCloser.closeOnFlush(ctx.channel());
    }
}
