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


    private String titlePassword;


    private String observation;

    @Column(columnDefinition = "TEXT")
    private String password;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity userEntity;



}
