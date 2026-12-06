package br.costa.passwordguard.service;

import br.costa.passwordguard.dto.request.UserRequestDto;
import br.costa.passwordguard.dto.response.UserResponse;
import br.costa.passwordguard.entity.UserEntity;
import br.costa.passwordguard.mapper.UserMapper;
import br.costa.passwordguard.repository.UserRepository;


import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RequiredArgsConstructor
@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncript passwordEncript;
    private final ValidateUser validateUser;

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll().stream()
                .map(userMapper::entityToResponse)
                .toList();
    }

    @Transactional
    public UserResponse createUser(UserRequestDto dto) {

        validateUser.validateUser(dto);

        String passwordEncripted = passwordEncript.PasswordEncript(dto.password());

        UserEntity user = userMapper.dtoToUserEntity(dto, passwordEncripted);

        userRepository.save(user);

        return userMapper.entityToResponse(user);
    }

}
