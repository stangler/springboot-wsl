package com.example.springbootwsl.controller;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.springbootwsl.entity.Article;
import com.example.springbootwsl.form.ArticleForm;
import com.example.springbootwsl.repository.ArticleRepository;

import jakarta.validation.Valid;

@Controller
public class ArticleController {

    private final ArticleRepository articleRepository;
    private final Clock clock;

    public ArticleController(ArticleRepository articleRepository, Clock clock) {
        this.articleRepository = articleRepository;
        this.clock = clock;
    }

    @GetMapping("/articles")
    public String index(Model model) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Article> articles = articleRepository
            .findByPublishedAtIsNotNullAndPublishedAtLessThanEqualOrderByPublishedAtDesc(now);

        List<String> titles = articles.stream()
            .map(Article::getTitle)
            .collect(Collectors.toList());

        List<Article> longBodyArticles = articles.stream()
            .filter(a -> a.getBody() != null && a.getBody().length() >= 30)
            .collect(Collectors.toList());

        model.addAttribute("articles", articles);
        model.addAttribute("titles", titles);
        model.addAttribute("longBodyArticles", longBodyArticles);

        return "articles/index";
    }

    @GetMapping("/articles/all")
    public String all(Model model) {
        List<Article> articles = articleRepository.findAll();
        model.addAttribute("articles", articles);
        return "articles/all";
    }

    @GetMapping("/articles/create")
    public String create(Model model) {
        model.addAttribute("articleForm", new ArticleForm());
        return "articles/create";
    }

    @PostMapping("/articles")
    public String store(
            @Valid @ModelAttribute("articleForm") ArticleForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "articles/create";
        }

        Article article = new Article();
        article.setTitle(form.getTitle());
        article.setBody(form.getBody());
        article.setPublishedAt(form.getPublishedAt());

        LocalDateTime now = LocalDateTime.now(clock);
        article.setCreatedAt(now);
        article.setUpdatedAt(now);

        articleRepository.save(article);

        redirectAttributes.addFlashAttribute("status", "記事を保存しました");
        return "redirect:/articles/" + article.getId();
    }

    @GetMapping("/articles/{id}")
    public String show(@PathVariable Long id, Model model) {
        Article article = articleRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "記事が見つかりません"));
        model.addAttribute("article", article);
        return "articles/show";
    }

    @GetMapping("/articles/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        Article article = articleRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "記事が見つかりません"));

        ArticleForm form = new ArticleForm();
        form.setTitle(article.getTitle());
        form.setBody(article.getBody());
        if (article.getPublishedAt() != null) {
            form.setPublishedAt(article.getPublishedAt());
        }

        model.addAttribute("article", article);
        model.addAttribute("articleForm", form);
        return "articles/edit";
    }

    @PutMapping("/articles/{id}")
    public String update(
            @PathVariable Long id,
            @Valid @ModelAttribute("articleForm") ArticleForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        Article article = articleRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "記事が見つかりません"));

        if (bindingResult.hasErrors()) {
            model.addAttribute("article", article);
            return "articles/edit";
        }

        article.setTitle(form.getTitle());
        article.setBody(form.getBody());
        if (form.getPublishedAt() != null) {
            article.setPublishedAt(form.getPublishedAt());
        }
        article.setUpdatedAt(LocalDateTime.now(clock));

        articleRepository.save(article);

        redirectAttributes.addFlashAttribute("status", "記事を更新しました");
        return "redirect:/articles/" + article.getId();
    }

    @DeleteMapping("/articles/{id}")
    public String destroy(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Article article = articleRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "記事が見つかりません"));

        articleRepository.delete(article);

        redirectAttributes.addFlashAttribute("status", "記事を削除しました");
        return "redirect:/articles";
    }
}
