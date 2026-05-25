package vaadin.demo.view;


import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.VaadinSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class MainLayout extends AppLayout {

    public MainLayout() {

        Authentication auth =
                SecurityContextHolder.getContext().getAuthentication();

        String username = auth.getName();

        HorizontalLayout header = new HorizontalLayout();

        header.setWidthFull();
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.setJustifyContentMode(
                FlexComponent.JustifyContentMode.BETWEEN
        );

        header.getStyle()
                .set("padding", "0.75rem 1.5rem")
                .set("background", "var(--lumo-base-color)")
                .set("box-shadow", "0 2px 10px rgba(0,0,0,0.08)");

        H2 logo = new H2("Social Media");

        HorizontalLayout navigation = new HorizontalLayout();
        navigation.setAlignItems(FlexComponent.Alignment.CENTER);

        Button feedLink = new Button("Feed", e -> getUI().ifPresent(ui -> ui.navigate("feed")));
        feedLink.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        Button profileLink = new Button("Profile", e -> getUI().ifPresent(ui -> ui.navigate("profile")));
        profileLink.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        navigation.add(feedLink, profileLink);

        boolean isAdmin = auth.getAuthorities()
                .stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") ||  a.getAuthority().equals("ROLE_SUPER_ADMIN"));

        if (isAdmin) {


            Button adminLink = new Button("Admin Panel", e -> getUI().ifPresent(ui -> ui.navigate("admin")));
            profileLink.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

            navigation.add(adminLink);
        }

        Button logout = new Button("Logout", e -> {

            VaadinSession.getCurrent()
                    .getSession()
                    .invalidate();

            getUI().ifPresent(ui -> ui.navigate("login"));
        });

        logout.addThemeVariants(ButtonVariant.LUMO_ERROR);

        navigation.add(logout);

        header.add(logo, navigation);

        addToNavbar(header);
    }
}
