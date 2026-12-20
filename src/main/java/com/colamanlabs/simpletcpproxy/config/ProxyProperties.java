package com.colamanlabs.simpletcpproxy.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * conf/application.properties 의 proxy.* 설정
 */
@ConfigurationProperties(prefix = "proxy")
public class ProxyProperties
{
    /**
     * 클라이언트 연결을 받을 포트
     */
    private int listenPort = 9000;

    /**
     * 요청을 전달할 origin 서버 호스트
     */
    private String originHost = "127.0.0.1";

    /**
     * 요청을 전달할 origin 서버 포트
     */
    private int originPort = 8080;

    /**
     * 최대 worker 스레드 개수 (1 ~ workerThreadLimit).
     * 워커 스레드는 클라이언트가 배정될 때 하나씩 생기며 이 값까지 늘어난다.
     * 워커 1개는 클라이언트 1명만 맡으므로 이 값이 동시 접속 상한이다.
     */
    private int maxWorkerThreadCount = 100;

    /**
     * origin 서버 연결 타임아웃 (밀리초)
     */
    private int connectTimeoutMillis = 5000;

    /**
     * origin 응답 읽기 1회의 최대 대기 시간 (밀리초).
     * 워커 스레드는 이 시간만큼 origin 응답을 기다린 뒤, 클라이언트 요청 처리로 넘어갔다가 다시 돌아온다.
     */
    private int originReadTimeoutMillis = 10;

    /**
     * 연결 수락(accept) 전용 boss 스레드 개수 (1 이상).
     * 서버 채널이 하나뿐이고 채널은 이벤트 루프 하나에 고정되므로, 늘려도 accept 는 한 스레드만 한다.
     */
    private int bossThreadCount = 1;

    /**
     * maxWorkerThreadCount 로 설정할 수 있는 값의 상한 (1 이상).
     * 실제 워커 개수가 아니라, 실수로 너무 큰 값을 설정하는 것을 막는 안전장치다.
     */
    private int workerThreadLimit = 100;

    /**
     * boss 스레드 이름 접두어 (예: boss-0001)
     */
    private String bossThreadPrefix = "boss";

    /**
     * worker 스레드 이름 접두어 (예: worker-0001)
     */
    private String workerThreadPrefix = "worker";

    /**
     * 종료 시 새 작업이 없는지 지켜보는 시간 (초, 0 이상).
     * 연결은 종료와 함께 닫으므로 기다릴 필요가 없다. (Netty 기본값은 2초)
     */
    private long shutdownQuietPeriodSeconds = 0;

    /**
     * 종료를 기다리는 최대 시간 (초, shutdownQuietPeriodSeconds 이상)
     */
    private long shutdownTimeoutSeconds = 5;

    /**
     * 수락 대기열 크기 (1 이상)
     */
    private int soBacklog = 1024;

    public int getListenPort()
    {
        return listenPort;
    }

    public void setListenPort(int listenPort)
    {
        this.listenPort = listenPort;
    }

    public String getOriginHost()
    {
        return originHost;
    }

    public void setOriginHost(String originHost)
    {
        this.originHost = originHost;
    }

    public int getOriginPort()
    {
        return originPort;
    }

    public void setOriginPort(int originPort)
    {
        this.originPort = originPort;
    }

    public int getMaxWorkerThreadCount()
    {
        return maxWorkerThreadCount;
    }

    public void setMaxWorkerThreadCount(int maxWorkerThreadCount)
    {
        this.maxWorkerThreadCount = maxWorkerThreadCount;
    }

    public int getConnectTimeoutMillis()
    {
        return connectTimeoutMillis;
    }

    public void setConnectTimeoutMillis(int connectTimeoutMillis)
    {
        this.connectTimeoutMillis = connectTimeoutMillis;
    }

    public int getOriginReadTimeoutMillis()
    {
        return originReadTimeoutMillis;
    }

    public void setOriginReadTimeoutMillis(int originReadTimeoutMillis)
    {
        this.originReadTimeoutMillis = originReadTimeoutMillis;
    }

    public int getBossThreadCount()
    {
        return bossThreadCount;
    }

    public void setBossThreadCount(int bossThreadCount)
    {
        this.bossThreadCount = bossThreadCount;
    }

    public int getWorkerThreadLimit()
    {
        return workerThreadLimit;
    }

    public void setWorkerThreadLimit(int workerThreadLimit)
    {
        this.workerThreadLimit = workerThreadLimit;
    }

    public String getBossThreadPrefix()
    {
        return bossThreadPrefix;
    }

    public void setBossThreadPrefix(String bossThreadPrefix)
    {
        this.bossThreadPrefix = bossThreadPrefix;
    }

    public String getWorkerThreadPrefix()
    {
        return workerThreadPrefix;
    }

    public void setWorkerThreadPrefix(String workerThreadPrefix)
    {
        this.workerThreadPrefix = workerThreadPrefix;
    }

    public long getShutdownQuietPeriodSeconds()
    {
        return shutdownQuietPeriodSeconds;
    }

    public void setShutdownQuietPeriodSeconds(long shutdownQuietPeriodSeconds)
    {
        this.shutdownQuietPeriodSeconds = shutdownQuietPeriodSeconds;
    }

    public long getShutdownTimeoutSeconds()
    {
        return shutdownTimeoutSeconds;
    }

    public void setShutdownTimeoutSeconds(long shutdownTimeoutSeconds)
    {
        this.shutdownTimeoutSeconds = shutdownTimeoutSeconds;
    }

    public int getSoBacklog()
    {
        return soBacklog;
    }

    public void setSoBacklog(int soBacklog)
    {
        this.soBacklog = soBacklog;
    }
}
