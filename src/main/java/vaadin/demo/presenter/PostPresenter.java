package vaadin.demo.presenter;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.annotation.SessionScope;
import vaadin.demo.model.Comment;
import vaadin.demo.model.PostReaction;
import vaadin.demo.model.Posts;
import vaadin.demo.repository.*;

import java.util.Comparator;
import java.util.List;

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

    @Transactional(readOnly = true)
    public void loadFeed(SortMode mode) {
        // Защита от null view
        if (view == null) {
            return;
        }

        List<Posts> posts = switch (mode) {

            case NEW -> postRepo.findAllWithDetailsOrderByDate();

            case TOP -> {

                List<Long> ids = postRepo.findPostIdsOrderByScore();

                List<Posts> loadedPosts = postRepo.findByIdIn(ids);

                loadedPosts.sort(
                        Comparator.comparingInt(
                                p -> ids.indexOf(p.getId())
                        )
                );

                yield loadedPosts;
            }

            case CONTROVERSIAL -> postRepo.findAllWithDetailsOrderByDate()
                    .stream()
                    .sorted((a, b) -> Long.compare(
                            b.getLikes() + b.getDislikes(),
                            a.getLikes() + a.getDislikes()
                    ))
                    .toList();
        };

        view.renderFeed(posts);
    }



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

            if (view != null) {
                view.showSuccess("Post published!");
            }
        });

        if (view != null) {
            loadFeed(SortMode.NEW);
        }
    }


    @Transactional
    public void removePost(Long postId) {

        if (postId == null) {
            return;
        }

        postRepo.deleteById(postId);
    }

    @Transactional
    public void updatePost(Long postId, String newContent) {

        if (newContent == null || newContent.isBlank()) {
            if (view != null) {
                view.showError("Post content cannot be empty");
            }
            return;
        }

        postRepo.findById(postId).ifPresent(post -> {
            post.setContent(newContent.trim());
            postRepo.save(post);

            if (view != null) {
                view.showSuccess("Post updated!");
            }
        });
    }


    @Transactional
    public void react(Long postId,
                      String username,
                      boolean isLike) {

        userRepo.findByUsername(username).ifPresent(user ->

                postRepo.findById(postId).ifPresent(post -> {

                    var existing =
                            reactionRepo.findByUserAndPost(user, post);

                    if (existing.isPresent()) {

                        PostReaction reaction = existing.get();

                        if (reaction.isLike() == isLike) {

                            reactionRepo.delete(reaction);

                        } else {

                            reaction.setLike(isLike);

                            reactionRepo.save(reaction);
                        }

                    } else {

                        reactionRepo.save(
                                new PostReaction(user, post, isLike)
                        );
                    }
                })
        );

        postRepo.findByIdWithDetails(postId)
                .ifPresent(p -> {
                    if (view != null) {
                        view.refreshPost(p);
                    }
                });
    }

    @Transactional
    public void addComment(Long postId,
                           String content,
                           String username) {

        if (content == null || content.isBlank()) {
            return;
        }

        userRepo.findByUsername(username).ifPresent(user ->

                postRepo.findById(postId).ifPresent(post ->

                        commentRepo.save(
                                new Comment(
                                        content.trim(),
                                        user,
                                        post
                                )
                        )
                )
        );

        postRepo.findByIdWithDetails(postId)
                .ifPresent(p -> {
                    if (view != null) {
                        view.refreshPost(p);
                    }
                });
    }

    @Transactional
    public void removeComment(Long commentId) {

        if (commentId == null) {
            return;
        }

        commentRepo.removeCommentById(commentId);
    }

    @Transactional(readOnly = true)
    public List<Comment> getComments(Posts post) {
        return commentRepo.findByPostOrderByCreatedAtAsc(post);
    }

    @Transactional
    public void updateCommentById(Long commentId, String content) {
        if (content == null || content.isBlank()) {
            return;
        }

        commentRepo.updateCommentById(commentId, content.trim());
    }

    public List<Posts> loadUserPosts(String username) {
        return postRepo
                .findByAuthorUsernameWithDetails(username);
    }
}