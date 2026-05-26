package vaadin.demo.view.components;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.server.PWA;
import com.vaadin.flow.shared.communication.PushMode;
import com.vaadin.flow.component.page.Push;

@Push(PushMode.AUTOMATIC)
@PWA(
        name = "Demo App",
        shortName = "Demo"
)
public class AppShell implements AppShellConfigurator {
}
