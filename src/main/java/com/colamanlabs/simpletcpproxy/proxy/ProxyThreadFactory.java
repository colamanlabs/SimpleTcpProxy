package com.colamanlabs.simpletcpproxy.proxy;

import io.netty.util.concurrent.FastThreadLocalThread;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 프록시 스레드에 "접두어-번호" 형태(예: worker-0001)의 이름을 붙인다.
 * 로그의 스레드 이름만 보고 어느 워커가 처리했는지 추적하기 위해서다.
 * <p>
 * Netty 이벤트 루프는 첫 작업이 들어올 때 스레드를 만들므로, 번호는 실제로 스레드가 생긴 순서다.
 */
public class ProxyThreadFactory implements ThreadFactory
{
    /**
     * 스레드 이름 형식 (접두어-4자리 번호)
     */
    private static final String THREAD_NAME_FORMAT = "%s-%04d";

    private final String prefix;

    /**
     * 다음 스레드 번호 (여러 스레드가 동시에 만들 수 있으므로 AtomicInteger 를 쓴다)
     */
    private final AtomicInteger nextNumber = new AtomicInteger(1);

    public ProxyThreadFactory(String prefix)
    {
        this.prefix = prefix;
    }

    @Override
    public Thread newThread(Runnable runnable)
    {
        String name = String.format(THREAD_NAME_FORMAT, prefix, nextNumber.getAndIncrement());
        // Netty 이벤트 루프 성능을 위해 Netty 기본 스레드 팩토리와 같은 FastThreadLocalThread 를 쓴다
        Thread thread = new FastThreadLocalThread(runnable, name);
        thread.setDaemon(false);
        return thread;
    }
}
