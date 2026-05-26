package vaadin.demo.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import org.springframework.security.core.context.SecurityContextHolder;
import vaadin.demo.error.InputError;
import vaadin.demo.model.Posts;
import vaadin.demo.model.User;
import vaadin.demo.presenter.PostFeedView;
import vaadin.demo.presenter.PostPresenter;
import vaadin.demo.presenter.UserPresenter;
import vaadin.demo.view.components.PostComponent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Route(value = "feed", layout = MainLayout.class)
@PermitAll
public class FeedView extends VerticalLayout implements PostFeedView {

    private final PostPresenter presenter;
    private final String currentUsername;
    private final VerticalLayout feedContainer = new VerticalLayout();

    private final Map<Long, PostComponent> postCards = new HashMap<>();
    private final UserPresenter userPresenter;
    private final InputError inputError = new InputError();

    private User currentUser;
    private PostPresenter.SortMode currentSort = PostPresenter.SortMode.NEW;

    public FeedView(PostPresenter presenter, UserPresenter userPresenter) {
        this.presenter = presenter;
        this.userPresenter = userPresenter;
        presenter.setView(this);

        currentUsername = SecurityContextHolder.getContext()
                .getAuthentication().getName();

        userPresenter.getAuthorByUsername(currentUsername).ifPresent(user -> this.currentUser = user);

        setSizeFull();
        setPadding(true);
        setSpacing(true);
        setDefaultHorizontalComponentAlignment(Alignment.CENTER);
        getStyle().set("background", "#f8fafc");

        add(buildComposeBox(), buildSortTabs(), buildFeedWrapper());
        presenter.loadFeed(currentSort);
    }

    private VerticalLayout buildComposeBox() {
        TextArea area = new TextArea();
        area.setPlaceholder("What's on your mind today?");
        area.setWidthFull();
        area.setMaxLength(2000);
        area.getStyle()
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("background", "var(--lumo-contrast-5pct)")
                .set("border-radius", "8px")
                .set("padding", "0.25rem")
                .set("font-family", "var(--lumo-font-family)");

        Button publish = new Button(
                "Publish",
                VaadinIcon.PAPERPLANE.create(),
                e -> {
                    String content = area.getValue();
                    if (inputError.postFieldValidation(content)) {
                        presenter.createPost(content, currentUsername);
                        area.clear();
                    }
                }
        );

        publish.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        publish.addClassName("smooth-transition"); // Плавный переход
        publish.getStyle()
                .set("background", "linear-gradient(135deg, #4f46e5 0%, #7c3aed 100%)")
                .set("color", "white")
                .set("border-radius", "8px")
                .set("font-weight", "600");

        HorizontalLayout actions = new HorizontalLayout(publish);
        actions.setJustifyContentMode(JustifyContentMode.END);
        actions.setWidthFull();

        VerticalLayout box = new VerticalLayout(area, actions);
        box.setWidthFull();
        box.setMaxWidth("720px");
        box.setPadding(true);
        box.setSpacing(true);
        box.getStyle()
                .set("background", "var(--lumo-base-color)")
                .set("border-radius", "16px")
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("box-shadow", "0 10px 15px -3px rgba(0,0,0,0.05), 0 4px 6px -2px rgba(0,0,0,0.02)")
                .set("margin-top", "1rem");
        return box;
    }

    private Tabs buildSortTabs() {
        Tab newTab  = new Tab(new Icon(VaadinIcon.CLOCK), new Span("New"));
        Tab topTab  = new Tab(new Icon(VaadinIcon.TRENDING_UP), new Span("Top Score"));
        Tab hotTab  = new Tab(new Icon(VaadinIcon.FIRE), new Span("Controversial"));

        Tabs tabs = new Tabs(newTab, topTab, hotTab);
        tabs.setMaxWidth("720px");
        tabs.setWidthFull();
        tabs.getStyle()
                .set("border-bottom", "1px solid var(--lumo-contrast-10pct)")
                .set("margin-bottom", "0.5rem");

        tabs.addSelectedChangeListener(e -> {
            currentSort = switch (tabs.getSelectedIndex()) {
                case 1  -> PostPresenter.SortMode.TOP;
                case 2  -> PostPresenter.SortMode.CONTROVERSIAL;
                default -> PostPresenter.SortMode.NEW;
            };
            presenter.loadFeed(currentSort);
        });
        return tabs;
    }

    private Div buildFeedWrapper() {
        feedContainer.setWidthFull();
        feedContainer.setMaxWidth("720px");
        feedContainer.setPadding(false);
        feedContainer.setSpacing(true);

        Div wrapper = new Div(feedContainer);
        wrapper.setWidthFull();
        wrapper.getStyle()
                .set("display", "flex")
                .set("justify-content", "center")
                .set("padding-bottom", "3rem");

        return wrapper;
    }

    /**
     * Рендеринг ленты постов
     *
     * ОПТИМИЗИРОВАНО: Вместо полной перезагрузки используем refreshSinglePost()
     * для обновления только нужного поста
     */
    @Override
    public void renderFeed(List<Posts> posts) {
        postCards.clear();
        feedContainer.removeAll();
        posts.forEach(post -> {
            // Вместо presenter.loadFeed() вызываем refreshSinglePost(postId)
            PostComponent card = new PostComponent(
                    post,
                    currentUser,
                    presenter,
                    () -> refreshSinglePost(post.getId())
            );
            postCards.put(post.getId(), card);
            feedContainer.add(card);
        });
    }

    /**
     * Полная перезагрузка ленты (используется при сортировке)
     */
    @Override
    public void refreshPost(Posts post) {
        presenter.loadFeed(currentSort);
    }


    private void refreshSinglePost(Long postId) {

        presenter.getPostById(postId).ifPresent(updatedPost -> {
            PostComponent newCard = new PostComponent(
                    updatedPost,
                    currentUser,
                    presenter,
                    () -> refreshSinglePost(postId)
            );

            PostComponent oldCard = postCards.get(postId);

            if (oldCard != null) {
                int index = feedContainer.indexOf(oldCard);
                feedContainer.remove(oldCard);
                feedContainer.addComponentAtIndex(index, newCard);
                postCards.put(postId, newCard);
            }
        });
    }

    @Override
    public void showError(String message) {
        Notification n = Notification.show(message, 3000, Notification.Position.MIDDLE);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    @Override
    public void showSuccess(String message) {
        Notification n = Notification.show(message, 3000, Notification.Position.MIDDLE);
        n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }
}