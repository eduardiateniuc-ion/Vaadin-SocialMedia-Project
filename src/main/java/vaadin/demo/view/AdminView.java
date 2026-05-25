package vaadin.demo.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinSession;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;
import vaadin.demo.error.InputError;
import vaadin.demo.model.User;
import vaadin.demo.presenter.UserPresenter;
import vaadin.demo.presenter.UserView;

import java.util.List;

@Route(value = "admin", layout = MainLayout.class)
@RolesAllowed({"ADMIN", "SUPER_ADMIN"})
public class AdminView extends VerticalLayout implements UserView {

    private final UserPresenter presenter;
    private final Grid<User> grid = new Grid<>(User.class, false);
    private final boolean isSuperAdmin;
    private final InputError inputError = new InputError();

    public AdminView(UserPresenter presenter) {
        this.presenter = presenter;
        presenter.setView(this);



        var authorities = SecurityContextHolder.getContext()
                .getAuthentication().getAuthorities();
        isSuperAdmin = authorities.stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));

        setSizeFull();
        setPadding(true);

        H2 title = new H2(isSuperAdmin ? "Super Admin Panel" : "Admin Panel");

        HorizontalLayout topBar = new HorizontalLayout(title);
        topBar.setWidthFull();
        topBar.setAlignItems(Alignment.CENTER);
        topBar.setJustifyContentMode(JustifyContentMode.BETWEEN);

        setupGrid();

        add(topBar, grid);
        expand(grid);

        presenter.loadAllUsers();
    }

    private void setupGrid() {
        grid.addColumn(User::getUsername).setHeader("Username").setSortable(true).setAutoWidth(true);
        grid.addColumn(User::getFirstName).setHeader("First Name").setAutoWidth(true);
        grid.addColumn(User::getLastName).setHeader("Last Name").setAutoWidth(true);
        grid.addColumn(User::getEmail).setHeader("Email").setAutoWidth(true);
        grid.addColumn(User::getPhone).setHeader("Phone").setAutoWidth(true);
        grid.addColumn(User::getCity).setHeader("City").setAutoWidth(true);
        grid.addColumn(u -> u.getBirthDate() != null ? u.getBirthDate().toString() : "—")
                .setHeader("Birth Date").setAutoWidth(true);

        grid.addColumn(new ComponentRenderer<>(user -> {
            Span badge = new Span(user.getRole().name());
            badge.getElement().getThemeList().add("badge");
            switch (user.getRole()) {
                case SUPER_ADMIN -> badge.getElement().getThemeList().add("error");
                case ADMIN       -> badge.getElement().getThemeList().add("contrast");
                default          -> badge.getElement().getThemeList().add("success");
            }
            return badge;
        })).setHeader("Role").setAutoWidth(true);

        grid.addColumn(new ComponentRenderer<>(user -> {
            Button edit = new Button("Edit", e -> openEditDialog(user));
            edit.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
            return edit;
        })).setHeader("Actions").setAutoWidth(true);

        if (isSuperAdmin) {
            grid.addColumn(new ComponentRenderer<>(user -> {
                HorizontalLayout actions = new HorizontalLayout();
                actions.setSpacing(true);

                if (user.getRole() == User.Role.USER) {
                    Button promote = new Button("→ Admin",
                            e -> presenter.promoteToAdmin(user.getId()));
                    promote.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY);
                    actions.add(promote);
                } else if (user.getRole() == User.Role.ADMIN) {
                    Button demote = new Button("→ User",
                            e -> presenter.demoteToUser(user.getId()));
                    demote.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
                    actions.add(demote);
                } else {
                    actions.add(new Span("—"));
                }
                return actions;
            })).setHeader("Manage Role").setAutoWidth(true);
        }

        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COLUMN_BORDERS);
        grid.setWidthFull();
    }

    private void openEditDialog(User user) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Edit: " + user.getUsername());
        dialog.setWidth("480px");

        Binder<User> binder = new Binder<>(User.class);

        TextField firstName = new TextField("First Name");
        TextField lastName = new TextField("Last Name");
        EmailField email = new EmailField("Email");
        TextField phone = new TextField("Phone");
        TextField city = new TextField("City");

        binder.forField(firstName).bind(User::getFirstName, User::setFirstName);
        binder.forField(lastName).bind(User::getLastName, User::setLastName);
        binder.forField(email).bind(User::getEmail, User::setEmail);
        binder.forField(phone).bind(User::getPhone, User::setPhone);
        binder.forField(city).bind(User::getCity, User::setCity);

        binder.readBean(user);

        FormLayout form = new FormLayout(firstName, lastName, email, phone, city);
        form.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("360px", 2)
        );

        Button save = new Button("Save changes", VaadinIcon.CHECK.create(), e -> {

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
            if (mail == null ||
                    !mail.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                return;
            }

            inputError.wrongPhoneEmail(phoneValue);
            if (phoneValue == null ||
                    !phoneValue.matches("^(\\+373|0)(6|7)\\d{7}$")) {
                return;
            }

            if (cityValue == null || cityValue.isBlank()) {
                inputError.showError("Город не может быть пустым");
                return;
            }


            if (user != null && binder.writeBeanIfValid(user)) {
                presenter.updateUser(user);
                inputError.showSuccess("Профиль успешно обновлён");
                dialog.close();
            }
        });

        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button cancel = new Button("Cancel", e -> dialog.close());
        cancel.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        dialog.add(form);
        dialog.getFooter().add(cancel, save);
        dialog.open();
    }

    @Override
    public void showUsers(List<User> users) {
        grid.setItems(users);
    }

    @Override
    public void showError(String message) {
        Notification n = Notification.show("❌ " + message, 3000, Notification.Position.MIDDLE);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    @Override
    public void showSuccess(String message) {
        Notification n = Notification.show("✅ " + message, 3000, Notification.Position.MIDDLE);
        n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }
}
