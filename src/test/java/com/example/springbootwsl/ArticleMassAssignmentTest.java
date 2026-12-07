package com.example.springbootwsl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.example.springbootwsl.entity.Article;
import com.example.springbootwsl.repository.ArticleRepository;

@SpringBootTest
@org.springframework.context.annotation.Import(ArticleMassAssignmentTest.FixedClockConfig.class)
@AutoConfigureMockMvc
class ArticleMassAssignmentTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ArticleRepository articleRepository;

    @BeforeEach
    void setUp() {
        articleRepository.deleteAll();
    }

    @TestConfiguration
    static class FixedClockConfig {
        @Primary
        @Bean
        public Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-12-07T10:00:00Z"), ZoneId.of("UTC"));
        }
    }

    @Test
    void create_ignores_attributes_that_are_not_fillable() throws Exception {
        mockMvc.perform(post("/articles")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("title", "マスアサインメント")
                .param("body", "本文")
                .param("id", "9999")
                .param("createdAt", "2000-01-01T00:00"))
            .andExpect(status().isFound());

        Article saved = articleRepository.findAll().get(0);
        assertThat(saved.getId()).isNotEqualTo(9999L);
        assertThat(saved.getCreatedAt()).isNotEqualTo(LocalDateTime.of(2000, 1, 1, 0, 0));
        assertThat(saved.getTitle()).isEqualTo("マスアサインメント");
}
    @Test
    void request_with_a_not_fillable_key_does_not_store_it() throws Exception {
        mockMvc.perform(post("/articles")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("title", "外部キー付き")
                .param("body", "本文")
                .param("id", "9999"))
            .andExpect(status().isFound());

        Article saved = articleRepository.findAll().get(0);
        assertThat(saved.getId()).isNotEqualTo(9999L);
    }

    @Test
    void datetime_local_format_is_accepted_by_the_form() throws Exception {
        mockMvc.perform(post("/articles")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("title", "datetime-local形式")
                .param("body", "2026-12-06T09:22 の形式で送る")
                .param("publishedAt", "2026-12-06T09:22"))
            .andExpect(status().isFound());

        Article saved = articleRepository.findAll().get(0);
        assertThat(saved.getPublishedAt()).isEqualTo(LocalDateTime.of(2026, 12, 6, 9, 22));
    }

    @Test
    void editing_preserves_published_at_when_not_sent() throws Exception {
        Article article = new Article();
        article.setTitle("元のタイトル");
        article.setBody("本文");
        article.setPublishedAt(LocalDateTime.of(2026, 12, 6, 10, 0));
        article.setCreatedAt(LocalDateTime.of(2026, 12, 6, 9, 0));
        article.setUpdatedAt(LocalDateTime.of(2026, 12, 6, 9, 0));
        articleRepository.save(article);

        mockMvc.perform(put("/articles/" + article.getId())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("title", "更新後タイトル")
                .param("body", "更新後本文"))
            .andExpect(status().isFound());

        Article updated = articleRepository.findById(article.getId()).orElseThrow();
        assertThat(updated.getTitle()).isEqualTo("更新後タイトル");
        assertThat(updated.getPublishedAt()).isEqualTo(LocalDateTime.of(2026, 12, 6, 10, 0));
    }

    @Test
    void edit_form_shows_saved_datetime_in_datetime_local_format() throws Exception {
        Article article = new Article();
        article.setTitle("編集確認");
        article.setBody("本文");
        article.setPublishedAt(LocalDateTime.of(2026, 12, 6, 9, 22));
        article.setCreatedAt(LocalDateTime.of(2026, 12, 6, 9, 0));
        article.setUpdatedAt(LocalDateTime.of(2026, 12, 6, 9, 0));
        articleRepository.save(article);

        mockMvc.perform(get("/articles/" + article.getId() + "/edit"))
            .andExpect(status().isOk())
            .andExpect(view().name("articles/edit"))
            .andExpect(result -> {
                String html = result.getResponse().getContentAsString();
                assertThat(html).contains("2026-12-06T09:22");
            });
    }
}
