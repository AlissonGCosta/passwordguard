package br.costa.passwordguard.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "passwords")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PasswordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer  id;

    @Column(nullable = false, name = "title_password")
    private String titlePassword;

    @Column
    private String observation;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String password;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false, referencedColumnName = "id")
    private UserEntity userEntity;



}
