package com.colamanlabs.simpletcpproxy.proxy;

import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;

/**
 * 채널 종료 유틸리티
 */
public final class ChannelCloser
{
    private ChannelCloser()
    {
    }

    /**
     * 아직 보내지 못한 데이터를 모두 보낸 뒤 채널을 닫는다.
     */
    public static void closeOnFlush(Channel channel)
    {
        if (channel.isActive() == true)
        {
            channel.writeAndFlush(Unpooled.EMPTY_BUFFER).addListener(ChannelFutureListener.CLOSE);
        }
    }
}
