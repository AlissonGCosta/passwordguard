package br.costa.passwordguard.entity;

import br.costa.passwordguard.entity.userenum.UserEnum;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;


    private String fullName;


    private String email;


    private String password;

    @Enumerated(EnumType.ORDINAL)
    private UserEnum userRole;


    private Instant createdAt;


    private Instant updatedAt;

    @OneToMany(mappedBy = "userEntity")
    private List<PasswordEntity> passwordEntity = new ArrayList<>();
}
