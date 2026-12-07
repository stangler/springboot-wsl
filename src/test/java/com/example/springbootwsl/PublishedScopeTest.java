package com.example.springbootwsl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.MockMvc;

import com.example.springbootwsl.entity.Article;
import com.example.springbootwsl.repository.ArticleRepository;

@SpringBootTest
@org.springframework.context.annotation.Import(PublishedScopeTest.FixedClockConfig.class)
@AutoConfigureMockMvc
class PublishedScopeTest {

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
        @Bean
        @Primary
        public Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-12-07T10:00:00Z"), ZoneId.of("UTC"));
        }
    }

    private Article createArticle(String title, LocalDateTime publishedAt) {
        Article article = new Article();
        article.setTitle(title);
        article.setBody("本文");
        article.setPublishedAt(publishedAt);
        article.setCreatedAt(LocalDateTime.of(2026, 12, 6, 9, 0));
        article.setUpdatedAt(LocalDateTime.of(2026, 12, 6, 9, 0));
        return articleRepository.save(article);
    }

    @Test
    void scope_includes_articles_published_in_the_past() {
        createArticle("公開済みの記事", LocalDateTime.of(2026, 12, 6, 9, 0));

        List<Article> result = articleRepository
            .findByPublishedAtIsNotNullAndPublishedAtLessThanEqualOrderByPublishedAtDesc(
                LocalDateTime.of(2026, 12, 7, 10, 0));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("公開済みの記事");
    }

    @Test
    void scope_excludes_articles_scheduled_for_the_future() {
        createArticle("公開予定の記事", LocalDateTime.of(2026, 12, 7, 11, 0));

        List<Article> result = articleRepository
            .findByPublishedAtIsNotNullAndPublishedAtLessThanEqualOrderByPublishedAtDesc(
                LocalDateTime.of(2026, 12, 7, 10, 0));

        assertThat(result).isEmpty();
    }

    @Test
    void scope_excludes_articles_without_a_published_at() {
        createArticle("未公開の記事", null);

        List<Article> result = articleRepository
            .findByPublishedAtIsNotNullAndPublishedAtLessThanEqualOrderByPublishedAtDesc(
                LocalDateTime.of(2026, 12, 7, 10, 0));

        assertThat(result).isEmpty();
    }

    @Test
    void scope_orders_by_published_at_descending() {
        createArticle("古い公開", LocalDateTime.of(2026, 12, 4, 10, 0));
        createArticle("新しい公開", LocalDateTime.of(2026, 12, 6, 9, 0));

        List<Article> result = articleRepository
            .findByPublishedAtIsNotNullAndPublishedAtLessThanEqualOrderByPublishedAtDesc(
                LocalDateTime.of(2026, 12, 7, 10, 0));

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getTitle()).isEqualTo("新しい公開");
        assertThat(result.get(1).getTitle()).isEqualTo("古い公開");
    }

    @Test
    void scope_includes_an_article_published_at_the_current_time() {
        createArticle("ちょうど現在時刻", LocalDateTime.of(2026, 12, 7, 10, 0));

        List<Article> result = articleRepository
            .findByPublishedAtIsNotNullAndPublishedAtLessThanEqualOrderByPublishedAtDesc(
                LocalDateTime.of(2026, 12, 7, 10, 0));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("ちょうど現在時刻");
    }

    @Test
    void scope_excludes_an_article_published_one_second_in_the_future() {
        createArticle("1秒後の公開", LocalDateTime.of(2026, 12, 7, 10, 0, 1));

        List<Article> result = articleRepository
            .findByPublishedAtIsNotNullAndPublishedAtLessThanEqualOrderByPublishedAtDesc(
                LocalDateTime.of(2026, 12, 7, 10, 0, 0));

        assertThat(result).isEmpty();
    }

    @Test
    void published_list_shows_only_published_articles() throws Exception {
        createArticle("公開済みの記事", LocalDateTime.of(2026, 12, 6, 9, 0));
        createArticle("公開予定の記事", LocalDateTime.of(2026, 12, 7, 11, 0));
        createArticle("未公開の記事", null);

        mockMvc.perform(get("/articles"))
            .andExpect(status().isOk())
            .andExpect(view().name("articles/index"))
            .andExpect(result -> {
                String html = result.getResponse().getContentAsString();
                assertThat(html).contains("公開済みの記事");
                assertThat(html).doesNotContain("公開予定の記事");
                assertThat(html).doesNotContain("未公開の記事");
            });
    }

    @Test
    void admin_list_shows_every_article() throws Exception {
        createArticle("公開済みの記事", LocalDateTime.of(2026, 12, 6, 9, 0));
        createArticle("公開予定の記事", LocalDateTime.of(2026, 12, 7, 11, 0));
        createArticle("未公開の記事", null);

        mockMvc.perform(get("/articles/all"))
            .andExpect(status().isOk())
            .andExpect(view().name("articles/all"))
            .andExpect(result -> {
                String html = result.getResponse().getContentAsString();
                assertThat(html).contains("公開済みの記事");
                assertThat(html).contains("公開予定の記事");
                assertThat(html).contains("未公開の記事");
            });
    }
}
