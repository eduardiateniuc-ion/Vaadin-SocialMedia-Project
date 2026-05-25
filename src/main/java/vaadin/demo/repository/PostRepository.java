package vaadin.demo.repository;

import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import vaadin.demo.model.Posts;

import java.util.List;
import java.util.Optional;

public interface PostRepository extends JpaRepository<Posts, Long> {

    @EntityGraph(attributePaths = {
            "reactions",
            "comments",
            "author",
            "comments.author"
    })
    @Query("""
        SELECT p
        FROM Posts p
        ORDER BY p.createdAt DESC
    """)
    List<Posts> findAllWithDetailsOrderByDate();



    @Query("""
        SELECT p.id
        FROM Posts p
        LEFT JOIN p.reactions r
        GROUP BY p.id
        ORDER BY COALESCE(
            SUM(
                CASE
                    WHEN r.liked = true THEN 1
                    WHEN r.liked = false THEN -1
                    ELSE 0
                END
            ),
            0
        ) DESC
    """)
    List<Long> findPostIdsOrderByScore();


    @EntityGraph(attributePaths = {
            "reactions",
            "comments",
            "author",
            "comments.author"
    })
    List<Posts> findByIdIn(List<Long> ids);


    @EntityGraph(attributePaths = {
            "reactions",
            "comments",
            "author",
            "comments.author"
    })
    @Query("""
        SELECT p
        FROM Posts p
        WHERE p.author.username = :username
        ORDER BY p.createdAt DESC
    """)
    List<Posts> findByAuthorUsernameWithDetails(String username);


    @EntityGraph(attributePaths = {
            "reactions",
            "comments",
            "author",
            "comments.author"
    })
    @Query("""
        SELECT p
        FROM Posts p
        WHERE p.id = :id
    """)
    Optional<Posts> findByIdWithDetails(Long id);


    void removePostById(Long id);

}