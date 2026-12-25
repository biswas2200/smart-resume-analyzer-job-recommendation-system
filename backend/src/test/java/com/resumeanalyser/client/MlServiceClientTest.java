package com.resumeanalyser.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

/** How the ML service's refusals of a resume file reach the rest of the backend. */
class MlServiceClientTest {

    private MockRestServiceServer mlService;
    private MlServiceClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ml");
        mlService = MockRestServiceServer.bindTo(builder).build();
        client = new MlServiceClient(builder.build());
    }

    @Test
    void anUnreadableFileKeepsTheMlServicesReason() {
        MlServiceException e = analyseAnswering(HttpStatus.UNPROCESSABLE_ENTITY,
                "{\"detail\":\"This file can't be opened.\"}");

        assertThat(e).isInstanceOf(UnreadableResumeException.class).hasMessage("This file can't be opened.");
    }

    /** FastAPI also answers 422, with a list, when our own request is malformed: not the user's file. */
    @Test
    void aMalformedRequestIsNotBlamedOnTheFile() {
        MlServiceException e = analyseAnswering(HttpStatus.UNPROCESSABLE_ENTITY,
                "{\"detail\":[{\"loc\":[\"query\",\"top_n\"],\"msg\":\"bad\"}]}");

        assertThat(e).isNotInstanceOf(UnreadableResumeException.class);
        assertThat(e.getMessage()).contains("rejected the request");
    }

    @Test
    void anUnsupportedFormatIsStillReportedAsOne() {
        MlServiceException e = analyseAnswering(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "{\"detail\":\"no extractor\"}");

        assertThat(e.isUnsupportedFileType()).isTrue();
    }

    private MlServiceException analyseAnswering(HttpStatus status, String body) {
        mlService.expect(requestTo("http://ml/analyze-file?top_n=5"))
                .andRespond(withStatus(status).contentType(MediaType.APPLICATION_JSON).body(body));
        return catchThrowableOfType(() -> client.analyzeFile(new byte[]{1}, "resume.pdf", 5), MlServiceException.class);
    }
}
