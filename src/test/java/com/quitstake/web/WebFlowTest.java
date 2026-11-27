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
    void 잘못된_입력은_폼으로_돌아온다() throws Exception {
        mvc.perform(post("/challenges").param("nickname", "").param("buddyName", "x")
                        .param("durationDays", "3").param("stakeAmount", "10000")
                        .param("penaltyTarget", "x").param("verificationMethod", "BUDDY"))
                .andExpect(status().isOk());
    }
}
