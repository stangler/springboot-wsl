package com.example.springbootwsl.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class ArticleController {

    private static final List<Map<String, Object>> ARTICLES = List.of(
        Map.of("id", 1, "title", "Thymeleafの基本", "body", "レイアウト継承は <strong>th:fragment</strong> を使う"),
        Map.of("id", 2, "title", "フラグメント", "body", "<em>th:replace</em> とブロックで部品化"),
        Map.of("id", 3, "title", "条件分岐と繰り返し", "body", "th:each と th:if で繰り返しと分岐")
    );

    @GetMapping("/articles")
    public String index(Model model) {
        model.addAttribute("articles", ARTICLES);
        return "articles/index";
    }

    @GetMapping("/articles/create")
    @ResponseBody
    public String create() {
        return "記事作成フォーム";
    }

    @PostMapping("/articles")
    @ResponseBody
    public String store() {
        return "記事を保存しました";
    }

    @GetMapping("/articles/{id}")
    public String show(@PathVariable Integer id, Model model) {
        Map<String, Object> article = ARTICLES.stream()
            .filter(a -> a.get("id").equals(id))
            .findFirst()
            .orElse(null);
        if (article == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "記事が見つかりません");
        }
        model.addAttribute("article", article);
        return "articles/show";
    }

    @GetMapping("/articles/{id}/edit")
    @ResponseBody
    public String edit(@PathVariable Long id) {
        return "記事編集フォーム: ID = " + id;
    }

    @PutMapping("/articles/{id}")
    @ResponseBody
    public String update(@PathVariable Long id) {
        return "記事を更新しました: ID = " + id;
    }

    @DeleteMapping("/articles/{id}")
    @ResponseBody
    public String destroy(@PathVariable Long id) {
        return "記事を削除しました: ID = " + id;
    }
}
