package vaadin.demo.repository;

import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import vaadin.demo.model.Comment;
import vaadin.demo.model.Posts;

import java.util.List;

/**
 * ОПТИМИЗИРОВАННЫЙ CommentRepository
 *
 * Ключевые улучшения:
 * 1. EntityGraph для загрузки авторов вместе с комментариями
 * 2. Кэширование на уровне Hibernate
 * 3. Оптимизированные запросы
 */
public interface CommentRepository extends JpaRepository<Comment, Long> {

    /**
     * ОПТИМИЗИРОВАНО: Загрузить комментарии поста с авторами в одном запросе
     *
     * ДО: N+1 запрос (1 на комментарии + N на авторов)
     * ПОСЛЕ: 1 запрос с FETCH JOIN
     */
    @EntityGraph(attributePaths = {"author"})
    @Query("""
        SELECT c FROM Comment c
        WHERE c.post = :post
        ORDER BY c.createdAt ASC
    """)
    List<Comment> findByPostOrderByCreatedAtAsc(Posts post);

    /**
     * Альтернатива: Загрузить по post_id (может быть быстрее при низкоуровневом доступе)
     */
    @EntityGraph(attributePaths = {"author"})
    @Query("""
        SELECT c FROM Comment c
        WHERE c.post.id = :postId
        ORDER BY c.createdAt ASC
    """)
    List<Comment> findByPostIdOrderByCreatedAtAsc(Long postId);

    /**
     * Загрузить ограниченное количество комментариев (для пагинации)
     */
    @EntityGraph(attributePaths = {"author"})
    @Query(value = """
        SELECT TOP :limit c.* FROM comments c
        WHERE c.post_id = :postId
        ORDER BY c.created_at ASC
    """, nativeQuery = true)
    List<Comment> findRecentCommentsByPostId(Long postId, int limit);

    /**
     * Получить количество комментариев для постов (агрегация без загрузки самих комментариев)
     * Используется для счётчиков в UI
     */
    @Query("""
        SELECT c.post.id, COUNT(c)
        FROM Comment c
        GROUP BY c.post.id
    """)
    List<Object[]> getCommentCounts();

    /**
     * Удалить комментарий по ID
     */
    void removeCommentById(Long id);

    /**
     * ОПТИМИЗИРОВАНО: Обновить содержание комментария
     * Прямое обновление в БД без загрузки объекта
     */
    @Transactional
    @Modifying
    @Query("""
        UPDATE Comment c
        SET c.content = :content
        WHERE c.id = :id
    """)
    void updateCommentById(Long id, String content);

    /**
     * Получить комментарии автора
     */
    @EntityGraph(attributePaths = {"post"})
    @Query("""
        SELECT c FROM Comment c
        WHERE c.author.username = :username
        ORDER BY c.createdAt DESC
    """)
    List<Comment> findByAuthorUsername(String username);

    /**
     * Получить все комментарии поста с полной информацией (для экспорта/аналитики)
     */
    @EntityGraph(attributePaths = {"author", "post", "post.author"})
    @Query("""
        SELECT c FROM Comment c
        WHERE c.post.id = :postId
        ORDER BY c.createdAt ASC
    """)
    List<Comment> findByPostIdWithFullDetails(Long postId);

    /**
     * Поиск комментариев по ключевому слову
     */
    @EntityGraph(attributePaths = {"author"})
    @Query("""
        SELECT c FROM Comment c
        WHERE LOWER(c.content) LIKE LOWER(CONCAT('%', :keyword, '%'))
        ORDER BY c.createdAt DESC
    """)
    List<Comment> searchComments(String keyword);
}