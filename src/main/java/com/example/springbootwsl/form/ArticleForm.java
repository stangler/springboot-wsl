package com.example.springbootwsl.form;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 記事の入力用フォーム（DTO）。
 *
 * title / body / publishedAt だけを受け取る。
 * エンティティへは必要な項目だけを自分でコピーする。
 *
 * 対応:
 * - Laravel の $fillable（許可する属性を明示）
 * - Rails のストロングパラメータ（permit）
 * - Django の Meta.fields（フォームが扱う属性を限定）
 * - Next.js の zod スキーマ（スキーマに無いキーは捨てられる）
 * - Rust の #[laravel::input(fills = Article)]
 * - Go の入力構造体（ハンドラで受けてエンティティへコピー）
 *
 * 注意: リクエストをエンティティへそのまま束縛する書き方
 * （@ModelAttribute Article article のようにエンティティを直接受ける）
 * には保護が無い。リクエストに混ざった id や created_at などが
 * 意図せず上書きされる危険がある。
 */
public class ArticleForm {

    @NotBlank(message = "{article.title.required}")
    @Size(max = 100, message = "{article.title.max}")
    private String title;

    @NotBlank(message = "{article.body.required}")
    private String body;

    /**
     * ブラウザの &lt;input type="datetime-local"&gt; は
     * 2026-12-06T09:22 のようにタイムゾーンの無い値を送る。
     * この形式を受け付けられるようにする。
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime publishedAt;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public LocalDateTime getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(LocalDateTime publishedAt) {
        this.publishedAt = publishedAt;
    }
}
