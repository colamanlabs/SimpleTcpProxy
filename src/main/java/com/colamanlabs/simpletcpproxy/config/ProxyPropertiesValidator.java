package com.colamanlabs.simpletcpproxy.config;

/**
 * 프록시 설정값(proxy.*) 검사 유틸리티
 */
public final class ProxyPropertiesValidator
{
    private ProxyPropertiesValidator()
    {
    }

    /**
     * 설정값이 허용 범위 안인지 검사한다.
     * 잘못된 값이 있으면 어떤 설정이 잘못됐는지 담은 IllegalArgumentException 을 던진다.
     */
    public static void validate(ProxyProperties properties)
    {
        if (properties.getBossThreadCount() < 1)
        {
            throw new IllegalArgumentException("proxy.boss-thread-count 는 1 이상이어야 합니다: "
                    + properties.getBossThreadCount());
        }

        if (properties.getWorkerThreadLimit() < 1)
        {
            throw new IllegalArgumentException("proxy.worker-thread-limit 는 1 이상이어야 합니다: "
                    + properties.getWorkerThreadLimit());
        }

        if ( (properties.getMaxWorkerThreadCount() < 1)
                || (properties.getMaxWorkerThreadCount() > properties.getWorkerThreadLimit()) )
        {
            throw new IllegalArgumentException("proxy.max-worker-thread-count 는 1 ~ " + properties.getWorkerThreadLimit()
                    + "(proxy.worker-thread-limit) 이어야 합니다: " + properties.getMaxWorkerThreadCount());
        }

        if (properties.getBossThreadPrefix().isBlank() == true)
        {
            throw new IllegalArgumentException("proxy.boss-thread-prefix 는 비워 둘 수 없습니다");
        }

        if (properties.getWorkerThreadPrefix().isBlank() == true)
        {
            throw new IllegalArgumentException("proxy.worker-thread-prefix 는 비워 둘 수 없습니다");
        }

        if (properties.getShutdownQuietPeriodSeconds() < 0)
        {
            throw new IllegalArgumentException("proxy.shutdown-quiet-period-seconds 는 0 이상이어야 합니다: "
                    + properties.getShutdownQuietPeriodSeconds());
        }

        if (properties.getShutdownTimeoutSeconds() < properties.getShutdownQuietPeriodSeconds())
        {
            throw new IllegalArgumentException("proxy.shutdown-timeout-seconds 는 proxy.shutdown-quiet-period-seconds("
                    + properties.getShutdownQuietPeriodSeconds() + ") 이상이어야 합니다: "
                    + properties.getShutdownTimeoutSeconds());
        }

        if (properties.getSoBacklog() < 1)
        {
            throw new IllegalArgumentException("proxy.so-backlog 는 1 이상이어야 합니다: " + properties.getSoBacklog());
        }
    }
}
