package com.quitstake.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quitstake.support.DbCleaner;

@SpringBootTest
@AutoConfigureMockMvc
class ChallengeApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;
    @Autowired JdbcTemplate jdbc;

    final String today = LocalDate.now(ZoneId.of("Asia/Seoul")).toString();

    @BeforeEach
    void clean() { DbCleaner.clean(jdbc); }

    JsonNode create() throws Exception {
        String body = """
                {"nickname":"영준","buddyName":"민수","durationDays":14,"stakeAmount":10000,
                 "penaltyTarget":"민수에게 송금","verificationMethod":"BUDDY"}""";
        String res = mvc.perform(post("/api/v1/challenges").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stage").value("SEED"))
                .andReturn().getResponse().getContentAsString();
        return om.readTree(res);
    }

    @Test
    void 생성_기록_판정_흐름() throws Exception {
        JsonNode c = create();
        String owner = c.get("ownerToken").asText(), buddy = c.get("buddyToken").asText();

        mvc.perform(post("/api/v1/challenges/" + owner + "/checkins").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"date\":\"" + today + "\",\"smoked\":false}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pendingVerdicts").value(1));

        mvc.perform(post("/api/v1/buddy/" + buddy + "/verdicts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"date\":\"" + today + "\",\"clean\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.growthPoints").value(1))
                .andExpect(jsonPath("$.stage").value("SPROUT"))
                .andExpect(jsonPath("$.ownerToken").doesNotExist()); // 심판에게 본인 토큰을 주지 않는다
    }

    @Test
    void 같은날_중복기록은_409_DUPLICATE() throws Exception {
        String owner = create().get("ownerToken").asText();
        String body = "{\"date\":\"" + today + "\",\"smoked\":false}";
        mvc.perform(post("/api/v1/challenges/" + owner + "/checkins").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/challenges/" + owner + "/checkins").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE"));
    }

    @Test
    void 정산전_재시작은_409_RULE_VIOLATION() throws Exception {
        String owner = create().get("ownerToken").asText();
        mvc.perform(post("/api/v1/challenges/" + owner + "/checkins").contentType(MediaType.APPLICATION_JSON)
                .content("{\"date\":\"" + today + "\",\"smoked\":true}")).andExpect(status().isCreated());
        mvc.perform(post("/api/v1/challenges/" + owner + "/restart"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RULE_VIOLATION"));
    }

    @Test
    void 입력오류는_400_없는토큰은_404() throws Exception {
        mvc.perform(post("/api/v1/challenges").contentType(MediaType.APPLICATION_JSON).content("{\"nickname\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mvc.perform(get("/api/v1/challenges/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void 지표API는_키가_필요하다() throws Exception {
        String owner = create().get("ownerToken").asText();
        mvc.perform(post("/api/v1/challenges/" + owner + "/premium-interest")).andExpect(status().isAccepted());
        mvc.perform(get("/api/v1/admin/metrics")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mvc.perform(get("/api/v1/admin/metrics").header("X-Admin-Key", "test-admin-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.challengesCreated").value(1))
                .andExpect(jsonPath("$.premiumInterested").value(1));
    }
}
