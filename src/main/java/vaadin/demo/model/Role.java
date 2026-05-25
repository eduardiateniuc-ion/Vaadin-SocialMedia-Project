package vaadin.demo.model;

import jakarta.persistence.*;

@Entity
public class Role {

    @Id
    private Long id;

    @Enumerated(EnumType.STRING)
    private UserRole role;
}
