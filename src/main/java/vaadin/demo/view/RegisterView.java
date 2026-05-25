package vaadin.demo.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import vaadin.demo.error.InputError;
import vaadin.demo.model.User;
import vaadin.demo.repository.UserRepository;

@Route("register")
@AnonymousAllowed
public class RegisterView extends VerticalLayout {

    public RegisterView(UserRepository repository,
                        BCryptPasswordEncoder encoder) {

        H1 title = new H1("Create Account");

        InputError inputError = new InputError();

        TextField username = new TextField("Username");
        username.setWidthFull();

        PasswordField password = new PasswordField("Password");
        password.setWidthFull();

        TextField firstName = new TextField("First Name");
        firstName.setWidthFull();

        TextField lastName = new TextField("Last Name");
        lastName.setWidthFull();

        EmailField email = new EmailField("Email");
        email.setWidthFull();

        TextField phone = new TextField("Phone");
        phone.setWidthFull();

        TextField city = new TextField("City");
        city.setWidthFull();

        DatePicker birthDate = new DatePicker("Birth Date");
        birthDate.setWidthFull();

        FormLayout form = new FormLayout(
                username,
                password,
                firstName,
                lastName,
                email,
                phone,
                city,
                birthDate
        );

        form.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0", 1)
        );

        form.setWidthFull();

        Button register = new Button("Register", event -> {

            inputError.wrongUsername(username.getValue());

            if (username.getValue() == null
                    || username.getValue().isBlank()
                    || username.getValue().length() < 4
                    || !username.getValue().matches("^[a-zA-Z0-9_]+$")) {
                return;
            }

            inputError.wrongPassword(password.getValue());

            if (password.getValue() == null
                    || password.getValue().isBlank()
                    || password.getValue().length() < 6) {
                return;
            }

            inputError.wrongEmail(email.getValue());

            if (email.getValue() == null
                    || !email.getValue().matches(
                    "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                return;
            }

            inputError.wrongPhoneEmail(phone.getValue());

            if (phone.getValue() == null
                    || !phone.getValue().matches("^(\\+373|0)(6|7)\\d{7}$")) {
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

            if (repository.findByUsername(username.getValue()).isPresent()) {
                inputError.showError("Пользователь уже существует");
                return;
            }

            User user = new User(
                    username.getValue(),
                    encoder.encode(password.getValue())
            );

            user.setFirstName(firstName.getValue());
            user.setLastName(lastName.getValue());
            user.setEmail(email.getValue());
            user.setPhone(phone.getValue());
            user.setCity(city.getValue());
            user.setBirthDate(birthDate.getValue());

            repository.save(user);

            inputError.showSuccess("Регистрация успешна");

            getUI().ifPresent(ui -> ui.navigate("login"));
        });

        register.setWidthFull();
        register.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        VerticalLayout card = new VerticalLayout(
                title,
                form,
                register
        );

        card.setWidth("420px");
        card.setPadding(true);
        card.setSpacing(true);

        card.setAlignItems(Alignment.STRETCH);

        card.getStyle()
                .set("padding", "2rem")
                .set("border-radius", "18px")
                .set("background", "var(--lumo-base-color)")
                .set("box-shadow", "0 4px 24px rgba(0,0,0,0.1)");

        setSizeFull();

        setAlignItems(FlexComponent.Alignment.CENTER);

        setJustifyContentMode(
                FlexComponent.JustifyContentMode.CENTER
        );

        getStyle()
                .set("background",
                        "linear-gradient(135deg, #f5f7fa, #e4ecf5)");

        add(card);
    }
}