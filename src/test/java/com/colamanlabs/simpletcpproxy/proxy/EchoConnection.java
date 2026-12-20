package com.colamanlabs.simpletcpproxy.proxy;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;

/**
 * 테스트용 origin 연결 하나. 받은 바이트를 그대로 돌려준다.
 */
public class EchoConnection implements Runnable
{
    /**
     * 읽기 버퍼 크기
     */
    private static final int BUFFER_SIZE = 4096;

    private final Socket socket;

    public EchoConnection(Socket socket)
    {
        this.socket = socket;
    }

    @Override
    public void run()
    {
        try (Socket target = socket)
        {
            InputStream in = target.getInputStream();
            OutputStream out = target.getOutputStream();
            byte[] buffer = new byte[BUFFER_SIZE];
            int length = in.read(buffer);
            while (length != -1)
            {
                out.write(buffer, 0, length);
                out.flush();
                length = in.read(buffer);
            }
        }
        catch (IOException e)
        {
            // 상대가 끊으면서 나는 예외는 무시한다
        }
    }
}
