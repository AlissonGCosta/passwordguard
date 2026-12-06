package br.costa.passwordguard.service;

import br.costa.passwordguard.config.PasswordConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PasswordEncript {

    private final PasswordConfig passwordConfig;

    public String PasswordEncript(String password) {


        return passwordConfig.passwordEncoder().encode(password);
    }
}
