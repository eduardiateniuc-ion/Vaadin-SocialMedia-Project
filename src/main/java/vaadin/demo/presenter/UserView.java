package vaadin.demo.presenter;

import vaadin.demo.model.User;
import java.util.List;

public interface UserView {
    void showUsers(List<User> users);
    void showError(String message);
    void showSuccess(String message);
}
