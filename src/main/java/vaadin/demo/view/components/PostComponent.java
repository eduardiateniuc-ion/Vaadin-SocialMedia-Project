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

/**
 * ОПТИМИЗИРОВАННЫЙ PostComponent
 *
 * Ключевые улучшения:
 * 1. Локальное обновление лайков без перезагрузки ленты
 * 2. Локальное обновление комментариев без перезагрузки ленты
 * 3. Плавные анимации при удалении
 * 4. Минимум запросов к БД
 */
public class PostComponent extends VerticalLayout {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    private final InputError inputError = new InputError();

    // Сохраняем ссылки на элементы UI для обновления
    private Button likeBtn;
    private Button dislikeBtn;
    private Span score;
    private VerticalLayout commentsList;

    public PostComponent(Posts post, User currentUser, PostPresenter postPresenter, Runnable onRefresh) {
        setWidthFull();
        setSpacing(true);
        setPadding(true);
        getStyle()
                .set("background", "var(--lumo-base-color)")
                .set("border-radius", "16px")
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("box-shadow", "0 4px 20px -2px rgba(0, 0, 0, 0.04), 0 2px 8px -1px rgba(0, 0, 0, 0.02)")
                .set("margin-bottom", "1rem")
                .set("transition", "all 0.2s ease");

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

        // ✅ ИСПРАВЛЕНО: Инициализируем поля как свойства класса
        this.likeBtn = new Button(
                String.valueOf(likes),
                VaadinIcon.THUMBS_UP.create()
        );
        this.likeBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_SUCCESS);
        this.likeBtn.getStyle().set("border-radius", "20px").set("font-weight", "600");

        this.dislikeBtn = new Button(
                String.valueOf(dislikes),
                VaadinIcon.THUMBS_DOWN.create()
        );
        this.dislikeBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
        this.dislikeBtn.getStyle().set("border-radius", "20px").set("font-weight", "600");

        this.score = new Span("Score: " + (likes - dislikes));
        this.score.getStyle()
                .set("color", (likes - dislikes) >= 0 ? "var(--lumo-success-text-color)" : "var(--lumo-error-text-color)")
                .set("font-size", "var(--lumo-font-size-s)")
                .set("font-weight", "700")
                .set("align-self", "center");

        VerticalLayout commentsSection = buildCommentsSection(post, currentUser, postPresenter, onRefresh);

        /**
         * ОПТИМИЗИРОВАНО: Лайк обновляет только UI элементы вместо полной перезагрузки
         * Вместо postPresenter.loadFeed() → только обновляем кнопки
         */
        this.likeBtn.addClickListener(e -> {
            postPresenter.react(
                    post.getId(),
                    currentUser.getUsername(),
                    true
            );

            // ✅ ИСПРАВЛЕНО: Используем getPostById() из PostPresenter
            postPresenter.getPostById(post.getId()).ifPresent(updated -> {
                long updatedLikes = updated.getLikes();
                long updatedDislikes = updated.getDislikes();

                // Обновляем только кнопки без полной перезагрузки
                this.likeBtn.setText(String.valueOf(updatedLikes));
                this.dislikeBtn.setText(String.valueOf(updatedDislikes));

                long total = updatedLikes - updatedDislikes;
                this.score.setText("Score: " + total);
                this.score.getStyle().set(
                        "color",
                        total >= 0
                                ? "var(--lumo-success-text-color)"
                                : "var(--lumo-error-text-color)"
                );
            });
        });

        /**
         * ОПТИМИЗИРОВАНО: Дизлайк обновляет только UI элементы вместо полной перезагрузки
         */
        this.dislikeBtn.addClickListener(e -> {
            postPresenter.react(
                    post.getId(),
                    currentUser.getUsername(),
                    false
            );

            // ✅ ИСПРАВЛЕНО: Используем getPostById() из PostPresenter
            postPresenter.getPostById(post.getId()).ifPresent(updated -> {
                long updatedLikes = updated.getLikes();
                long updatedDislikes = updated.getDislikes();

                // Обновляем только кнопки без полной перезагрузки
                this.likeBtn.setText(String.valueOf(updatedLikes));
                this.dislikeBtn.setText(String.valueOf(updatedDislikes));

                long total = updatedLikes - updatedDislikes;
                this.score.setText("Score: " + total);
                this.score.getStyle().set(
                        "color",
                        total >= 0
                                ? "var(--lumo-success-text-color)"
                                : "var(--lumo-error-text-color)"
                );
            });
        });

        boolean isPostAuthor = currentUser.getId().equals(post.getAuthor().getId());
        boolean isAdmin = currentUser.getRole() == User.Role.ADMIN || currentUser.getRole() == User.Role.SUPER_ADMIN;

        HorizontalLayout reactions;

        if (isPostAuthor || isAdmin) {
            Button deletePostBtn = new Button(VaadinIcon.TRASH.create(), e -> {

                postPresenter.removePost(post.getId());

                // Плавная анимация удаления
                getElement().executeJs(
                        """
                        this.style.opacity='0';
                        this.style.transform='scale(0.95)';
                        setTimeout(() => this.remove(), 200);
                        """
                );
            });
            deletePostBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
            deletePostBtn.getStyle().set("border-radius", "8px");

            HorizontalLayout actionButtons = new HorizontalLayout(this.likeBtn, this.dislikeBtn, this.score);

            if (isPostAuthor) {
                Button updateButton = new Button(VaadinIcon.EDIT.create());
                updateButton.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY);
                updateButton.getStyle().set("border-radius", "8px");

                updateButton.addClickListener(e -> {
                    TextArea editField = new TextArea();
                    editField.setValue(post.getContent());
                    editField.setWidthFull();
                    editField.setMaxLength(2000);
                    editField.getStyle().set("border-radius", "8px");

                    Button saveBtn = new Button(VaadinIcon.CHECK.create(), ev -> {
                        String editContent = editField.getValue();
                        if (inputError.postFieldValidation(editContent)) {
                            postPresenter.updatePost(post.getId(), editContent);

                            // Обновляем содержимое в памяти
                            post.setContent(editContent);
                            content.setText(editContent);

                            // Возвращаемся в режим просмотра
                            removeAll();
                            add(header, content, actionButtons, new Hr(), commentsSection);
                        }
                    });
                    saveBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_SUCCESS);
                    saveBtn.getStyle().set("border-radius", "8px");

                    Button cancelBtn = new Button(VaadinIcon.CLOSE.create(), ev -> {
                        removeAll();
                        add(header, content, actionButtons, new Hr(), commentsSection);
                    });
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
            reactions = new HorizontalLayout(this.likeBtn, this.dislikeBtn, this.score);
        }

        reactions.setAlignItems(Alignment.CENTER);
        reactions.setSpacing(true);

        add(header, content, reactions, new Hr(), commentsSection);
    }

    /**
     * ОПТИМИЗИРОВАНО: Построение секции комментариев с локальным обновлением
     */
    private VerticalLayout buildCommentsSection(Posts post, User currentUser, PostPresenter postPresenter, Runnable onRefresh) {
        VerticalLayout section = new VerticalLayout();
        section.setSpacing(true);
        section.setPadding(false);
        section.setWidthFull();

        List<Comment> comments = postPresenter.getComments(post);

        this.commentsList = new VerticalLayout();
        this.commentsList.setSpacing(true);
        this.commentsList.setPadding(false);
        this.commentsList.getStyle()
                .set("background", "#f1f5f9")
                .set("border-radius", "12px")
                .set("padding", "0.75rem")
                .set("margin-bottom", "0.5rem");

        boolean hasMore = comments.size() > 3;
        List<Comment> visible = hasMore ? comments.subList(comments.size() - 3, comments.size()) : comments;

        if (hasMore) {
            Button showAll = new Button("Show all " + comments.size() + " comments", e -> {
                this.commentsList.removeAll();
                comments.forEach(c -> this.commentsList.add(
                        buildCommentRow(post, c, currentUser, postPresenter, onRefresh)
                ));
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
            this.commentsList.add(noComments);
        } else {
            visible.forEach(c -> this.commentsList.add(
                    buildCommentRow(post, c, currentUser, postPresenter, onRefresh)
            ));
        }
        section.add(this.commentsList);

        TextField input = new TextField();
        input.setPlaceholder("Write a reply...");
        input.setWidthFull();
        input.setMaxLength(300);
        input.getStyle().set("border-radius", "8px");

        Button send = new Button(new Icon(VaadinIcon.PAPERPLANE), e -> {

            String content = input.getValue();

            if (inputError.commentFieldValidation(content)) {

                postPresenter.addComment(
                        post.getId(),
                        content,
                        currentUser.getUsername()
                );

                // ✅ ИСПРАВЛЕНО: Используем getPostById() для получения обновленного поста
                postPresenter.getPostById(post.getId()).ifPresent(updated -> {

                    List<Comment> updatedComments =
                            postPresenter.getComments(updated);

                    // Обновляем только список комментариев без полной перезагрузки
                    this.commentsList.removeAll();

                    if (updatedComments.isEmpty()) {
                        Span noComments = new Span("No comments yet.");
                        noComments.getStyle()
                                .set("color", "var(--lumo-secondary-text-color)")
                                .set("font-size", "var(--lumo-font-size-s)")
                                .set("font-style", "italic")
                                .set("padding", "0.25rem");
                        this.commentsList.add(noComments);
                    } else {
                        updatedComments.forEach(c ->
                                this.commentsList.add(
                                        buildCommentRow(
                                                updated,
                                                c,
                                                currentUser,
                                                postPresenter,
                                                onRefresh
                                        )
                                )
                        );
                    }
                });

                input.clear();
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

    /**
     * Построение строки комментария с поддержкой редактирования и удаления
     */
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

                // Плавная анимация удаления
                row.getElement().executeJs(
                        """
                        this.style.opacity='0';
                        this.style.transform='translateX(20px)';
                        setTimeout(() => this.remove(), 200);
                        """
                );
            });
            removeComment.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
            removeComment.getStyle().set("border-radius", "6px");

            HorizontalLayout commentActions = new HorizontalLayout();
            commentActions.setSpacing(true);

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
                            postPresenter.updateCommentById(
                                    comment.getId(),
                                    editContent
                            );

                            // Обновляем текст в памяти
                            text.setText(editContent);

                            // Возвращаемся в режим просмотра
                            row.removeAll();
                            row.add(contentCol);

                            if (isCommentAuthor || isAdmin) {
                                row.add(commentActions);
                            }
                        }
                    });
                    saveBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_SUCCESS);
                    saveBtn.getStyle().set("border-radius", "6px");

                    Button cancelBtn = new Button(VaadinIcon.CLOSE.create(), ev -> {
                        row.removeAll();
                        row.add(contentCol);
                        if (isCommentAuthor || isAdmin) {
                            row.add(commentActions);
                        }
                    });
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