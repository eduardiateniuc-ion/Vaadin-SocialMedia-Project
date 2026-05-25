package vaadin.demo.presenter;

import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;

import java.time.LocalDate;

public interface WrongInputErrors {

    void wrongEmail(String message);
    void wrongPhoneEmail(String message);
    void wrongDataType(String message);
    void wrongUsername(String message);
    void wrongPassword(String message);
}
