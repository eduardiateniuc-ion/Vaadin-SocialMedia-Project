package vaadin.demo.presenter;

import vaadin.demo.model.Posts;
import java.util.List;

public interface PostFeedView {
    void renderFeed(List<Posts> posts);
    void refreshPost(Posts post);
    void showError(String message);
    void showSuccess(String message);
}