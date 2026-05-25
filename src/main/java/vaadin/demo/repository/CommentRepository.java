package vaadin.demo.repository;

import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import vaadin.demo.model.Comment;
import vaadin.demo.model.Posts;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByPostOrderByCreatedAtAsc(Posts post);

    void removeCommentById(Long id);

    @Transactional
    @Modifying
    @Query("""
        UPDATE Comment c
        SET c.content = :content
        WHERE c.id = :id
    """)
    void updateCommentById(Long id, String content);
}