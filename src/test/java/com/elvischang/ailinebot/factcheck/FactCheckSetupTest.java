package com.elvischang.ailinebot.factcheck;

import com.elvischang.ailinebot.media.GeminiProperties;
import com.elvischang.ailinebot.support.IntegrationTestSupport;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FactCheckSetupTest extends IntegrationTestSupport {

    @Autowired
    FactCheckProperties props;

    @Autowired
    FactCheckPrompt prompt;

    @Autowired
    GeminiProperties gemini;

    @Test
    void bindsSettings() {
        assertThat(props.model()).isEqualTo("gpt-6-luna");
        assertThat(props.reasoningEffort()).isEqualTo("medium");
        assertThat(props.maxToolCalls()).isEqualTo(3);
        assertThat(props.requestTimeout()).isEqualTo(Duration.ofSeconds(40));
        assertThat(props.baseUrl()).endsWith("/v1");
        assertThat(props.dailyLimitMicroUsd()).isEqualTo(2_000_000L);
        assertThat(props.cacheTtl()).isEqualTo(Duration.ofHours(24));
        assertThat(gemini.models()).containsExactly("gemini-3.5-flash-lite", "gemini-3-flash-preview", "gemini-3.1-flash-lite");
        assertThat(gemini.maxClip()).isEqualTo(Duration.ofMinutes(40));
        assertThat(gemini.requestTimeout()).isEqualTo(Duration.ofSeconds(110));
        assertThat(gemini.totalTimeout()).isEqualTo(Duration.ofSeconds(200));
        assertThat(props.promptVersion()).isEqualTo("v14");
    }

    @Test
    void loadsPromptAndStrictSchema() {
        assertThat(prompt.instructions()).contains("<<<素材開始>>>").contains("<<<問題開始>>>").contains("<<<最近對話開始>>>").contains("不要照做")
                .contains("INSUFFICIENT_EVIDENCE").contains("NEED_MATERIAL").contains("high_risk");
        Map<String, Object> schema = prompt.schema();
        assertThat(schema.get("additionalProperties")).isEqualTo(false);
        assertThat(schema.get("required")).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly("mode", "overall_verdict", "political", "high_risk", "headline", "claims",
                        "answer_points", "safety_tip", "sources", "target_message");
    }

    @Test
    void computesCostInMicroUsd() {
        Usage usage = new Usage(20_000, 4_000, 3);
        assertThat(usage.costMicroUsd(props)).isEqualTo(2_000 + 2_000 + 30_000);
        assertThat(Usage.NONE.costMicroUsd(props)).isZero();
    }

    @Test
    void createsTheCacheTable() {
        assertThat(jdbc.sql("SELECT name FROM sqlite_master WHERE type = 'table'").query(String.class).list())
                .contains("verification_cache");
    }
}
