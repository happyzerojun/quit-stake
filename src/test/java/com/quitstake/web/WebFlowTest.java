package com.quitstake.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import com.quitstake.challenge.ChallengeRepository;

@SpringBootTest
@AutoConfigureMockMvc
class WebFlowTest {

    @Autowired MockMvc mvc;
    @Autowired ChallengeRepository challenges;

    @Test
    void 만들고_본인화면과_심판화면이_열린다() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        String location = mvc.perform(post("/challenges").param("nickname", "영준").param("buddyName", "민수")
                        .param("durationDays", "14").param("stakeAmount", "10000")
                        .param("penaltyTarget", "민수에게 송금").param("verificationMethod", "BUDDY"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();
        var c = challenges.findByOwnerToken(location.substring("/c/".length())).orElseThrow();
        mvc.perform(get("/c/" + c.getOwnerToken())).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("씨앗")));
        mvc.perform(get("/b/" + c.getBuddyToken())).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("심판")));
        mvc.perform(get("/c/wrong")).andExpect(status().isNotFound());
    }

    @Test
    void 화분은_SVG로_그려지고_돈의_흐름이_보인다() throws Exception {
        String location = mvc.perform(post("/challenges").param("nickname", "영준").param("buddyName", "민수")
                        .param("durationDays", "14").param("stakeAmount", "10000")
                        .param("penaltyTarget", "민수에게 송금").param("verificationMethod", "BUDDY"))
                .andReturn().getResponse().getRedirectedUrl();
        mvc.perform(get(location)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<svg viewBox")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("0원 보관")));
        mvc.perform(post(location + "/premium")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("결제는 받지 않았")));
    }

    @Test
    void 지표화면은_키가_맞아야_열린다() throws Exception {
        mvc.perform(post("/admin/metrics").param("key", "wrong")).andExpect(status().isUnauthorized());
        mvc.perform(post("/admin/metrics").param("key", "test-admin-key")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("14일 완주율")));
    }

    @Test
    void 잘못된_입력은_폼으로_돌아온다() throws Exception {
        mvc.perform(post("/challenges").param("nickname", "").param("buddyName", "x")
                        .param("durationDays", "3").param("stakeAmount", "10000")
                        .param("penaltyTarget", "x").param("verificationMethod", "BUDDY"))
                .andExpect(status().isOk());
    }
}
