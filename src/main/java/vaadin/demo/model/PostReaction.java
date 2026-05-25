package vaadin.demo.model;


import jakarta.persistence.*;

@Entity
@Table(name = "post_reactions",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "post_id"}))
public class PostReaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private boolean liked;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id")
    private Posts post;

    public PostReaction() {}

    public PostReaction(User user, Posts post, boolean like) {
        this.user = user;
        this.post = post;
        this.liked = like;
    }

    public Long getId() { return id; }
    public boolean isLike() { return liked; }
    public void setLike(boolean like) { this.liked = like; }
    public User getUser() { return user; }
    public Posts getPost() { return post; }
}
