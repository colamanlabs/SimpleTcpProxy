package com.colamanlabs.simpletcpproxy.proxy;

import com.colamanlabs.simpletcpproxy.config.ProxyProperties;
import org.junit.jupiter.api.function.Executable;

/**
 * assertThrows 에 넘길 "TcpProxyServer 생성" 동작.
 * (JUnit API 가 Executable 을 요구하므로 람다 대신 이름 있는 클래스로 구현한다)
 */
public class TcpProxyServerCreation implements Executable
{
    private final ProxyProperties proxyProperties;

    public TcpProxyServerCreation(ProxyProperties proxyProperties)
    {
        this.proxyProperties = proxyProperties;
    }

    @Override
    public void execute()
    {
        new TcpProxyServer(proxyProperties);
    }
}
