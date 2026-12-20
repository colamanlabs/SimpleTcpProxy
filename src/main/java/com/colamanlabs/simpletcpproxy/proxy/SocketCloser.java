package com.colamanlabs.simpletcpproxy.proxy;

import java.io.IOException;
import java.net.Socket;

/**
 * legacy Socket 종료 유틸리티
 */
public final class SocketCloser
{
    private SocketCloser()
    {
    }

    /**
     * 예외 없이 Socket 을 닫는다. 이미 닫혀 있으면 아무 일도 하지 않는다.
     */
    public static void closeQuietly(Socket socket)
    {
        try
        {
            socket.close();
        }
        catch (IOException e)
        {
            // 종료 중 예외는 무시한다
        }
    }
}
