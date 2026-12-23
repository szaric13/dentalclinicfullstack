package com.dentalclinic.shared;

import com.dentalclinic.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = {"springdoc.api-docs.enabled=true", "springdoc.swagger-ui.enabled=true"})
class ApiDocumentationTest extends IntegrationTest {

    @Test
    void describesEndpointsAndWhichOfThemNeedAToken() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/patient/appointments'].post.security[0].bearer").exists())
                // The signed-in user comes from the token and is not something a client can send.
                .andExpect(jsonPath("$.paths['/api/patient/appointments'].post.parameters").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/public/doctors'].get.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/reviews/doctors/{doctorId}'].get.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/reviews/doctors/{doctorId}'].post.security[0].bearer").exists());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
