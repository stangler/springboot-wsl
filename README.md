# Spring Boot 学習リポジトリ（WSL環境）

Spring Boot 学び直し用のリポジトリです。WSL 上の環境構築手順と、学習ダッシュボードで進めた内容のメモをここに残します。あとから見直して復習するための記録です。

- 学習の進め方：ダッシュボードのモジュール順に、1日1時間ペースを目安
- 進捗サマリ：**4 / 14 モジュール完了**（フェーズ1 進行中）

---

## 学習メモ

モジュールごとに「やったこと」「他フレームワークとの違い」「つまずいた点」を残します。新しいモジュールが終わるたびに、下に追記していきます。

### 1. 環境構築と全体像 — 2026-12-05 ✅ 完了

**やったこと**

- WSL2（Ubuntu）上で、mise を使って Java（Temurin 25）をインストール
- Spring Initializr（curl）でプロジェクトを作成。依存関係は `web`、`thymeleaf`、`data-jpa`、`h2`
- `./mvnw spring-boot:run` で開発サーバーを起動し、起動ログの `Started ...Application` を確認（ウェルカムページは無く、`/` は 404 の Whitelabel Error Page になる）
- `CommandLineRunner` で User モデルを1件作成し、取得・削除まで行った

**他フレームワークとの違いメモ**

- バージョン管理は mise（`mise use java@temurin-25`）、ビルドは Maven Wrapper（`./mvnw`）
- プロジェクト作成は Laravel が `composer create-project laravel/laravel <app_name>`、Rails が `rails new <app_name>`、Django が `django-admin startproject <project_name> .`、Spring Boot が Spring Initializr への `curl`（下記）。Spring Initializr は Web 上のジェネレーターで、`curl` で呼ぶと zip / tgz が返ってくる。`baseDir` を指定すると展開時にディレクトリが作られるため、事前の `mkdir` は不要
- `./mvnw spring-boot:run` が Laravel の `php artisan serve` / Rails の `rails server` / Django の `python manage.py runserver` に相当する
- Spring Boot は「アプリケーション起動時に実行する Runner」として `CommandLineRunner` を提供する。対話シェルではなく、コンポーネントとして実行する
- JPA（`spring-boot-starter-data-jpa`）を使うと、インターフェースを継承しただけの `JpaRepository` で CRUD が使える
- H2 はインメモリの関係データベース。学習用途では追加設定なしで使える

**つまずいた点・注意点**

- `mise use java@temurin-25`（@区切り）が正しい書式
- H2 データベースでは `user` は予約語なので、`@Table(name = "users")` が必要。`@Entity` だけだとテーブル名が `user` になり SQL エラーになる
- `ddl-auto=create-drop` は起動時にテーブルを作成、終了時に削除する。開発中の学習に適している

#### プロジェクトの作成（Spring Initializr）

```bash
curl https://start.spring.io/starter.tgz \
  -d type=maven-project \
  -d language=java \
  -d javaVersion=25 \
  -d groupId=com.example \
  -d artifactId=springboot-wsl \
  -d name=springboot-wsl \
  -d packageName=com.example.springbootwsl \
  -d dependencies=web,thymeleaf,data-jpa,h2 \
  -d baseDir=springboot-wsl \
  | tar -xzvf -
cd springboot-wsl
```

#### 手を動かす課題：CommandLineRunner で User を1件作って取得する

**1. User エンティティ（`src/main/java/com/example/springbootwsl/entity/User.java`）**

```java
package com.example.springbootwsl.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String email;
    private String password;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
```

**2. UserRepository（`src/main/java/com/example/springbootwsl/repository/UserRepository.java`）**

```java
package com.example.springbootwsl.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.springbootwsl.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {
}
```

**3. CommandLineRunner（`src/main/java/com/example/springbootwsl/DemoRunner.java`）**

```java
package com.example.springbootwsl;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.springbootwsl.entity.User;
import com.example.springbootwsl.repository.UserRepository;

@Component
public class DemoRunner implements CommandLineRunner {

    private final UserRepository userRepository;

    public DemoRunner(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        User user = new User();
        user.setName("Test User");
        user.setEmail("test@example.com");
        user.setPassword("password");
        userRepository.save(user);
        System.out.println("[create] id=" + user.getId() + " name=" + user.getName());

        User found = userRepository.findById(user.getId()).orElse(null);
        System.out.println("[find] id=" + found.getId() + " email=" + found.getEmail());

        long count = userRepository.count();
        System.out.println("[all] count=" + count);

        userRepository.deleteById(user.getId());
        System.out.println("[delete] done");

        long afterCount = userRepository.count();
        System.out.println("[count] " + afterCount);
    }
}
```

**4. H2 DB の設定（`src/main/resources/application.properties`）**

```properties
spring.datasource.url=jdbc:h2:mem:testdb
spring.datasource.driverClassName=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
spring.jpa.hibernate.ddl-auto=create-drop
```

**5. 実行して確認**

```bash
./mvnw spring-boot:run
```

コンソール出力：

```
[create] id=1 name=Test User
[find] id=1 email=test@example.com
[all] count=1
[delete] done
[count] 0
```

#### Spring Boot と他フレームワークの対応表

| 項目 | Laravel | Rails | Django | Spring Boot |
|------|---------|-------|--------|-------------|
| プロジェクト作成 | `composer create-project laravel/laravel <app_name>` | `rails new <app_name>` | `django-admin startproject <project_name> .`（事前に `mkdir` / `cd`） | `curl https://start.spring.io/starter.tgz -d ... \| tar -xzvf -`（Spring Initializr） |
| 開発サーバー | `php artisan serve` | `rails server` | `python manage.py runserver` | `./mvnw spring-boot:run` |
| シェル / Runner | `php artisan tinker` | `rails console` | `python manage.py shell` | `CommandLineRunner` |
| マイグレーション | `php artisan migrate` | `rails db:migrate` | `python manage.py migrate` | `ddl-auto=create-drop` |
| DB（学習用） | SQLite | SQLite | SQLite | H2 |

---

### 2. ルーティングとコントローラ — 2026-12-05 ✅ 完了

**やったこと**

- `ArticleController.java` にアノテーションで記事CRUDの7ルートを定義
- `@GetMapping`、`@PostMapping`、`@PutMapping`、`@DeleteMapping` で HTTP メソッドと URL を対応付ける
- `@ResponseBody` で文字列を直接返す
- ブラウザで `/articles`、`/articles/create`、`/articles/1`、`/articles/1/edit` にアクセスし、各アクションが呼ばれることを確認

**他フレームワークとの違いメモ**

- Spring Boot はアノテーションでルートを定義する。`@GetMapping("/articles")` は Laravel の `Route::get()` / Rails の `get` / Django の `path()` に相当する
- コントローラはクラスのメソッド。Laravel / Rails / Django と同じく「クラス + メソッド」の形
- URL パラメータは `@PathVariable Long id` で受け取る（Laravel は引数で受け取る、Rails は `params[:id]`、Django は引数で受け取る）
- ルート確認コマンドは Spring Boot Actuator を追加するか、別途プラグインが必要

**つまずいた点・注意点**

- アノテーションを使う場合は import 文を忘れない。`@ResponseBody`、`@PostMapping`、`@PutMapping`、`@DeleteMapping` など
- `@Controller` を使うとデフォルトでテンプレートを返す。文字列を直接返す場合は `@ResponseBody` が必要

#### 手を動かす課題：記事CRUDのルートをアノテーションで定義する

**1. ArticleController.java**

```java
package com.example.springbootwsl.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class ArticleController {

    @GetMapping("/articles")
    @ResponseBody
    public String index() {
        return "記事一覧ページ";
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
    @ResponseBody
    public String show(@PathVariable Long id) {
        return "記事詳細: ID = " + id;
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
```

**2. ブラウザで動作確認**

```bash
./mvnw spring-boot:run
```

- `http://localhost:8080/articles` → "記事一覧ページ"
- `http://localhost:8080/articles/create` → "記事作成フォーム"
- `http://localhost:8080/articles/1` → "記事詳細: ID = 1"

#### Spring Boot と他フレームワークの対応表

| 項目 | Laravel | Rails | Django | Spring Boot |
|------|---------|-------|--------|-------------|
| ルート定義 | `routes/web.php` | `config/routes.rb` | `urls.py` | アノテーション（`@GetMapping` など） |
| resource ルート | `Route::resource()` | `resources` | 手書き（7ルート） | アノテーション7つ |
| コントローラ | クラスメソッド | クラスメソッド | 関数ベースビュー | クラスメソッド |
| パラメータ取得 | 引数で受け取る | `params[:id]` | 引数で受け取る | `@PathVariable` |

---

### 3. ビュー・テンプレート（Thymeleaf） — 2026-12-05 ✅ 完了

**やったこと**

- `layout.html` に `th:fragment="layout(title, content)"` で共通レイアウトを作成
- `fragments/card.html` に `th:fragment="card(title, body)"` でカードコンポーネントを作成
- `articles/index.html`（一覧）と `show.html`（詳細）を `th:replace="~{layout :: layout(...)}"` でレイアウトを継承
- `th:each` で繰り返し、`th:if` で条件分岐、`th:utext` でエスケープなし出力
- 存在しない ID は `ResponseStatusException(HttpStatus.NOT_FOUND, ...)` で 404 にする
- ブラウザで `/articles`、`/articles/1`、`/articles/999`（404）を確認

**他フレームワークとの違いメモ**

- Thymeleaf の `th:fragment` / `th:replace` は、Blade の `@extends` / `@section` / `@yield`、ERB の `yield` / `content_for`、Django Template の `{% extends %}` / `{% block %}` に相当する
- 値の出力は `th:text` が自動エスケープ、`th:utext` がエスケープなし（Blade の `{!! !!}`、ERB の `raw`、Django の `|safe` に相当）
- ルートURLは `th:href="@{/articles}"` で生成（Blade の `route()`、ERB の `article_path`、Django の `{% url %}` に相当）
- 繰り返しは `th:each`（Blade の `@foreach`、ERB の `.each`、Django の `{% for %}` に相当）
- 条件分岐は `th:if`（Blade の `@if`、ERB の `if`、Django の `{% if %}` に相当）

**つまずいた点・注意点**

- レイアウトに `th:fragment` を定義し、パラメータとして `title` と `content` を渡す必要がある
- `th:replace` の構文は `~{テンプレート名 :: フラグメント名(パラメータ)}`
- `th:utext` は信頼できる HTML にだけ使う。ユーザー入力を出すと XSS の原因になる
- 404 は `ResponseStatusException(HttpStatus.NOT_FOUND, "...")` を throw する
- 404 ページに `reason` のメッセージを表示するには、`application.properties` に `server.error.include-message=always` が必要（既定ではメッセージは出ない）

#### 手を動かす課題：記事一覧・詳細画面を共通レイアウト付きで作る

**1. 共通レイアウト（`layout.html`）**

```html
<!DOCTYPE html>
<html lang="ja" xmlns:th="http://www.thymeleaf.org" th:fragment="layout(title, content)">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title th:text="${title} + ' | Articles'">記事一覧 | Articles</title>
  <style>
    body { font-family: sans-serif; margin: 0; color: #222; }
    header { background: #6db33f; padding: 12px 24px; }
    header a { color: #fff; font-weight: bold; text-decoration: none; }
    main { max-width: 720px; margin: 24px auto; padding: 0 16px; }
    footer { text-align: center; color: #888; padding: 24px; }
    .card { border: 1px solid #ddd; border-radius: 8px; padding: 16px; }
  </style>
</head>
<body>
  <header><a th:href="@{/articles}">Articles</a></header>
  <main>
    <div th:replace="${content}">コンテンツ</div>
  </main>
  <footer>springboot-wsl</footer>
</body>
</html>
```

**2. カードコンポーネント（`fragments/card.html`）**

```html
<!DOCTYPE html>
<html lang="ja" xmlns:th="http://www.thymeleaf.org">
<body>
  <div th:fragment="card(title, body)" class="card">
    <h2 th:text="${title}">タイトル</h2>
    <div th:utext="${body}">本文</div>
  </div>
</body>
</html>
```

**3. 一覧（`articles/index.html`）**

```html
<!DOCTYPE html>
<html lang="ja" xmlns:th="http://www.thymeleaf.org">
<head></head>
<body>
  <div th:replace="~{layout :: layout('記事一覧', ~{::content})}">
    <content th:fragment="content">
      <h1>記事一覧</h1>
      <ul th:if="${not #lists.isEmpty(articles)}">
        <li th:each="article : ${articles}">
          <a th:href="@{/articles/{id}(id=${article.id})}" th:text="${article.title}">記事タイトル</a>
        </li>
      </ul>
      <p th:if="${#lists.isEmpty(articles)}">記事なし</p>
    </content>
  </div>
</body>
</html>
```

**4. 詳細（`articles/show.html`）**

```html
<!DOCTYPE html>
<html lang="ja" xmlns:th="http://www.thymeleaf.org">
<head></head>
<body>
  <div th:replace="~{layout :: layout(${article.title}, ~{::content})}">
    <content th:fragment="content">
      <div th:replace="~{fragments/card :: card(${article.title}, ${article.body})}"></div>
      <p><a th:href="@{/articles}">一覧へ戻る</a></p>
    </content>
  </div>
</body>
</html>
```

**5. コントローラ（`ArticleController.java`・全体）**

モジュール2で作った 7 つのアクションはそのまま残し、`index` と `show` だけテンプレートを返すように差し替えます。

```java
package com.example.springbootwsl.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class ArticleController {

    private static final List<Map<String, Object>> ARTICLES = List.of(
        Map.of("id", 1, "title", "Thymeleafテンプレートの基本", "body", "レイアウトの共通化は <b>th:fragment</b> と <b>th:replace</b> を使う"),
        Map.of("id", 2, "title", "繰り返しと分岐", "body", "th:each と th:if で繰り返しと分岐"),
        Map.of("id", 3, "title", "テキスト出力", "body", "th:text は自動エスケープ、th:utext はエスケープなし")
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
```

**6. 404 のメッセージ表示（`application.properties` に追記）**

```properties
server.error.include-message=always
```

**7. ブラウザで動作確認**

```bash
./mvnw spring-boot:run
```

- `http://localhost:8080/articles` → 一覧（3件表示、リンクあり）
- `http://localhost:8080/articles/1` → 詳細（カード表示、太字）
- `http://localhost:8080/articles/999` → 404（記事が見つかりません）

#### Spring Boot と他フレームワークの対応表（ビュー）

| 項目 | Laravel（Blade） | Rails（ERB） | Django（Template） | Spring Boot（Thymeleaf） |
|------|------------------|--------------|---------------------|--------------------------|
| レイアウト継承 | `@extends` | 自動（同名レイアウト） | `{% extends %}` | `th:fragment` + `th:replace` |
| 差し込み位置 | `@yield` / `@section` | `yield` / `content_for` | `{% block %}` | `th:fragment` パラメータ |
| 出力（エスケープあり） | `{{ $x }}` | `<%= %>` | `{{ x }}` | `th:text` |
| 出力（エスケープなし） | `{!! $x !!}` | `raw` | `{{ x\|safe }}` | `th:utext` |
| 繰り返し | `@foreach` | `.each` | `{% for %}` | `th:each` |
| 条件分岐 | `@if` | `if` | `{% if %}` | `th:if` |
| ルートURL | `route()` | `article_path` | `{% url %}` | `@{/articles}` |
| 404返却 | `abort(404)` | `head :not_found` | `raise Http404(...)` | `throw ResponseStatusException` |

---

### 4. バリデーションとフォーム — 2026-12-06 ✅ 完了

**やったこと**

- `pom.xml` に `spring-boot-starter-validation` を追加（Bean Validation / Hibernate Validator が使えるようになる）
- `form/ArticleForm.java` を新規作成。`title` に `@NotBlank` + `@Size(max = 100)`、`body` に `@NotBlank` を付け、メッセージは `{article.title.required}` のようなキー参照にした
- `messages.properties` / `messages_ja.properties` に日本語メッセージを定義
- `application.properties` に `spring.messages.basename` / `spring.messages.encoding=UTF-8` / `spring.web.locale=ja` / `spring.web.locale-resolver=fixed` を追加
- `ArticleController` の `create` で空の `ArticleForm` を Model に載せて `articles/create` を返すように変更。`store` は `@Valid @ModelAttribute("articleForm") ArticleForm form` + `BindingResult` で受け取り、エラーがあれば同じテンプレートを返す
- `templates/articles/create.html` を作成。`th:object` / `th:field` / `th:errors` でフォームを組み、`th:field` が入力値を自動で保持する
- 空送信・title 101文字（ASCII・日本語）・title 100文字ちょうど（ASCII・日本語）・正常値のパターンを curl で確認
- `./mvnw test` が通ることを確認

**他フレームワークとの違いメモ**

- **バリデーションは「フォームクラスのフィールドにアノテーションを付ける」方式**。Laravel は FormRequest の `rules()` にルール名の配列を書き、Rails はモデルの `validates`、Django はフォームフィールドの定義に書く。Spring Boot（Bean Validation）は `@NotBlank` / `@Size(max = 100)` を**任意のクラス**のフィールドに付けられるので、フォーム専用クラスにも、エンティティにも、DTO にも同じアノテーションで検証を書ける
- **FormRequest との違いで大きいのは「どこで検証が走るか」**。Laravel の FormRequest はコントローラの引数型で自動的に検証され、失敗すると MethodArgumentNotValidException 相当の流れでリダイレクトされる。Spring Boot では `@Valid` を**引数に明示**し、`BindingResult` を**隣に置く**ことで、検証結果をメソッド内で受け取れる。`BindingResult` を省略すると `MethodArgumentNotValidException` が投げられ、`@Valid` だけ書いて即 400 になる
- **`BindingResult` は `@Valid` を付けた引数の直後**に置かなければならない。順番が違うと 500 になる
- **`authorize()` に相当する仕組みは無い**。認可は Spring Security の `@PreAuthorize` などで別に行う。Bean Validation は「入力の形」だけを見る
- **入力値の復元はフレームワークがやる**。`th:field="*{title}"` がバインド済みの値を `value` に入れるので、Laravel の `old()` のような明示的な呼び出しは不要（Rails のフォームビルダーに近い）
- **エラーメッセージの日本語化は2通り**。`messages.properties` の既定値（日本語）をそのまま使うか、`messages_ja.properties` をロケール `ja` 用に置く。今回は両方置き、`spring.web.locale=ja` + `spring.web.locale-resolver=fixed` でロケールを固定した。Laravel の `lang/ja/validation.php`、Rails の `config/locales/ja.yml` に相当する
- **`@Size` は文字数で数える**。Java の `String.length()` は UTF-16 のコード単位だが、全角日本語は1文字が1コード単位なので、日本語100文字はOK・101文字はNGになる。（絵文字などサロゲートペアは2と数える点に注意）

**つまずいた点・注意点**

- **`#fields` は `th:object` の付いた要素の内側でしか使えない**。エラー一覧をフォームの外に置きたくなるが、`th:if="${#fields.hasAnyErrors()}"` を `th:object` の無い要素に書くと `Could not bind form errors using expression "all"` で 500 になる。`th:object` を付けたラッパーで囲む
- **`th:if` と `th:object` を同じ要素に書いても効かない**。`<div th:if="..." th:object="...">` ではエラーにならないが、内側の `#fields` が参照できない。`th:object` は常に評価されるラッパーに置き、`th:if` は内側に置く
- **`#fields.errorCount()` は存在しない**。件数を出したいときは `${#fields.allErrors().size()}` を使う（`Fields` クラスにあるのは `allErrors()` / `hasAnyErrors()` など）
- **`BindingResult` を引数に足すと、エラー時も 200 でビューを返せる**。`@Valid` だけの場合は 400 になる。テンプレートを返したいなら `BindingResult` 必須
- **成功時に文字列を返すと、`@Controller` はそれをビュー名として解決しようとする**。`@ResponseBody` を付けるか、`ResponseEntity` を返す。今回は `ResponseEntity` で `text/plain;charset=UTF-8` を指定した（`@ResponseBody` + `String` だと UTF-8 指定が効きにくい）
- **`spring.web.locale` は Spring Boot 4 系のプロパティ**。古い記事にある `spring.mvc.locale` / `spring.mvc.locale-resolver` は値を持たない
- **テンプレートはビルド時に `target/classes` へコピーされる**。`spring-boot:run` の起動中に HTML を直しても反映されない。`./mvnw compile`（または再起動）が必要
- `@Size(max = 100)` だけでは空文字を通すので、必須と最大長の両方を満たすには `@NotBlank` と併用する

#### 手を動かす課題：投稿フォームに Bean Validation でバリデーションを入れ、エラー時に入力値を残す

**1. 依存を追加（`pom.xml`）**

```xml
<dependency>
	<groupId>org.springframework.boot</groupId>
	<artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

**2. フォームクラス（`src/main/java/com/example/springbootwsl/form/ArticleForm.java`）**

```java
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
```

**3. メッセージ（`src/main/resources/messages_ja.properties`）**

```properties
article.title.required=タイトルは必須です
article.title.max=タイトルは100文字以内で入力してください
article.body.required=本文は必須です
```

`messages.properties` にも同じ内容を書いておくと、ロケールの解決に失敗しても日本語で表示される。

**4. ロケール設定（`src/main/resources/application.properties` に追記）**

```properties
spring.messages.basename=messages
spring.messages.encoding=UTF-8
spring.web.locale=ja
spring.web.locale-resolver=fixed
```

**5. コントローラ（`ArticleController.java` の該当部分）**

```java
@GetMapping("/articles/create")
public String create(Model model) {
    model.addAttribute("articleForm", new ArticleForm());
    return "articles/create";
}

@PostMapping("/articles")
public Object store(
        @Valid @ModelAttribute("articleForm") ArticleForm form,
        BindingResult bindingResult) {
    if (bindingResult.hasErrors()) {
        return "articles/create";
    }
    return ResponseEntity.ok()
        .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
        .body("記事を保存しました");
}
```

import に追加するもの：

```java
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.example.springbootwsl.form.ArticleForm;

import jakarta.validation.Valid;
```

**6. 投稿フォーム（`src/main/resources/templates/articles/create.html`）**

```html
<!DOCTYPE html>
<html lang="ja" xmlns:th="http://www.thymeleaf.org">
<head></head>
<body>
  <div th:replace="~{layout :: layout('記事作成', ~{::content})}">
    <content th:fragment="content">
      <h1>記事作成</h1>

      <div th:object="${articleForm}">
        <div th:if="${#fields.hasAnyErrors()}" class="alert-error">
          <p th:text="|入力内容に ${#fields.allErrors().size()} 件のエラーがあります。|">入力内容に 2 件のエラーがあります。</p>
          <ul>
            <li th:each="err : ${#fields.allErrors()}" th:text="${err}">エラーメッセージ</li>
          </ul>
        </div>
      </div>

      <form method="post" th:action="@{/articles}" th:object="${articleForm}">
        <div class="field">
          <label for="title">タイトル</label>
          <input type="text" id="title" th:field="*{title}" th:classappend="${#fields.hasErrors('title')} ? 'is-invalid'">
          <p class="error-message" th:errors="*{title}">タイトルは必須です</p>
        </div>

        <div class="field">
          <label for="body">本文</label>
          <textarea id="body" rows="6" th:field="*{body}" th:classappend="${#fields.hasErrors('body')} ? 'is-invalid'"></textarea>
          <p class="error-message" th:errors="*{body}">本文は必須です</p>
        </div>

        <button type="submit">保存する</button>
      </form>

      <p><a th:href="@{/articles}">一覧へ戻る</a></p>
    </content>
  </div>
</body>
</html>
```

**7. レイアウトにスタイルを追記（`layout.html` の `<style>` 内）**

```css
.field { margin-bottom: 16px; }
.field label { display: block; font-weight: bold; margin-bottom: 4px; }
.field input[type="text"], .field textarea { width: 100%; box-sizing: border-box; padding: 8px; border: 1px solid #ccc; border-radius: 4px; font: inherit; }
.is-invalid { border-color: #d32f2f; }
.error-message { color: #d32f2f; font-size: 0.9rem; margin: 4px 0 0; }
.alert-error { border: 1px solid #d32f2f; background: #fdecea; color: #d32f2f; border-radius: 8px; padding: 12px 16px; margin-bottom: 16px; }
.alert-error ul { margin: 8px 0 0; padding-left: 20px; }
```

**8. 動作確認**

```bash
./mvnw spring-boot:run
```

- `http://localhost:8080/articles/create` → フォームが表示される
- 空のまま送信 → 「タイトルは必須です」「本文は必須です」（2件）
- タイトルに101文字（日本語）を入れて送信 → 「タイトルは100文字以内で入力してください」。入力した101文字と本文が残る
- タイトル100文字ちょうど（日本語）→ 「記事を保存しました」
- 正常な値 → 「記事を保存しました」

#### Spring Boot と他フレームワークの対応表（バリデーション）

| 項目 | Laravel | Rails | Django | Spring Boot |
|------|---------|-------|--------|-------------|
| 検証の記述場所 | FormRequest の `rules()` | モデルの `validates` | フォームクラスのフィールド定義 | フォームクラスのフィールドのアノテーション |
| 必須 | `'required'` | `presence: true` | `CharField()` の既定 | `@NotBlank` |
| 最大文字数 | `'max:100'` | `length: { maximum: 100 }` | `CharField(max_length=100)` | `@Size(max = 100)` |
| 検証の呼び出し | 引数の型で自動 | `save` / `valid?` | `form.is_valid()` | 引数の `@Valid`（`BindingResult` で結果を受ける） |
| 許可する属性の制限 | モデルの `$fillable` | Strong Parameters | フォームのフィールド | フォームクラスのフィールド |
| 認可 | FormRequest の `authorize()` | Pundit / CanCanCan | デコレータ | Spring Security（`@PreAuthorize` など） |
| 検証済みデータ | `$request->validated()` | `article_params` | `form.cleaned_data` | `form.getTitle()` など |
| 検証失敗時の応答 | 302 リダイレクト | `render :new` | `render(..., status=422)` | `BindingResult.hasErrors()` で同じビューを返す |
| 入力値の復元 | `old('title')` | `form_with` が自動 | `{{ form.title }}` が自動 | `th:field` が自動 |
| エラーの表示 | `@error('title')` | `errors.full_messages_for` | `form.title.errors` | `th:errors="*{title}"` |
| エラーメッセージの日本語化 | `lang/ja/validation.php` | `config/locales/ja.yml` | `LANGUAGE_CODE = 'ja'` | `messages_ja.properties` + `spring.web.locale` |
