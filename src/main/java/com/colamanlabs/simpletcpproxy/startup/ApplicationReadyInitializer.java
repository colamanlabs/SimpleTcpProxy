package com.colamanlabs.simpletcpproxy.startup;

import com.colamanlabs.simpletcpproxy.proxy.TcpProxyServer;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 애플리케이션이 완전히 준비된 뒤(ApplicationReadyEvent) 실행할 초기화를 한곳에 모아 순서대로 실행한다.
 * 모든 빈 초기화와 ApplicationRunner·CommandLineRunner 실행이 끝난 다음에 호출된다.
 * <p>
 * 초기화 중 예외가 나면 SpringApplication 으로 전파되어 컨텍스트가 닫히고 애플리케이션이 종료된다.
 */
@Component
public class ApplicationReadyInitializer
{
    private final TcpProxyServer tcpProxyServer;

    public ApplicationReadyInitializer(TcpProxyServer tcpProxyServer)
    {
        this.tcpProxyServer = tcpProxyServer;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady()
    {
        // 서버 외의 초기화는 이 위에 추가한다.
        // 포트를 열면 바로 클라이언트 요청이 들어오므로, 서버 시작은 항상 마지막에 둔다.
        tcpProxyServer.start();
    }
}
