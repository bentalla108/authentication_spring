package com.bentalla.login_register.entity;

import com.bentalla.login_register.entity.enums.RoleName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.NaturalId;

import java.util.HashSet;
import java.util.Set;




/**
 * The type Role. Defines the role and the list of users who are associated with that role
 */
@Entity(name = "ROLE")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString(exclude = "userList")  // ✅ IMPORTANT : Évite les boucles

public class RoleEntity {

    @Id
    @Column(name = "ROLE_ID")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "ROLE_NAME")
    @Enumerated(EnumType.STRING)
    @NaturalId
    private RoleName role;

    @ManyToMany(mappedBy = "roles", fetch = FetchType.LAZY)
    @JsonIgnore
    private Set<UserEntity> userList = new HashSet<>();


    public boolean isAdminRole() {
        return role != null && role.equals(RoleName.ROLE_ADMIN);
    }
    // ✅ Constructeur utile sans la collection
    public RoleEntity(RoleName role) {
        this.role = role;
    }
    // ✅ Méthodes utilitaires additionnelles
    public boolean isUserRole() {
        return RoleName.ROLE_USER.equals(role);
    }

    // ✅ Méthodes pour gérer la relation bidirectionnelle (optionnel)
    public void addUser(UserEntity user) {
        userList.add(user);
        user.getRoles().add(this);
    }

    public void removeUser(UserEntity user) {
        userList.remove(user);
        user.getRoles().remove(this);
    }

}
