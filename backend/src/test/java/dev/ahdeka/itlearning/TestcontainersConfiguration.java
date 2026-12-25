package dev.ahdeka.itlearning;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

// 테스트용 PostgreSQL을 Docker로 띄운다. 로컬 개발 DB는 건드리지 않는다
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    // @ServiceConnection: 접속 정보(url, username, password)를 이 컨테이너로 자동 연결
    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        // docker-compose와 같은 버전
        return new PostgreSQLContainer("postgres:16");
    }
}
