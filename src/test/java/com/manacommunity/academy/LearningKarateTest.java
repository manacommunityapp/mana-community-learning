package com.manacommunity.academy;

import com.intuit.karate.junit5.Karate;
import com.manacommunity.common.model.Community;
import com.manacommunity.common.security.JwtTokenProvider;
import com.manacommunity.common.user.model.AppUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class LearningKarateTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Karate.Test
    Karate learningApi() {
        AppUser resident = AppUser.builder()
                .id(101L).email("res@learn.test").fullName("Academy Resident").role("MEMBER")
                .community(Community.builder().id(1L).name("Academy Society").build()).build();
        AppUser admin = AppUser.builder()
                .id(102L).email("adm@learn.test").fullName("Academy Admin").role("ADMIN")
                .community(Community.builder().id(1L).name("Academy Society").build()).build();

        System.setProperty("karate.baseUrl", "http://localhost:" + port);
        System.setProperty("karate.residentToken", jwtTokenProvider.generateToken(resident));
        System.setProperty("karate.adminToken", jwtTokenProvider.generateToken(admin));
        return Karate.run("classpath:karate/learning.feature");
    }
}
