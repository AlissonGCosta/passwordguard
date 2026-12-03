package br.costa.passwordguard.service;

import br.costa.passwordguard.dto.request.PasswordRequestDto;
import br.costa.passwordguard.dto.request.UserRequestDto;
import br.costa.passwordguard.dto.response.UserResponse;
import br.costa.passwordguard.entity.UserEntity;
import br.costa.passwordguard.mapper.UserMapper;
import br.costa.passwordguard.repository.UserRepository;


import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Transactional
    public UserResponse createUser(UserRequestDto dto) {

        if(!dto.confirmPassword().equals(dto.password())) {
            throw new RuntimeException("Passwords don't match");
        }

        UserEntity user = userMapper.dtoToUserEntity(dto);

        userRepository.save(user);

        return userMapper.responseCreate(user);
    }

}
