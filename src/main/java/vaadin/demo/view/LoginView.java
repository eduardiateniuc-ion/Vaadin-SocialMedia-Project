package vaadin.demo.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Route("login")
@AnonymousAllowed
public class LoginView extends VerticalLayout
        implements BeforeEnterObserver {

    private final LoginForm login = new LoginForm();

    public LoginView() {

        Button register = new Button("Sign up new account", e -> {
            getUI().ifPresent(ui -> ui.navigate("register"));
        });

        login.setAction("login");

        setSizeFull();

        setAlignItems(FlexComponent.Alignment.CENTER);

        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);

        add(
                new H1("Authorization"),
                login,
                register
        );
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {

        if (event.getLocation()
                .getQueryParameters()
                .getParameters()
                .containsKey("error")) {

            login.setError(true);
        }
    }
}