package vaadin.demo.presenter;


import org.springframework.stereotype.Component;
import vaadin.demo.model.User;
import vaadin.demo.repository.UserRepository;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@Component
public class UserPresenter {

    private final UserRepository repository;
    private UserView view;

    public UserPresenter(UserRepository repository) {
        this.repository = repository;
    }

    public void setView(UserView view) {
        this.view = view;
    }

    public void loadAllUsers() {
        view.showUsers(repository.findAll());
    }


    public void loadCurrentUser(String username, Consumer<User> callback) {
        repository.findByUsername(username).ifPresent(callback);
    }
    public void updateUser(User user) {
        try {
            repository.save(user);
            view.showSuccess("User updated successfully");
            loadAllUsers();
        } catch (Exception e) {
            view.showError("Update failed: " + e.getMessage());
        }
    }

    public void promoteToAdmin(Long userId) {
        repository.findById(userId).ifPresent(u -> {
            if (u.getRole() == User.Role.USER) {
                u.setRole(User.Role.ADMIN);
                repository.save(u);
                view.showSuccess(u.getUsername() + " promoted to ADMIN");
                loadAllUsers();
            } else {
                view.showError("User is already ADMIN or higher");
            }
        });
    }

    public void demoteToUser(Long userId) {
        repository.findById(userId).ifPresent(u -> {
            if (u.getRole() == User.Role.ADMIN) {
                u.setRole(User.Role.USER);
                repository.save(u);
                view.showSuccess(u.getUsername() + " demoted to USER");
                loadAllUsers();
            } else {
                view.showError("Cannot demote SUPER_ADMIN");
            }
        });
    }


    public Optional<User> getAuthorByUsername(String userName){
        return repository.findByUsername(userName);
    }
}
