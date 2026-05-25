package vaadin.demo.view;

import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.*;
import jakarta.annotation.security.PermitAll;
import org.springframework.security.core.context.SecurityContextHolder;

@Route("")
@PermitAll
public class MainView extends VerticalLayout implements BeforeEnterObserver {

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        var authorities = SecurityContextHolder.getContext()
                .getAuthentication().getAuthorities();

        boolean isAdmin = authorities.stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN") ||
                        a.getAuthority().equals("ROLE_SUPER_ADMIN"));

        event.forwardTo(isAdmin ? AdminView.class : ProfileView.class);
    }
}