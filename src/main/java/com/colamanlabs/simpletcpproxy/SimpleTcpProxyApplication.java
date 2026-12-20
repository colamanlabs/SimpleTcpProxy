package com.colamanlabs.simpletcpproxy;

import com.colamanlabs.simpletcpproxy.config.ProxyProperties;
import com.colamanlabs.simpletcpproxy.startup.ApplicationHomeRegistrar;
import com.colamanlabs.simpletcpproxy.startup.ConfigFileRegistrar;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(ProxyProperties.class)
public class SimpleTcpProxyApplication
{

    public static void main(String[] args)
    {
        // 설정 파일과 로그의 위치를 정하므로 Spring 시작 전에 순서대로 호출한다
        ApplicationHomeRegistrar.register();
        try
        {
            ConfigFileRegistrar.register();
        }
        catch (IllegalStateException e)
        {
            // 아직 로그 설정을 읽기 전이므로 콘솔에 직접 남기고 끝낸다
            System.err.println(e.getMessage());
            System.exit(1);
        }

        SpringApplication.run(SimpleTcpProxyApplication.class, args);
    }

}
