package br.costa.passwordguard.security.service.model;

import br.costa.passwordguard.entity.UserEntity;
import lombok.Getter;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import javax.annotation.processing.Generated;
import java.util.List;

@Getter
public class CustomUserDetails extends User {

    private final Integer id;

    public CustomUserDetails(UserEntity user){
        super(
                user.getEmail(),
                user.getPassword(),
                List.of(
                        new SimpleGrantedAuthority(
                                "ROLE_" + user.getUserRole().name()
                        )
                )
        );

        this.id = user.getId();
    }
}
