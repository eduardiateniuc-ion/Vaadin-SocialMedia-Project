package vaadin.demo.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.*;
import com.vaadin.flow.server.StreamResource;
import jakarta.annotation.security.PermitAll;
import org.springframework.security.core.context.SecurityContextHolder;
import vaadin.demo.error.InputError;
import vaadin.demo.model.Posts;
import vaadin.demo.model.User;
import vaadin.demo.presenter.PostPresenter;
import vaadin.demo.presenter.UserPresenter;
import vaadin.demo.presenter.UserView;
import vaadin.demo.view.components.PostComponent;

import java.util.List;

@Route(value = "profile", layout = MainLayout.class)
@PermitAll
public class ProfileView extends VerticalLayout implements UserView, HasUrlParameter<String> {

    private final UserPresenter presenter;
    private final PostPresenter postPresenter;

    private final InputError inputError = new InputError();
    private final VerticalLayout myPostsContainer = new VerticalLayout();
    private final String currentUsername;
    private String targetUsername;

    private User profileUser;
    private User loggedInUser;

    private final TextField firstName = new TextField("First Name");
    private final TextField lastName = new TextField("Last Name");
    private final EmailField email = new EmailField("Email");
    private final TextField phone = new TextField("Phone");
    private final TextField city = new TextField("City");
    private final DatePicker birthDate = new DatePicker("Birth Date");
    private final TextField usernameField = new TextField("Username");

    private final Button saveButton = new Button("Save changes");
    private final H2 profileHeading = new H2();
    private final H3 postsTitle = new H3();
    private final VerticalLayout createPostBox;

    private final Binder<User> binder = new Binder<>(User.class);

    public ProfileView(UserPresenter presenter, PostPresenter postPresenter) {
        this.presenter = presenter;
        this.postPresenter = postPresenter;
        presenter.setView(this);

        currentUsername = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setPadding(true);
        setSpacing(true);
        getStyle().set("background", "#f8fafc");

        StreamResource resource = new StreamResource(
                "avatar.png",
                () -> getClass().getResourceAsStream("/images/avatar.png")
        );

        Image avatarImg = new Image(resource, "avatar");
        avatarImg.setWidth("96px");
        avatarImg.setHeight("96px");
        avatarImg.getStyle()
                .set("border-radius", "50%")
                .set("object-fit", "cover")
                .set("border", "3px solid white")
                .set("box-shadow", "0 10px 15px -3px rgba(0,0,0,0.1), 0 4px 6px -2px rgba(0,0,0,0.05)");

        VerticalLayout avatarSection = new VerticalLayout(avatarImg);
        avatarSection.setAlignItems(Alignment.CENTER);
        avatarSection.setSpacing(false);
        avatarSection.setPadding(false);

        usernameField.setReadOnly(true);

        FormLayout form = new FormLayout(
                usernameField, new Span(),
                firstName, lastName,
                email, phone,
                city, birthDate
        );
        form.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("480px", 2)
        );
        form.setMaxWidth("640px");
        form.setWidthFull();

        binder.forField(firstName).bind(User::getFirstName, User::setFirstName);
        binder.forField(lastName).bind(User::getLastName, User::setLastName);
        binder.forField(email).bind(User::getEmail, User::setEmail);
        binder.forField(phone).bind(User::getPhone, User::setPhone);
        binder.forField(city).bind(User::getCity, User::setCity);
        binder.forField(birthDate).bind(User::getBirthDate, User::setBirthDate);

        saveButton.setIcon(VaadinIcon.CHECK.create());
        saveButton.addClassName("smooth-transition"); // Добавлен класс плавности
        saveButton.addClickListener(e -> {
            String first = firstName.getValue();
            String last = lastName.getValue();
            String mail = email.getValue();
            String phoneValue = phone.getValue();
            String cityValue = city.getValue();

            if (first == null || first.isBlank()) {
                inputError.showError("Имя не может быть пустым");
                return;
            }
            if (last == null || last.isBlank()) {
                inputError.showError("Фамилия не может быть пустой");
                return;
            }
            inputError.wrongEmail(mail);
            if (mail == null || !mail.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                return;
            }
            inputError.wrongPhoneEmail(phoneValue);
            if (phoneValue == null || !phoneValue.matches("^(\\+373|0)(6|7)\\d{7}$")) {
                return;
            }
            if (cityValue == null || cityValue.isBlank()) {
                inputError.showError("Город не может быть пустым");
                return;
            }
            if (birthDate.getValue() == null) {
                inputError.showError("Дата рождения не может быть пустой");
                return;
            }
            if (birthDate.getValue().isAfter(java.time.LocalDate.now())) {
                inputError.showError("Дата не может быть из будущего");
                return;
            }

            if (profileUser != null && binder.writeBeanIfValid(profileUser)) {
                presenter.updateUser(profileUser);
                inputError.showSuccess("Профиль успешно обновлён");
            }
        });
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.getStyle()
                .set("background", "linear-gradient(135deg, #4f46e5 0%, #7c3aed 100%)")
                .set("color", "white")
                .set("font-weight", "600")
                .set("border-radius", "8px");

        profileHeading.getStyle()
                .set("font-family", "var(--lumo-font-family)")
                .set("font-weight", "800")
                .set("margin", "0")
                .set("color", "#1e293b");

        VerticalLayout card = new VerticalLayout(
                avatarSection,
                profileHeading,
                form,
                saveButton
        );
        card.setAlignItems(Alignment.CENTER);
        card.setMaxWidth("720px");
        card.setWidthFull();
        card.getStyle()
                .set("background", "var(--lumo-base-color)")
                .set("border-radius", "16px")
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("box-shadow", "0 10px 15px -3px rgba(0,0,0,0.05), 0 4px 6px -2px rgba(0,0,0,0.02)")
                .set("padding", "2.5rem")
                .set("margin-top", "1rem");

        myPostsContainer.setWidthFull();
        myPostsContainer.setMaxWidth("720px");
        myPostsContainer.setSpacing(true);
        myPostsContainer.setPadding(false);

        createPostBox = buildCreatePostBox();

        postsTitle.getStyle()
                .set("font-family", "var(--lumo-font-family)")
                .set("font-weight", "700")
                .set("margin-top", "2rem")
                .set("color", "#1e293b");

        add(card, createPostBox, postsTitle, myPostsContainer);
    }

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter String username) {
        if (username == null || username.isBlank()) {
            this.targetUsername = currentUsername;
        } else {
            this.targetUsername = username;
        }
        loadProfileData();
    }

    private void loadProfileData() {
        usernameField.setValue(targetUsername);

        presenter.loadCurrentUser(targetUsername, user -> {
            profileUser = user;
            binder.readBean(user);

            boolean isOwnProfile = targetUsername.equals(currentUsername);
            firstName.setReadOnly(!isOwnProfile);
            lastName.setReadOnly(!isOwnProfile);
            email.setReadOnly(!isOwnProfile);
            phone.setReadOnly(!isOwnProfile);
            city.setReadOnly(!isOwnProfile);
            birthDate.setReadOnly(!isOwnProfile);

            saveButton.setVisible(isOwnProfile);
            createPostBox.setVisible(isOwnProfile);

            profileHeading.setText(isOwnProfile ? "My Profile" : targetUsername + "'s Profile");
            postsTitle.setText(isOwnProfile ? "My Posts" : targetUsername + "'s Posts");

            // Загружаем текущего залогиненного пользователя для работы с правами в PostComponent
            presenter.getAuthorByUsername(currentUsername).ifPresent(loggedIn -> {
                this.loggedInUser = loggedIn;
                loadMyPosts();
            });
        });
    }

    private void loadMyPosts() {
        myPostsContainer.removeAll();
        List<Posts> posts = postPresenter.loadUserPosts(targetUsername);

        if (posts.isEmpty()) {
            VerticalLayout noPosts = new VerticalLayout();
            noPosts.setWidthFull();
            noPosts.setAlignItems(Alignment.CENTER);
            noPosts.getStyle()
                    .set("background", "var(--lumo-base-color)")
                    .set("border-radius", "12px")
                    .set("border", "1px dashed var(--lumo-contrast-20pct)")
                    .set("padding", "2rem");

            Span text = new Span(targetUsername.equals(currentUsername) ?
                    "You haven't written any posts yet. Start the conversation above!" :
                    targetUsername + " hasn't posted anything yet.");
            text.getStyle().set("color", "var(--lumo-secondary-text-color)").set("font-size", "var(--lumo-font-size-s)");
            noPosts.add(text);
            myPostsContainer.add(noPosts);
        } else {
            for (Posts post : posts) {
                myPostsContainer.add(new PostComponent(post, loggedInUser, postPresenter, this::loadMyPosts));
            }
        }
    }

    private VerticalLayout buildCreatePostBox() {
        TextArea area = new TextArea();
        area.setPlaceholder("Write something new to share with the feed...");
        area.setWidthFull();
        area.setMaxLength(500);
        area.getStyle()
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("background", "var(--lumo-contrast-5pct)")
                .set("border-radius", "8px")
                .set("padding", "0.25rem");

        Button publish = new Button("Publish", VaadinIcon.PAPERPLANE.create(), e -> {
            String content = area.getValue();
            if (inputError.postFieldValidation(content)) {
                postPresenter.createPost(content, currentUsername);
                area.clear();
                loadMyPosts();
            }
        });
        publish.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        publish.addClassName("smooth-transition"); // Добавлен класс плавности
        publish.getStyle()
                .set("background", "linear-gradient(135deg, #4f46e5 0%, #7c3aed 100%)")
                .set("color", "white")
                .set("border-radius", "8px")
                .set("font-weight", "600");

        HorizontalLayout actions = new HorizontalLayout(publish);
        actions.setWidthFull();
        actions.setJustifyContentMode(JustifyContentMode.END);

        VerticalLayout box = new VerticalLayout(area, actions);
        box.setWidthFull();
        box.setMaxWidth("720px");
        box.getStyle()
                .set("background", "var(--lumo-base-color)")
                .set("border-radius", "16px")
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("box-shadow", "0 10px 15px -3px rgba(0,0,0,0.05), 0 4px 6px -2px rgba(0,0,0,0.02)")
                .set("padding", "1.25rem");

        return box;
    }

    @Override public void showUsers(List<User> users) {}



    @Override
    public void showError(String message) {
        Notification n = Notification.show(message, 3000, Notification.Position.MIDDLE);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    @Override
    public void showSuccess(String message) {
        Notification n = Notification.show("✅ " + message, 3000, Notification.Position.MIDDLE);
        n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }
}