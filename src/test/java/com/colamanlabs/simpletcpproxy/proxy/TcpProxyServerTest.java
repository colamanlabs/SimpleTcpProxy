package com.colamanlabs.simpletcpproxy.proxy;

import com.colamanlabs.simpletcpproxy.config.ProxyProperties;
import org.junit.jupiter.api.Test;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TcpProxyServerTest
{
    /**
     * 테스트 소켓 읽기 타임아웃 (밀리초)
     */
    private static final int SOCKET_TIMEOUT_MILLIS = 5000;

    /**
     * 워커 반납을 기다리는 최대 시간 (밀리초)
     */
    private static final long RELEASE_WAIT_MILLIS = 3000;

    @Test
    void forwardsRequestToOriginAndReturnsResponse() throws Exception
    {
        try (ServerSocket originSocket = startEchoOrigin())
        {
            ProxyProperties proxyProperties = newProxyProperties(originSocket, 2);
            TcpProxyServer proxyServer = new TcpProxyServer(proxyProperties);
            proxyServer.start();
            try (Socket client = connect(proxyProperties))
            {
                assertEquals("hello, proxy", roundTrip(client, "hello, proxy"));
            }
            finally
            {
                proxyServer.stop();
            }
        }
    }

    @Test
    void rejectsClientWhenAllWorkersAreBusyAndAcceptsAfterRelease() throws Exception
    {
        try (ServerSocket originSocket = startEchoOrigin())
        {
            ProxyProperties proxyProperties = newProxyProperties(originSocket, 2);
            TcpProxyServer proxyServer = new TcpProxyServer(proxyProperties);
            proxyServer.start();
            try (Socket client1 = connect(proxyProperties); Socket client2 = connect(proxyProperties))
            {
                // 워커 2개를 각각 한 클라이언트가 차지한다
                assertEquals("one", roundTrip(client1, "one"));
                assertEquals("two", roundTrip(client2, "two"));
                assertEquals(2, countLiveWorkerThreads(), "워커 스레드는 클라이언트 수만큼만 생겨야 한다");

                // 세 번째 클라이언트는 빈 워커가 없어 바로 끊긴다
                try (Socket client3 = connect(proxyProperties))
                {
                    assertTrue(isClosedByPeer(client3), "워커가 모두 사용 중이면 연결이 거부되어야 한다");
                }

                // 한 클라이언트가 나가면 워커가 반납되어 새 클라이언트를 받는다
                client1.close();
                assertTrue(canRoundTripWithin(proxyProperties, RELEASE_WAIT_MILLIS), "워커 반납 후에는 새 연결을 받아야 한다");

                // 남아 있던 클라이언트는 계속 정상 동작한다
                assertEquals("still alive", roundTrip(client2, "still alive"));
            }
            finally
            {
                proxyServer.stop();
            }
        }
    }

    @Test
    void createsWorkerThreadsOnlyWhenClientsArrive() throws Exception
    {
        try (ServerSocket originSocket = startEchoOrigin())
        {
            ProxyProperties proxyProperties = newProxyProperties(originSocket, 100);
            TcpProxyServer proxyServer = new TcpProxyServer(proxyProperties);
            proxyServer.start();
            try
            {
                assertEquals(0, countLiveWorkerThreads(), "클라이언트가 없으면 워커 스레드도 없어야 한다");
                try (Socket client1 = connect(proxyProperties); Socket client2 = connect(proxyProperties);
                     Socket client3 = connect(proxyProperties))
                {
                    assertEquals("a", roundTrip(client1, "a"));
                    assertEquals("b", roundTrip(client2, "b"));
                    assertEquals("c", roundTrip(client3, "c"));
                    assertEquals(3, countLiveWorkerThreads());
                }
            }
            finally
            {
                proxyServer.stop();
            }
        }
    }

    @Test
    void rejectsMaxWorkerThreadCountOutOfRange()
    {
        ProxyProperties tooMany = new ProxyProperties();
        tooMany.setMaxWorkerThreadCount(101);
        assertThrows(IllegalArgumentException.class, new TcpProxyServerCreation(tooMany));

        ProxyProperties zero = new ProxyProperties();
        zero.setMaxWorkerThreadCount(0);
        assertThrows(IllegalArgumentException.class, new TcpProxyServerCreation(zero));
    }

    @Test
    void appliesConfiguredWorkerThreadLimit()
    {
        ProxyProperties raisedLimit = new ProxyProperties();
        raisedLimit.setWorkerThreadLimit(150);
        raisedLimit.setMaxWorkerThreadCount(150);
        TcpProxyServer proxyServer = new TcpProxyServer(raisedLimit);
        proxyServer.stop();

        ProxyProperties loweredLimit = new ProxyProperties();
        loweredLimit.setWorkerThreadLimit(10);
        loweredLimit.setMaxWorkerThreadCount(11);
        assertThrows(IllegalArgumentException.class, new TcpProxyServerCreation(loweredLimit));
    }

    @Test
    void rejectsInvalidServerSettings()
    {
        ProxyProperties invalidBossThreadCount = new ProxyProperties();
        invalidBossThreadCount.setBossThreadCount(0);
        assertThrows(IllegalArgumentException.class, new TcpProxyServerCreation(invalidBossThreadCount));

        ProxyProperties invalidWorkerThreadLimit = new ProxyProperties();
        invalidWorkerThreadLimit.setWorkerThreadLimit(0);
        assertThrows(IllegalArgumentException.class, new TcpProxyServerCreation(invalidWorkerThreadLimit));

        ProxyProperties invalidBossThreadPrefix = new ProxyProperties();
        invalidBossThreadPrefix.setBossThreadPrefix(" ");
        assertThrows(IllegalArgumentException.class, new TcpProxyServerCreation(invalidBossThreadPrefix));

        ProxyProperties invalidWorkerThreadPrefix = new ProxyProperties();
        invalidWorkerThreadPrefix.setWorkerThreadPrefix("");
        assertThrows(IllegalArgumentException.class, new TcpProxyServerCreation(invalidWorkerThreadPrefix));

        ProxyProperties invalidShutdownQuietPeriodSeconds = new ProxyProperties();
        invalidShutdownQuietPeriodSeconds.setShutdownQuietPeriodSeconds(-1);
        assertThrows(IllegalArgumentException.class, new TcpProxyServerCreation(invalidShutdownQuietPeriodSeconds));

        ProxyProperties invalidSoBacklog = new ProxyProperties();
        invalidSoBacklog.setSoBacklog(0);
        assertThrows(IllegalArgumentException.class, new TcpProxyServerCreation(invalidSoBacklog));

        // 최대 대기 시간이 지켜보는 시간보다 짧으면 안 된다
        ProxyProperties invalidShutdownTimeout = new ProxyProperties();
        invalidShutdownTimeout.setShutdownQuietPeriodSeconds(6);
        invalidShutdownTimeout.setShutdownTimeoutSeconds(5);
        assertThrows(IllegalArgumentException.class, new TcpProxyServerCreation(invalidShutdownTimeout));
    }

    /**
     * 이름이 "worker-" 로 시작하는 살아 있는 스레드 개수
     */
    private int countLiveWorkerThreads()
    {
        int count = 0;
        Iterator<Thread> iterator = Thread.getAllStackTraces().keySet().iterator();
        while (iterator.hasNext() == true)
        {
            Thread thread = iterator.next();
            if ( (thread.getName().startsWith("worker-") == true) && (thread.isAlive() == true) )
            {
                ++count;
            }
        }
        return count;
    }

    private ServerSocket startEchoOrigin() throws IOException
    {
        ServerSocket originSocket = new ServerSocket(0);
        Thread originThread = new Thread(new EchoOriginServer(originSocket), "echo-origin");
        originThread.setDaemon(true);
        originThread.start();
        return originSocket;
    }

    private ProxyProperties newProxyProperties(ServerSocket originSocket, int maxWorkerThreadCount) throws IOException
    {
        ProxyProperties proxyProperties = new ProxyProperties();
        proxyProperties.setListenPort(findFreePort());
        proxyProperties.setOriginHost("127.0.0.1");
        proxyProperties.setOriginPort(originSocket.getLocalPort());
        proxyProperties.setMaxWorkerThreadCount(maxWorkerThreadCount);
        return proxyProperties;
    }

    private Socket connect(ProxyProperties proxyProperties) throws IOException
    {
        Socket client = new Socket("127.0.0.1", proxyProperties.getListenPort());
        client.setSoTimeout(SOCKET_TIMEOUT_MILLIS);
        return client;
    }

    private String roundTrip(Socket client, String text) throws IOException
    {
        byte[] request = text.getBytes(StandardCharsets.UTF_8);
        OutputStream out = client.getOutputStream();
        out.write(request);
        out.flush();

        byte[] response = new byte[request.length];
        new DataInputStream(client.getInputStream()).readFully(response);
        return new String(response, StandardCharsets.UTF_8);
    }

    /**
     * 상대(프록시)가 연결을 닫았는지 확인한다. 정상 종료(-1)든 reset 이든 닫힌 것으로 본다.
     */
    private boolean isClosedByPeer(Socket client)
    {
        try
        {
            InputStream in = client.getInputStream();
            return in.read() == -1;
        }
        catch (IOException e)
        {
            return true;
        }
    }

    private boolean canRoundTripWithin(ProxyProperties proxyProperties, long waitMillis) throws InterruptedException
    {
        long deadline = System.currentTimeMillis() + waitMillis;
        while (System.currentTimeMillis() < deadline)
        {
            try (Socket client = connect(proxyProperties))
            {
                if ("again".equals(roundTrip(client, "again")) == true)
                {
                    return true;
                }
            }
            catch (IOException e)
            {
                // 아직 반납 전이면 거부된다. 잠시 뒤 다시 시도한다
            }
            Thread.sleep(100);
        }
        return false;
    }

    private int findFreePort() throws IOException
    {
        try (ServerSocket socket = new ServerSocket(0))
        {
            return socket.getLocalPort();
        }
    }
}
