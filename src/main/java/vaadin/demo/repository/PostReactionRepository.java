package vaadin.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vaadin.demo.model.Posts;
import vaadin.demo.model.PostReaction;
import vaadin.demo.model.User;
import java.util.Optional;

public interface PostReactionRepository extends JpaRepository<PostReaction, Long> {
    Optional<PostReaction> findByUserAndPost(User user, Posts post);
}
