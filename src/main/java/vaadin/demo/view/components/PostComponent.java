package vaadin.demo.view.components;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Hr;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.server.StreamResource;
import vaadin.demo.error.InputError;
import vaadin.demo.model.Comment;
import vaadin.demo.model.Posts;
import vaadin.demo.model.User;
import vaadin.demo.presenter.PostPresenter;
import vaadin.demo.view.ProfileView;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class PostComponent extends VerticalLayout {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    private final InputError inputError = new InputError();

    public PostComponent(Posts post, User currentUser, PostPresenter postPresenter, Runnable onRefresh) {
        setWidthFull();
        setSpacing(true);
        setPadding(true);
        getStyle()
                .set("background", "var(--lumo-base-color)")
                .set("border-radius", "16px")
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("box-shadow", "0 4px 20px -2px rgba(0, 0, 0, 0.04), 0 2px 8px -1px rgba(0, 0, 0, 0.02)")
                .set("margin-bottom", "1rem");

        StreamResource resource = new StreamResource(
                "avatar.png",
                () -> getClass().getResourceAsStream("/images/avatar.png")
        );

        Image avatar = new Image(resource, "avatar");
        avatar.setWidth("44px");
        avatar.setHeight("44px");
        avatar.getStyle()
                .set("border-radius", "50%")
                .set("object-fit", "cover")
                .set("border", "2px solid var(--lumo-contrast-10pct)");

        Span time = new Span(post.getCreatedAt().format(FMT));
        time.getStyle()
                .set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "var(--lumo-font-size-xs)");

        // Навигация на профиль при клике на автора
        Button authorBtn = new Button(
                post.getAuthor().getUsername(),
                e -> UI.getCurrent().navigate(ProfileView.class, post.getAuthor().getUsername())
        );
        authorBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
        authorBtn.getStyle()
                .set("font-weight", "600")
                .set("padding", "0")
                .set("color", "#4f46e5");

        VerticalLayout authorInfo = new VerticalLayout(authorBtn, time);
        authorInfo.setSpacing(false);
        authorInfo.setPadding(false);

        HorizontalLayout header = new HorizontalLayout(avatar, authorInfo);
        header.setAlignItems(Alignment.CENTER);
        header.setSpacing(true);

        Paragraph content = new Paragraph(post.getContent());
        content.getStyle()
                .set("margin", "0.5rem 0 1rem")
                .set("font-size", "var(--lumo-font-size-m)")
                .set("line-height", "1.6")
                .set("color", "var(--lumo-body-text-color)");

        long likes = post.getLikes();
        long dislikes = post.getDislikes();

        Button likeBtn = new Button(
                String.valueOf(likes),
                VaadinIcon.THUMBS_UP.create(),
                e -> {
                    postPresenter.react(post.getId(), currentUser.getUsername(), true);
                    onRefresh.run();
                }
        );
        likeBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_SUCCESS);
        likeBtn.getStyle().set("border-radius", "20px").set("font-weight", "600");

        Button dislikeBtn = new Button(
                String.valueOf(dislikes),
                VaadinIcon.THUMBS_DOWN.create(),
                e -> {
                    postPresenter.react(post.getId(), currentUser.getUsername(), false);
                    onRefresh.run();
                }
        );
        dislikeBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
        dislikeBtn.getStyle().set("border-radius", "20px").set("font-weight", "600");

        Span score = new Span("Score: " + (likes - dislikes));
        score.getStyle()
                .set("color", (likes - dislikes) >= 0 ? "var(--lumo-success-text-color)" : "var(--lumo-error-text-color)")
                .set("font-size", "var(--lumo-font-size-s)")
                .set("font-weight", "700")
                .set("align-self", "center");

        VerticalLayout commentsSection = buildCommentsSection(post, currentUser, postPresenter, onRefresh);

        // Права доступа
        boolean isPostAuthor = currentUser.getId().equals(post.getAuthor().getId());
        boolean isAdmin = currentUser.getRole() == User.Role.ADMIN || currentUser.getRole() == User.Role.SUPER_ADMIN;

        HorizontalLayout reactions;

        if (isPostAuthor || isAdmin) {
            Button deletePostBtn = new Button(VaadinIcon.TRASH.create(), e -> {
                postPresenter.removePost(post.getId());
                onRefresh.run();
            });
            deletePostBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
            deletePostBtn.getStyle().set("border-radius", "8px");

            HorizontalLayout actionButtons = new HorizontalLayout(likeBtn, dislikeBtn, score);

            // Редактировать пост может только его автор
            if (isPostAuthor) {
                Button updateButton = new Button(VaadinIcon.EDIT.create());
                updateButton.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY);
                updateButton.getStyle().set("border-radius", "8px");

                updateButton.addClickListener(e -> {
                    TextArea editField = new TextArea();
                    editField.setValue(post.getContent());
                    editField.setWidthFull();
                    editField.setMaxLength(500);
                    editField.getStyle().set("border-radius", "8px");

                    Button saveBtn = new Button(VaadinIcon.CHECK.create(), ev -> {
                        String editContent = editField.getValue();
                        if (inputError.postFieldValidation(editContent)) {
                            postPresenter.updatePost(post.getId(), editContent);
                            onRefresh.run();
                        }
                    });
                    saveBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_SUCCESS);
                    saveBtn.getStyle().set("border-radius", "8px");

                    Button cancelBtn = new Button(VaadinIcon.CLOSE.create(), ev -> onRefresh.run());
                    cancelBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
                    cancelBtn.getStyle().set("border-radius", "8px");

                    HorizontalLayout editActions = new HorizontalLayout(saveBtn, cancelBtn);
                    editActions.setSpacing(true);

                    removeAll();
                    add(header, editField, editActions, new Hr(), commentsSection);
                });

                actionButtons.add(updateButton);
            }

            actionButtons.add(deletePostBtn);
            reactions = actionButtons;
        } else {
            reactions = new HorizontalLayout(likeBtn, dislikeBtn, score);
        }

        reactions.setAlignItems(Alignment.CENTER);
        reactions.setSpacing(true);

        add(header, content, reactions, new Hr(), commentsSection);
    }

    private VerticalLayout buildCommentsSection(Posts post, User currentUser, PostPresenter postPresenter, Runnable onRefresh) {
        VerticalLayout section = new VerticalLayout();
        section.setSpacing(true);
        section.setPadding(false);
        section.setWidthFull();

        List<Comment> comments = postPresenter.getComments(post);

        VerticalLayout commentsList = new VerticalLayout();
        commentsList.setSpacing(true);
        commentsList.setPadding(false);
        commentsList.getStyle()
                .set("background", "#f1f5f9")
                .set("border-radius", "12px")
                .set("padding", "0.75rem")
                .set("margin-bottom", "0.5rem");

        boolean hasMore = comments.size() > 3;
        List<Comment> visible = hasMore ? comments.subList(comments.size() - 3, comments.size()) : comments;

        if (hasMore) {
            Button showAll = new Button("Show all " + comments.size() + " comments", e -> {
                commentsList.removeAll();
                comments.forEach(c -> commentsList.add(buildCommentRow(post, c, currentUser, postPresenter, onRefresh)));
                ((Button) e.getSource()).setVisible(false);
            });
            showAll.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
            showAll.getStyle().set("font-weight", "600").set("color", "#4f46e5");
            section.add(showAll);
        }

        if (visible.isEmpty()) {
            Span noComments = new Span("No comments yet.");
            noComments.getStyle()
                    .set("color", "var(--lumo-secondary-text-color)")
                    .set("font-size", "var(--lumo-font-size-s)")
                    .set("font-style", "italic")
                    .set("padding", "0.25rem");
            commentsList.add(noComments);
        } else {
            visible.forEach(c -> commentsList.add(buildCommentRow(post, c, currentUser, postPresenter, onRefresh)));
        }
        section.add(commentsList);

        TextField input = new TextField();
        input.setPlaceholder("Write a reply...");
        input.setWidthFull();
        input.setMaxLength(300);
        input.getStyle().set("border-radius", "8px");

        Button send = new Button(new Icon(VaadinIcon.PAPERPLANE), e -> {
            String content = input.getValue();
            if (inputError.commentFieldValidation(content)) {
                postPresenter.addComment(post.getId(), content, currentUser.getUsername());
                input.clear();
                onRefresh.run();
            }
        });
        send.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY);
        send.getStyle()
                .set("background", "linear-gradient(135deg, #4f46e5 0%, #7c3aed 100%)")
                .set("color", "white")
                .set("border-radius", "8px");

        HorizontalLayout inputRow = new HorizontalLayout(input, send);
        inputRow.setWidthFull();
        inputRow.setAlignItems(Alignment.BASELINE);
        inputRow.setSpacing(true);
        inputRow.expand(input);

        section.add(inputRow);
        return section;
    }

    private HorizontalLayout buildCommentRow(Posts post, Comment comment, User currentUser, PostPresenter postPresenter, Runnable onRefresh) {
        Span author = new Span(comment.getAuthor().getUsername());
        author.getStyle()
                .set("font-weight", "700")
                .set("font-size", "var(--lumo-font-size-s)")
                .set("color", "#1e293b");

        Span time = new Span(" · " + comment.getCreatedAt().format(FMT));
        time.getStyle()
                .set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "var(--lumo-font-size-xs)");

        HorizontalLayout commentHeader = new HorizontalLayout(author, time);
        commentHeader.setSpacing(false);
        commentHeader.setPadding(false);

        Span text = new Span(comment.getContent());
        text.getStyle()
                .set("font-size", "var(--lumo-font-size-s)")
                .set("color", "var(--lumo-body-text-color)");

        VerticalLayout contentCol = new VerticalLayout(commentHeader, text);
        contentCol.setSpacing(false);
        contentCol.setPadding(false);

        HorizontalLayout row = new HorizontalLayout();
        row.setWidthFull();
        row.setAlignItems(Alignment.CENTER);
        row.getStyle()
                .set("padding", "0.5rem")
                .set("background", "var(--lumo-base-color)")
                .set("border-radius", "8px")
                .set("margin-bottom", "0.25rem")
                .set("box-shadow", "0 1px 3px rgba(0,0,0,0.02)");
        row.add(contentCol);

        boolean isCommentAuthor = currentUser.getId().equals(comment.getAuthor().getId());
        boolean isAdmin = currentUser.getRole() == User.Role.ADMIN || currentUser.getRole() == User.Role.SUPER_ADMIN;

        if (isCommentAuthor || isAdmin) {
            Button removeComment = new Button(VaadinIcon.TRASH.create(), e -> {
                postPresenter.removeComment(comment.getId());
                onRefresh.run();
            });
            removeComment.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
            removeComment.getStyle().set("border-radius", "6px");

            HorizontalLayout commentActions = new HorizontalLayout();
            commentActions.setSpacing(true);

            // Редактировать комментарий может только его автор
            if (isCommentAuthor) {
                Button updateButton = new Button(VaadinIcon.EDIT.create());
                updateButton.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY);
                updateButton.getStyle().set("border-radius", "6px");

                updateButton.addClickListener(e -> {
                    TextField editField = new TextField();
                    editField.setValue(comment.getContent());
                    editField.setWidthFull();
                    editField.setMaxLength(300);
                    editField.getStyle().set("border-radius", "6px");

                    Button saveBtn = new Button(VaadinIcon.CHECK.create(), ev -> {
                        String editContent = editField.getValue();
                        if (inputError.commentFieldValidation(editContent)) {
                            postPresenter.updateCommentById(comment.getId(), editContent);
                            onRefresh.run();
                        }
                    });
                    saveBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_SUCCESS);
                    saveBtn.getStyle().set("border-radius", "6px");

                    Button cancelBtn = new Button(VaadinIcon.CLOSE.create(), ev -> onRefresh.run());
                    cancelBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
                    cancelBtn.getStyle().set("border-radius", "6px");

                    row.removeAll();
                    row.add(editField, saveBtn, cancelBtn);
                });
                commentActions.add(updateButton);
            }

            commentActions.add(removeComment);
            row.add(commentActions);
        }

        return row;
    }
}