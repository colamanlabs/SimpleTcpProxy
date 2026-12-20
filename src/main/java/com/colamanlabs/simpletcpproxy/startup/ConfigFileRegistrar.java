package com.colamanlabs.simpletcpproxy.startup;

import java.io.File;

/**
 * 설정 파일 위치를 ${app.home}/conf/application.properties 로 고정한다.
 * <p>
 * 설정 파일을 jar 밖에 두어, 다시 빌드하지 않고 설정을 바꿀 수 있게 하기 위해서다.
 * 파일이 없으면 기본값으로 동작하지 않고 기동을 중단한다.
 */
public class ConfigFileRegistrar
{
    /**
     * 설정 파일을 두는 디렉토리 이름
     */
    private static final String CONFIG_DIRECTORY_NAME = "conf";

    /**
     * 설정 파일 이름
     */
    private static final String CONFIG_FILE_NAME = "application.properties";

    /**
     * Spring Boot 가 설정 파일 위치를 읽는 시스템 프로퍼티 키
     */
    private static final String CONFIG_LOCATION_KEY = "spring.config.location";

    private ConfigFileRegistrar()
    {
    }

    /**
     * app.home 을 사용하므로 ApplicationHomeRegistrar.register() 다음에 호출해야 한다.
     *
     * @throws IllegalStateException 설정 파일이 없을 때
     */
    public static void register()
    {
        File appHome = new File(System.getProperty(ApplicationHomeRegistrar.APP_HOME_KEY));
        File configDirectory = new File(appHome, CONFIG_DIRECTORY_NAME);
        File configFile = new File(configDirectory, CONFIG_FILE_NAME);

        if (configFile.isFile() == false)
        {
            throw new IllegalStateException("설정 파일이 없어 시작할 수 없습니다: " + configFile.getAbsolutePath());
        }

        System.setProperty(CONFIG_LOCATION_KEY, "file:" + configFile.getAbsolutePath());
    }
}
