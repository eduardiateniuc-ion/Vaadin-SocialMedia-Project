package vaadin.demo.repository;

import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import vaadin.demo.model.Posts;

import java.util.List;
import java.util.Optional;

/**
 * ОПТИМИЗИРОВАННЫЙ PostRepository
 *
 * Ключевые улучшения:
 * 1. Использование FETCH JOIN для загрузки всех связей в одном запросе
 * 2. DISTINCT для избежания дублирования строк
 * 3. Сортировка на уровне БД, а не в памяти
 * 4. Минимальные запросы для операций обновления
 */
public interface PostRepository extends JpaRepository<Posts, Long> {

    /**
     * Загрузить все посты с ПОЛНОЙ информацией (комментарии, реакции, авторы)
     * В ОДНОМ запросе вместо 100+
     *
     * ВАЖНО: Используется LEFT JOIN FETCH для сохранения всех элементов
     * и DISTINCT для исключения дублей
     */
    @Query("""
        SELECT DISTINCT p
        FROM Posts p
        LEFT JOIN FETCH p.author a
        LEFT JOIN FETCH p.comments c
        LEFT JOIN FETCH c.author ca
        LEFT JOIN FETCH p.reactions r
        ORDER BY p.createdAt DESC
    """)
    List<Posts> findAllWithDetailsOrderByDate();

    /**
     * Загрузить посты отсортированные по ЛАЙКАМ (TOP)
     * Сортировка происходит в БД, не в памяти
     */
    @Query("""
        SELECT DISTINCT p
        FROM Posts p
        LEFT JOIN FETCH p.author a
        LEFT JOIN FETCH p.comments c
        LEFT JOIN FETCH c.author ca
        LEFT JOIN FETCH p.reactions r
        ORDER BY (
            SELECT COUNT(CASE WHEN pr.liked = true THEN 1 END)
            FROM p.reactions pr
        ) DESC NULLS LAST,
        p.createdAt DESC
    """)
    List<Posts> findAllWithDetailsOrderByScore();


    @Query("""
        SELECT DISTINCT p
        FROM Posts p
        LEFT JOIN FETCH p.author a
        LEFT JOIN FETCH p.comments c
        LEFT JOIN FETCH c.author ca
        LEFT JOIN FETCH p.reactions r
        ORDER BY (
            SELECT COUNT(CASE WHEN pr.liked = true THEN 1 END) +
                   COUNT(CASE WHEN pr.liked = false THEN 1 END)
            FROM p.reactions pr
        ) DESC NULLS LAST,
        p.createdAt DESC
    """)
    List<Posts> findAllWithDetailsControversial();

    @Query("""
        SELECT DISTINCT p
        FROM Posts p
        LEFT JOIN FETCH p.author a
        LEFT JOIN FETCH p.comments c
        LEFT JOIN FETCH c.author ca
        LEFT JOIN FETCH p.reactions r
        WHERE p.id IN :ids
        ORDER BY p.createdAt DESC
    """)
    List<Posts> findByIdInWithDetails(List<Long> ids);


    @Query("""
        SELECT DISTINCT p
        FROM Posts p
        LEFT JOIN FETCH p.author a
        LEFT JOIN FETCH p.comments c
        LEFT JOIN FETCH c.author ca
        LEFT JOIN FETCH p.reactions r
        WHERE p.id = :id
    """)
    Optional<Posts> findByIdWithDetails(Long id);

    /**
     * Загрузить посты ПОЛЬЗОВАТЕЛЯ с полной информацией
     * Оптимизировано для профиля
     */
    @Query("""
        SELECT DISTINCT p
        FROM Posts p
        LEFT JOIN FETCH p.author a
        LEFT JOIN FETCH p.comments c
        LEFT JOIN FETCH c.author ca
        LEFT JOIN FETCH p.reactions r
        WHERE p.author.username = :username
        ORDER BY p.createdAt DESC
    """)
    List<Posts> findByAuthorUsernameWithDetails(String username);


    @EntityGraph(attributePaths = {"author", "reactions"})
    Optional<Posts> findByIdMinimal(Long id);


    @Query("""
        SELECT p.id
        FROM Posts p
        LEFT JOIN p.reactions r
        GROUP BY p.id
        ORDER BY COALESCE(
            SUM(CASE WHEN r.liked = true THEN 1 WHEN r.liked = false THEN -1 ELSE 0 END),
            0
        ) DESC
    """)
    List<Long> findPostIdsOrderByScore();

    void removePostById(Long id);


    @Query("""
        SELECT p.id,
               COUNT(DISTINCT c.id),
               COUNT(DISTINCT CASE WHEN r.liked = true THEN r.id END),
               COUNT(DISTINCT CASE WHEN r.liked = false THEN r.id END)
        FROM Posts p
        LEFT JOIN p.comments c
        LEFT JOIN p.reactions r
        WHERE p.id IN :ids
        GROUP BY p.id
    """)
    List<Object[]> getPostStatistics(List<Long> ids);


    @Query("""
        SELECT DISTINCT p
        FROM Posts p
        LEFT JOIN FETCH p.author a
        LEFT JOIN FETCH p.comments c
        LEFT JOIN FETCH c.author ca
        LEFT JOIN FETCH p.reactions r
        ORDER BY p.createdAt DESC
        LIMIT :pageSize OFFSET :offset
    """)
    List<Posts> findAllWithDetailsPaginated(int pageSize, int offset);


    @Query("""
        SELECT DISTINCT p
        FROM Posts p
        LEFT JOIN FETCH p.author a
        LEFT JOIN FETCH p.comments c
        LEFT JOIN FETCH c.author ca
        LEFT JOIN FETCH p.reactions r
        WHERE LOWER(p.content) LIKE LOWER(CONCAT('%', :keyword, '%'))
        ORDER BY p.createdAt DESC
    """)
    List<Posts> searchPostsWithDetails(String keyword);
}