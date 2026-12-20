package com.colamanlabs.simpletcpproxy.proxy;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * 테스트용 origin 서버. 연결을 계속 받아, 연결마다 스레드를 띄워 받은 바이트를 그대로 돌려준다.
 * ServerSocket 을 닫으면 끝난다.
 */
public class EchoOriginServer implements Runnable
{
    private final ServerSocket serverSocket;

    public EchoOriginServer(ServerSocket serverSocket)
    {
        this.serverSocket = serverSocket;
    }

    @Override
    public void run()
    {
        try
        {
            while (serverSocket.isClosed() == false)
            {
                Socket socket = serverSocket.accept();
                Thread connectionThread = new Thread(new EchoConnection(socket), "echo-connection");
                connectionThread.setDaemon(true);
                connectionThread.start();
            }
        }
        catch (IOException e)
        {
            // 테스트 종료로 ServerSocket 이 닫히면 accept 가 예외로 풀린다
        }
    }
}
