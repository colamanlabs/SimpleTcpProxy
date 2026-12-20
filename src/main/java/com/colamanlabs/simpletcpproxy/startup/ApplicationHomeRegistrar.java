package com.colamanlabs.simpletcpproxy.startup;

import com.colamanlabs.simpletcpproxy.SimpleTcpProxyApplication;
import org.springframework.boot.system.ApplicationHome;

import java.io.File;

/**
 * 실행 중인 jar 가 있는 디렉토리를 시스템 프로퍼티 app.home 으로 등록한다.
 * <p>
 * 설정 파일(${app.home}/conf)과 로그(${app.home}/logs)의 위치를 jar 기준으로 정하기 위해서다.
 * "./conf", "./logs" 로만 지정하면 jar 위치가 아니라 명령을 실행한 디렉토리가 기준이 된다.
 */
public class ApplicationHomeRegistrar
{
    /**
     * jar 가 있는 디렉토리를 담는 시스템 프로퍼티 키
     */
    public static final String APP_HOME_KEY = "app.home";

    private ApplicationHomeRegistrar()
    {
    }

    /**
     * 설정 파일과 로그 설정은 Spring 시작 초기에 읽히므로 SpringApplication.run() 보다 먼저 호출해야 한다.
     */
    public static void register()
    {
        // -Dapp.home=... 으로 직접 지정했으면 그 값을 따른다
        if (System.getProperty(APP_HOME_KEY) != null)
        {
            return;
        }

        File source = new ApplicationHome(SimpleTcpProxyApplication.class).getSource();

        // IDE 처럼 jar 없이 실행하면 현재 디렉토리를 기준으로 한다
        File appHome = new File(System.getProperty("user.dir"));
        if ( (source != null) && (source.isFile() == true) )
        {
            appHome = source.getParentFile();
        }

        System.setProperty(APP_HOME_KEY, appHome.getAbsolutePath());
    }
}
