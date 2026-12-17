package br.costa.passwordguard.service.user;

import br.costa.passwordguard.dto.request.user.UpdateUserPasswordRequestDto;
import br.costa.passwordguard.dto.request.user.UpdateUserRequestDto;
import br.costa.passwordguard.dto.request.user.UserRequestDto;
import br.costa.passwordguard.dto.response.UserResponse;
import br.costa.passwordguard.entity.UserEntity;
import br.costa.passwordguard.exception.ResourceNotFoundException;
import br.costa.passwordguard.exception.UserHasPasswordsException;
import br.costa.passwordguard.repository.PasswordRepository;
import br.costa.passwordguard.mapper.UserMapper;
import br.costa.passwordguard.repository.UserRepository;


import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@RequiredArgsConstructor
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordRepository passwordRepository;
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

    @Transactional(readOnly = true)
    public UserResponse findById(int id) {

        return userMapper.entityToResponse(userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User"))
        );
    }

    @Transactional
    public UserResponse updateUser(int id, UpdateUserRequestDto dto) {

       UserEntity newUser = userRepository.findById(id).orElseThrow
                (() -> new ResourceNotFoundException("User"));

        validateUser.validateUserUpdate(dto, id);

        newUser.setFullName(dto.fullName());
        newUser.setEmail(dto.email());
        newUser.setUpdatedAt(Instant.now());

        userRepository.save(newUser);

        return userMapper.entityToResponse(newUser);

    }

    @Transactional
    public void deleteUser(int id) {
        if(!userRepository.existsById(id)){
            throw new ResourceNotFoundException("User");
        }

        if (passwordRepository.existsByUserEntity_Id(id)) {
            throw new UserHasPasswordsException();
        }

        userRepository.deleteById(id);
    }

    @Transactional
    public void updateUserPassword(int id, UpdateUserPasswordRequestDto dto) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User"));

        validateUser.validateUserPasswordUpdate(dto, user);

        String passwordEncripted = passwordEncript.PasswordEncript(dto.newPassword());
        user.setPassword(passwordEncripted);
        user.setUpdatedAt(Instant.now());

        userRepository.save(user);
    }

}
