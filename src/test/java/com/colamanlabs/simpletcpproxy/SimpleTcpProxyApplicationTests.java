package com.colamanlabs.simpletcpproxy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// main() 을 거치지 않으므로 설정 파일 위치를 직접 지정한다
// 고정 포트 충돌을 피하려고 임의 포트(0)로 띄우고, 로그는 target/logs 에 남긴다
@SpringBootTest(properties = {"spring.config.location=file:conf/application.properties", "proxy.listen-port=0", "app.home=target"})
class SimpleTcpProxyApplicationTests
{

    @Test
    void contextLoads()
    {
    }

}
