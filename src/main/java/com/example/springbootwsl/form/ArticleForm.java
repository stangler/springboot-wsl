package com.example.springbootwsl.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ArticleForm {

    @NotBlank(message = "{article.title.required}")
    @Size(max = 100, message = "{article.title.max}")
    private String title;

    @NotBlank(message = "{article.body.required}")
    private String body;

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
}
