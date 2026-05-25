package vaadin.demo.error;

import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import vaadin.demo.presenter.WrongInputErrors;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

public class InputError implements WrongInputErrors {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private static final Pattern MD_PHONE_PATTERN =
            Pattern.compile("^(\\+373|0)(6|7)\\d{7}$");

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy");


    @Override
    public void wrongEmail(String email) {

        if (email == null || email.isBlank()) {
            showError("Email не может быть пустым");
            return;
        }

        if (!EMAIL_PATTERN.matcher(email).matches()) {
            showError("Неверный формат email");
            return;
        }

    }

    @Override
    public void wrongPhoneEmail(String phone) {

        if (phone == null || phone.isBlank()) {
            showError("Номер телефона не может быть пустым");
            return;
        }

        if (!MD_PHONE_PATTERN.matcher(phone).matches()) {
            showError("""
                    Неверный молдавский номер
                    Примеры:
                    +37369111222
                    069111222
                    """);
            return;
        }

    }

    @Override
    public void wrongDataType(String date) {

        if (date == null || date.isBlank()) {
            showError("Дата не может быть пустой");
            return;
        }

        try {
            DateTimeFormatter DATE_FORMAT =
                    DateTimeFormatter.ofPattern("dd.MM.yyyy");

            LocalDate parsedDate = LocalDate.parse(date, DATE_FORMAT);

            if (parsedDate.isAfter(LocalDate.now())) {
                showError("Дата не может быть из будущего");
                return;
            }


        } catch (DateTimeParseException e) {
            showError("""
                Неверный формат даты
                Используйте: dd.MM.yyyy
                Пример: 20.05.2026
                """);
        }
    }

    @Override
    public void wrongUsername(String username) {

        if (username == null || username.isBlank()) {
            showError("Логин не может быть пустым");
            return;
        }

        if (username.length() < 4) {
            showError("Логин должен содержать минимум 4 символа");
            return;
        }

        if (!username.matches("^[a-zA-Z0-9_]+$")) {
            showError("Логин может содержать только буквы, цифры и _");
            return;
        }

    }

    @Override
    public void wrongPassword(String password) {

        if (password == null || password.isBlank()) {
            showError("Пароль не может быть пустым");
            return;
        }

        if (password.length() < 6) {
            showError("Пароль должен содержать минимум 6 символов");
            return;
        }

    }

    /**
     * Валидация постов (макс 500 символов)
     */
    public boolean postFieldValidation(String content) {
        if (content == null || content.isBlank()) {
            showError("Your idea mustn't be empty!");
            return false;
        }

        if (content.length() > 500) {
            showError("Your idea is too long! (max 500 characters)");
            return false;
        }

        return true;
    }

    /**
     * Валидация комментариев (макс 300 символов)
     */
    public boolean commentFieldValidation(String content) {
        if (content == null || content.isBlank()) {
            showError("Comment cannot be empty!");
            return false;
        }

        if (content.length() > 300) {
            showError("Comment is too long! (max 300 characters)");
            return false;
        }

        return true;
    }


    public void showError(String message) {
        Notification n = Notification.show(
                message,
                4000,
                Notification.Position.MIDDLE
        );

        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    public void showSuccess(String message) {
        Notification n = Notification.show(
                message,
                3000,
                Notification.Position.MIDDLE
        );

        n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }
}