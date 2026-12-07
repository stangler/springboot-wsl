package com.example.springbootwsl.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.springbootwsl.entity.Article;

@Repository
public interface ArticleRepository extends JpaRepository<Article, Long> {

    /**
     * 公開済みの記事を published_at の新しい順で取得する。
     *
     * published_at が null でなく、現在時刻以前のものだけを対象にする。
     * 現在時刻は呼び出し側から引数で渡す（テストで固定できるように）。
     */
    List<Article> findByPublishedAtIsNotNullAndPublishedAtLessThanEqualOrderByPublishedAtDesc(LocalDateTime now);
}
