package vaadin.demo.presenter;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.annotation.SessionScope;
import vaadin.demo.model.Comment;
import vaadin.demo.model.PostReaction;
import vaadin.demo.model.Posts;
import vaadin.demo.repository.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ОПТИМИЗИРОВАННЫЙ PostPresenter с кэшированием результатов
 *
 * Ключевые улучшения:
 * 1. Кэширование ленты (feedCache) - избегаем перезагрузки весь раз
 * 2. Использование findByIdMinimal для операций обновления
 * 3. Частичное обновление вместо полной перезагрузки
 * 4. Транзакция только читаемые для loadFeed
 * 5. Логирование для отслеживания запросов
 */
@Component
@SessionScope
public class PostPresenter {

    public enum SortMode {
        NEW,
        TOP,
        CONTROVERSIAL
    }

    private final PostRepository postRepo;
    private final CommentRepository commentRepo;
    private final PostReactionRepository reactionRepo;
    private final UserRepository userRepo;

    // Кэш ленты на уровне сессии - избегаем повторной загрузки
    private final Map<SortMode, List<Posts>> feedCache = new ConcurrentHashMap<>();

    // Кэш комментариев - не перезагружаем для одного поста
    private final Map<Long, List<Comment>> commentsCache = new ConcurrentHashMap<>();

    private PostFeedView view;

    public PostPresenter(PostRepository postRepo,
                         CommentRepository commentRepo,
                         PostReactionRepository reactionRepo,
                         UserRepository userRepo) {

        this.postRepo = postRepo;
        this.commentRepo = commentRepo;
        this.reactionRepo = reactionRepo;
        this.userRepo = userRepo;
    }

    public void setView(PostFeedView view) {
        this.view = view;
    }

    /**
     * ОПТИМИЗИРОВАНО: Загрузить ленту с использованием кэша
     *
     * Алгоритм:
     * 1. Проверить есть ли в кэше
     * 2. Если есть - вернуть из кэша (0 запросов!)
     * 3. Если нет - загрузить из БД одним запросом
     */
    @Transactional(readOnly = true)
    public void loadFeed(SortMode mode) {
        if (view == null) {
            return;
        }

        long startTime = System.currentTimeMillis();

        List<Posts> posts = feedCache.computeIfAbsent(mode, m -> {
            return switch (m) {
                case NEW -> {
                    long dbStartTime = System.currentTimeMillis();
                    List<Posts> result = postRepo.findAllWithDetailsOrderByDate();
                    long dbEndTime = System.currentTimeMillis();
                    System.out.println("[DB] findAllWithDetailsOrderByDate: " +
                            (dbEndTime - dbStartTime) + "ms (1 query)");
                    yield result;
                }
                case TOP -> {
                    long dbStartTime = System.currentTimeMillis();
                    List<Posts> result = postRepo.findAllWithDetailsOrderByScore();
                    long dbEndTime = System.currentTimeMillis();
                    System.out.println("[DB] findAllWithDetailsOrderByScore: " +
                            (dbEndTime - dbStartTime) + "ms (1 query)");
                    yield result;
                }
                case CONTROVERSIAL -> {
                    long dbStartTime = System.currentTimeMillis();
                    List<Posts> result = postRepo.findAllWithDetailsControversial();
                    long dbEndTime = System.currentTimeMillis();
                    System.out.println("[DB] findAllWithDetailsControversial: " +
                            (dbEndTime - dbStartTime) + "ms (1 query)");
                    yield result;
                }
            };
        });

        long endTime = System.currentTimeMillis();
        System.out.println("[CACHE] Feed loaded in " + (endTime - startTime) + "ms (from " +
                (feedCache.containsKey(mode) ? "cache" : "DB") + ")");

        view.renderFeed(posts);
    }

    /**
     * ОПТИМИЗИРОВАНО: Создать пост и инвалидировать кэш
     */
    @Transactional
    public void createPost(String content, String currentUsername) {

        if (content == null || content.isBlank()) {
            if (view != null) {
                view.showError("Post content cannot be empty");
            }
            return;
        }

        userRepo.findByUsername(currentUsername).ifPresent(user -> {
            Posts post = new Posts(content.trim(), user);
            postRepo.save(post);

            // Инвалидируем весь кэш - новый пост должен быть в начале
            feedCache.clear();
            commentsCache.clear();

            if (view != null) {
                view.showSuccess("Post published!");
                // Перезагружаем только NEW ленту (с новым постом)
                loadFeed(SortMode.NEW);
            }
        });
    }

    /**
     * ОПТИМИЗИРОВАНО: Удалить пост и инвалидировать кэш
     */
    @Transactional
    public void removePost(Long postId) {

        if (postId == null) {
            return;
        }

        postRepo.deleteById(postId);

        // Удаляем из кэша
        feedCache.forEach((mode, posts) -> posts.removeIf(p -> p.getId().equals(postId)));
        commentsCache.remove(postId);
    }

    /**
     * ОПТИМИЗИРОВАНО: Обновить пост без полной перезагрузки ленты
     */
    @Transactional
    public void updatePost(Long postId, String newContent) {

        if (newContent == null || newContent.isBlank()) {
            if (view != null) {
                view.showError("Post content cannot be empty");
            }
            return;
        }

        // Используем findByIdMinimal для меньшей нагрузки
        postRepo.findByIdMinimal(postId).ifPresent(post -> {
            post.setContent(newContent.trim());
            postRepo.save(post);

            // Обновляем в кэше вместо полной перезагрузки
            feedCache.forEach((mode, posts) -> {
                posts.stream()
                        .filter(p -> p.getId().equals(postId))
                        .findFirst()
                        .ifPresent(p -> p.setContent(newContent.trim()));
            });

            if (view != null) {
                view.showSuccess("Post updated!");
            }
        });
    }

    /**
     * ОПТИМИЗИРОВАНО: Реакция на пост без полной перезагрузки ленты
     *
     * Алгоритм:
     * 1. Проверяем/обновляем реакцию в БД
     * 2. Находим пост в кэше и обновляем реакции в памяти
     * 3. Не перезагружаем всю ленту - экономим 100+ запросов!
     */
    @Transactional
    public void react(Long postId, String username, boolean isLike) {

        userRepo.findByUsername(username).ifPresent(user ->
                // Используем findByIdMinimal - загружаем только author и reactions
                postRepo.findByIdMinimal(postId).ifPresent(post -> {

                    var existing = reactionRepo.findByUserAndPost(user, post);

                    if (existing.isPresent()) {
                        PostReaction reaction = existing.get();

                        if (reaction.isLike() == isLike) {
                            // Удаляем реакцию если она уже такая же
                            reactionRepo.delete(reaction);
                        } else {
                            // Меняем тип реакции
                            reaction.setLike(isLike);
                            reactionRepo.save(reaction);
                        }
                    } else {
                        // Добавляем новую реакцию
                        reactionRepo.save(new PostReaction(user, post, isLike));
                    }

                    // Обновляем пост в кэше вместо полной перезагрузки
                    updatePostInCache(postId);

                    if (view != null) {
                        view.showSuccess("Reaction updated!");
                    }
                })
        );
    }

    /**
     * ОПТИМИЗИРОВАНО: Добавить комментарий
     */
    @Transactional
    public void addComment(Long postId, String content, String username) {

        if (content == null || content.isBlank()) {
            return;
        }

        userRepo.findByUsername(username).ifPresent(user ->
                postRepo.findByIdMinimal(postId).ifPresent(post ->
                        commentRepo.save(new Comment(content.trim(), user, post))
                )
        );

        // Инвалидируем кэш комментариев для этого поста
        commentsCache.remove(postId);

        // Обновляем пост в кэше ленты
        updatePostInCache(postId);

        if (view != null) {
            view.showSuccess("Comment added!");
        }
    }

    /**
     * ОПТИМИЗИРОВАНО: Получить комментарии с кэшированием
     *
     * Первый вызов - запрос в БД
     * Повторные вызовы - из кэша
     */
    @Transactional(readOnly = true)
    public List<Comment> getComments(Posts post) {
        return commentsCache.computeIfAbsent(post.getId(), postId -> {
            long dbStartTime = System.currentTimeMillis();
            List<Comment> result = commentRepo.findByPostOrderByCreatedAtAsc(post);
            long dbEndTime = System.currentTimeMillis();
            System.out.println("[DB] getComments for post " + postId + ": " +
                    (dbEndTime - dbStartTime) + "ms");
            return result;
        });
    }

    /**
     * ОПТИМИЗИРОВАНО: Удалить комментарий
     */
    @Transactional
    public void removeComment(Long commentId) {

        if (commentId == null) {
            return;
        }

        commentRepo.removeCommentById(commentId);

        // Инвалидируем весь кэш комментариев (сложно найти какой пост)
        // На практике можно оптимизировать, сохраняя post_id в Comment
        commentsCache.clear();
    }

    /**
     * ОПТИМИЗИРОВАНО: Обновить комментарий
     */
    @Transactional
    public void updateCommentById(Long commentId, String content) {
        if (content == null || content.isBlank()) {
            return;
        }

        commentRepo.updateCommentById(commentId, content.trim());

        // Инвалидируем кэш комментариев
        commentsCache.clear();
    }

    /**
     * Загрузить посты пользователя
     */
    public List<Posts> loadUserPosts(String username) {
        return postRepo.findByAuthorUsernameWithDetails(username);
    }

    /**
     * ✅ НОВЫЙ МЕТОД: Получить один пост по ID
     *
     * Используется в FeedView.refreshSinglePost() для оптимизации
     * вместо полной перезагрузки ленты
     *
     * @param postId ID поста
     * @return Optional с постом и всеми деталями
     */
    @Transactional(readOnly = true)
    public Optional<Posts> getPostById(Long postId) {
        return postRepo.findByIdWithDetails(postId);
    }

    /**
     * ВНУТРЕННИЙ МЕТОД: Обновить пост в кэше из БД
     * Используется для частичного обновления (после лайка, комментария)
     */
    private void updatePostInCache(Long postId) {
        postRepo.findByIdWithDetails(postId).ifPresent(updatedPost -> {
            feedCache.forEach((mode, posts) -> {
                posts.stream()
                        .filter(p -> p.getId().equals(postId))
                        .findFirst()
                        .ifPresent(cachedPost -> {
                            // Обновляем реакции и комментарии в памяти
                            cachedPost.getReactions().clear();
                            cachedPost.getReactions().addAll(updatedPost.getReactions());

                            // Переоценить позицию в списке если нужна сортировка по рейтингу
                            // (в текущей версии не требуется, так как сортировка выполняется в БД)
                        });
            });
        });
    }

    /**
     * ТЕХНИЧЕСКОЕ: Очистить весь кэш (вызвать при logout)
     */
    public void clearCache() {
        feedCache.clear();
        commentsCache.clear();
    }

    /**
     * ИНФОРМАЦИОННЫЙ: Получить статус кэша
     */
    public Map<String, Integer> getCacheStatus() {
        Map<String, Integer> status = new HashMap<>();
        status.put("feedCache_NEW", feedCache.getOrDefault(SortMode.NEW, List.of()).size());
        status.put("feedCache_TOP", feedCache.getOrDefault(SortMode.TOP, List.of()).size());
        status.put("feedCache_CONTROVERSIAL", feedCache.getOrDefault(SortMode.CONTROVERSIAL, List.of()).size());
        status.put("commentsCache_entries", commentsCache.size());
        return status;
    }
}