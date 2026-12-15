package com.hospital.backend.member;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** 회원·예약 API 테스트 공통 설정. 지금 = 2026-11-27(금) 10:00 KST, 모든 계정 비밀번호 = PASSWORD. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:member_reservation;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.sql.init.schema-locations=classpath:member-reservation/schema.sql"
})
@Sql("/member-reservation/fixture.sql")
public abstract class ApiTestBase {
    protected static final String PASSWORD = "pass1234";
    private static final String HASH = new BCryptPasswordEncoder().encode(PASSWORD);

    @Autowired WebApplicationContext context;
    @Autowired protected JdbcClient jdbc;
    protected MockMvc mvc;

    @TestConfiguration
    static class FixedClock {
        @Bean
        @Primary
        Clock testClock() {
            var zone = ZoneId.of("Asia/Seoul");
            return Clock.fixed(LocalDateTime.of(2026, 11, 27, 10, 0).atZone(zone).toInstant(), zone);
        }
    }

    @BeforeEach
    void setUpBase() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        jdbc.sql("UPDATE patient SET password_hash = ?").param(HASH).update();
        jdbc.sql("UPDATE staff SET password_hash = ?").param(HASH).update();
    }
}
