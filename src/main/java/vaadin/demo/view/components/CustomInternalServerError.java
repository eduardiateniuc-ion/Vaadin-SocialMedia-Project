package vaadin.demo.view.components;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.*;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import vaadin.demo.view.MainLayout;

@ParentLayout(MainLayout.class)
@AnonymousAllowed
public class CustomInternalServerError extends VerticalLayout implements HasErrorParameter<Exception> {

    public CustomInternalServerError() {
        setSizeFull();
        setJustifyContentMode(JustifyContentMode.CENTER);
        setAlignItems(Alignment.CENTER);
        getStyle().set("background", "#f8fafc");

        H1 header = new H1("500 - Internal Server Error");
        header.getStyle().set("color", "#e11d48");

        Paragraph desc = new Paragraph("An unexpected error occurred on the server. Please try again later.");
        desc.getStyle().set("color", "var(--lumo-secondary-text-color)");

        Button goHome = new Button("Go to Feed", VaadinIcon.HOME.create(), e -> {
            getUI().ifPresent(ui -> ui.navigate("feed"));
        });
        goHome.getStyle().set("background", "linear-gradient(135deg, #4f46e5 0%, #7c3aed 100%)").set("color", "white");

        add(header, desc, goHome);
    }

    @Override
    public int setErrorParameter(BeforeEnterEvent event, ErrorParameter<Exception> parameter) {
        return 500;
    }
}