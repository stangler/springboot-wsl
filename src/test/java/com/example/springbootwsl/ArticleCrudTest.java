package com.example.springbootwsl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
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
@AutoConfigureMockMvc

class ArticleCrudTest {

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
    void creating_an_article_stores_it_and_shows_it_in_the_published_list() throws Exception {
        mockMvc.perform(post("/articles")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("title", "Eloquent基礎")
                .param("body", "マスアサインメントで保存する")
                .param("publishedAt", "2026-12-07T08:00"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrlPattern("/articles/*"))
            .andExpect(flash().attribute("status", "記事を保存しました"));

        assertThat(articleRepository.findAll()).hasSize(1);
        Article saved = articleRepository.findAll().get(0);
        assertThat(saved.getTitle()).isEqualTo("Eloquent基礎");
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();

        mockMvc.perform(get("/articles"))
            .andExpect(status().isOk())
            .andExpect(view().name("articles/index"))
            .andExpect(result -> {
                String html = result.getResponse().getContentAsString();
                assertThat(html).contains("Eloquent基礎");
            });
    }

    @Test
    void updating_an_article_reflects_the_change_in_the_list() throws Exception {
        Article article = new Article();
        article.setTitle("古いタイトル");
        article.setBody("本文");
        article.setPublishedAt(LocalDateTime.of(2026, 12, 6, 10, 0));
        article.setCreatedAt(LocalDateTime.of(2026, 12, 6, 9, 0));
        article.setUpdatedAt(LocalDateTime.of(2026, 12, 6, 9, 0));
        articleRepository.save(article);

        mockMvc.perform(put("/articles/" + article.getId())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("title", "新しいタイトル")
                .param("body", "更新された本文"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrlPattern("/articles/*"))
            .andExpect(flash().attribute("status", "記事を更新しました"));

        Article updated = articleRepository.findById(article.getId()).orElseThrow();
        assertThat(updated.getTitle()).isEqualTo("新しいタイトル");
        assertThat(updated.getBody()).isEqualTo("更新された本文");
        assertThat(updated.getPublishedAt()).isEqualTo(LocalDateTime.of(2026, 12, 6, 10, 0));
        assertThat(updated.getUpdatedAt()).isNotNull();

        mockMvc.perform(get("/articles"))
            .andExpect(status().isOk())
            .andExpect(result -> {
                String html = result.getResponse().getContentAsString();
                assertThat(html).contains("新しいタイトル");
                assertThat(html).doesNotContain("古いタイトル");
            });
    }

    @Test
    void deleting_an_article_removes_it_from_the_list() throws Exception {
        Article article = new Article();
        article.setTitle("消す記事");
        article.setBody("本文");
        article.setPublishedAt(LocalDateTime.of(2026, 12, 6, 10, 0));
        article.setCreatedAt(LocalDateTime.of(2026, 12, 6, 9, 0));
        article.setUpdatedAt(LocalDateTime.of(2026, 12, 6, 9, 0));
        articleRepository.save(article);

        mockMvc.perform(delete("/articles/" + article.getId()))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/articles"))
            .andExpect(flash().attribute("status", "記事を削除しました"));

        assertThat(articleRepository.findById(article.getId())).isEmpty();

        mockMvc.perform(get("/articles"))
            .andExpect(status().isOk())
            .andExpect(result -> {
                String html = result.getResponse().getContentAsString();
                assertThat(html).doesNotContain("消す記事");
            });
    }

    @Test
    void creating_an_article_requires_a_title_and_a_body() throws Exception {
        mockMvc.perform(post("/articles")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED))
            .andExpect(status().isOk())
            .andExpect(view().name("articles/create"))
            .andExpect(result -> {
                String html = result.getResponse().getContentAsString();
                assertThat(html).contains("タイトルは必須です");
                assertThat(html).contains("本文は必須です");
            });

        assertThat(articleRepository.count()).isZero();
    }

    @Test
    void creating_an_article_rejects_a_title_longer_than_100_characters() throws Exception {
        mockMvc.perform(post("/articles")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("title", "あ".repeat(101))
                .param("body", "本文"))
            .andExpect(status().isOk())
            .andExpect(view().name("articles/create"))
            .andExpect(result -> {
                String html = result.getResponse().getContentAsString();
                assertThat(html).contains("タイトルは100文字以内で入力してください");
            });

        assertThat(articleRepository.count()).isZero();
    }

    @Test
    void article_created_via_form_can_be_viewed_on_show_index_and_all_pages() throws Exception {
        mockMvc.perform(post("/articles")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("title", "画面経由作成")
                .param("body", "本文は30文字以上にしてfilterの確認も兼ねるよ")
                .param("publishedAt", "2026-12-06T10:00"))
            .andExpect(status().isFound());

        Article saved = articleRepository.findAll().get(0);

        mockMvc.perform(get("/articles/" + saved.getId()))
            .andExpect(status().isOk())
            .andExpect(view().name("articles/show"))
            .andExpect(result -> {
                String html = result.getResponse().getContentAsString();
                assertThat(html).contains("画面経由作成");
                assertThat(html).contains("2026-12-06 10:00");
            });

        mockMvc.perform(get("/articles"))
            .andExpect(status().isOk())
            .andExpect(result -> {
                String html = result.getResponse().getContentAsString();
                assertThat(html).contains("画面経由作成");
                assertThat(html).contains("2026-12-06 10:00");
            });

        mockMvc.perform(get("/articles/all"))
            .andExpect(status().isOk())
            .andExpect(result -> {
                String html = result.getResponse().getContentAsString();
                assertThat(html).contains("画面経由作成");
                assertThat(html).contains("2026-12-06 10:00");
            });
    }
}
