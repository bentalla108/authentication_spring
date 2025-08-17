// UserEntity.java
package com.bentalla.login_register.entity;

import com.bentalla.login_register.entity.audit.AuditEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.annotations.NaturalId;
import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserEntity extends AuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NaturalId
    @NotBlank(message = "User email cannot be null or empty")
    private String email;

    @Column(unique = true)
    @NotBlank(message = "Username can not be blank")
    private String username;

    @NotNull(message = "Password cannot be null")
    private String password;

    @NotBlank(message = "First name can not be blank")
    private String firstName;

    @NotBlank(message = "Last name can not be blank")
    private String lastName;

    @Builder.Default
    private Boolean active = false;

    @ManyToMany(fetch = FetchType.EAGER, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(
            name = "user_authority",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    @Builder.Default
    private Set<RoleEntity> roles = new HashSet<>();

    @Builder.Default
    private Boolean emailVerified = false;

    // Méthodes métier
    public void addRole(RoleEntity role) {
        roles.add(role);
        role.getUserList().add(this);
    }

    public void addRoles(Set<RoleEntity> roles) {
        roles.forEach(this::addRole);
    }

    public void removeRole(RoleEntity role) {
        roles.remove(role);
        role.getUserList().remove(this);
    }

    public void markVerificationConfirmed() {
        this.emailVerified = true;
    }
}
