package com.resumeanalyser.resume;

import com.resumeanalyser.account.User;
import com.resumeanalyser.account.UserRepository;
import com.resumeanalyser.client.UnreadableResumeException;
import com.resumeanalyser.common.GlobalExceptionHandler;
import com.resumeanalyser.resume.mapper.ParsedProfileMapper;
import com.resumeanalyser.resume.mapper.ResumeMapper;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.util.LinkedMultiValueMap;

import java.security.Principal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * The 5 MB upload limit (FR-1.1, FR-1.3) through a real server with the real
 * application.yml: the servlet container enforces its own limit before any of our
 * code runs, and MockMvc skips it.
 */
@SpringBootTest(classes = ResumeUploadLimitTest.WebOnly.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ResumeUploadLimitTest {

    private static final int MB = 1024 * 1024;

    /** Only the web layer: no database, no security filters, a fixed signed-in user. */
    @Configuration
    @EnableAutoConfiguration(exclude = {
            DataSourceAutoConfiguration.class, HibernateJpaAutoConfiguration.class,
            JpaRepositoriesAutoConfiguration.class, FlywayAutoConfiguration.class,
            SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class,
            UserDetailsServiceAutoConfiguration.class})
    @Import({ResumeController.class, ResumeExceptionHandler.class, GlobalExceptionHandler.class})
    static class WebOnly {
        @Bean
        Filter signedInUser() {
            return (request, response, chain) -> chain.doFilter(
                    new HttpServletRequestWrapper((HttpServletRequest) request) {
                        @Override
                        public Principal getUserPrincipal() {
                            return new TestingAuthenticationToken("asha@example.com", null);
                        }
                    }, response);
        }
    }

    @MockBean
    private ResumeService resumeService;
    @MockBean
    private UserRepository userRepository;
    @MockBean
    private ResumeMapper resumeMapper;
    @MockBean
    private ParsedProfileMapper parsedProfileMapper;
    @Autowired
    private TestRestTemplate rest;

    @BeforeEach
    void signIn() {
        when(userRepository.findByEmail(any())).thenReturn(Optional.of(new User()));
    }

    @Test
    void aFileOfExactlyFiveMegabytesIsAccepted() {
        assertThat(upload(5 * MB).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void aLargerFileGetsAClearError() {
        for (int size : new int[]{5 * MB + 1, 9 * MB}) {
            ResponseEntity<String> response = upload(size);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(response.getBody()).contains("maximum size is 5 MB");
        }
    }

    /** The ML service's reason reaches the user, as a problem with the file (422) and not with us (502). */
    @Test
    void anUnreadableFileGetsTheReason() {
        when(resumeService.upload(any(), any())).thenThrow(
                new UnreadableResumeException("This file can't be opened.", null));

        ResponseEntity<String> response = upload(MB);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody()).contains("This file can't be opened.");
    }

    private ResponseEntity<String> upload(int size) {
        var form = new LinkedMultiValueMap<String, Object>();
        form.add("file", new ByteArrayResource(new byte[size]) {
            @Override
            public String getFilename() {
                return "resume.pdf";
            }
        });
        return rest.postForEntity("/resumes", form, String.class);
    }
}
