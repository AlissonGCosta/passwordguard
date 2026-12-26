package br.costa.passwordguard.service.password;

import br.costa.passwordguard.dto.request.PasswordRequestDto;
import br.costa.passwordguard.dto.response.PasswordResponseDto;
import br.costa.passwordguard.entity.PasswordEntity;
import br.costa.passwordguard.entity.UserEntity;
import br.costa.passwordguard.exception.ResourceNotFoundException;
import br.costa.passwordguard.mapper.PasswordMapper;
import br.costa.passwordguard.repository.PasswordRepository;
import br.costa.passwordguard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PasswordService {

    private final UserRepository userRepository;
    private final PasswordRepository passwordRepository;
    private final EncriptPass  encriptPass;
    private final PasswordMapper passwordMapper;

    @Transactional
    public PasswordResponseDto create(PasswordRequestDto dto, Integer id) {

        UserEntity userEntity = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User"));


       String passEncripted = encriptPass.encript(dto.password());

       PasswordEntity pass = passwordMapper.dtoToPasswordEntity(dto, userEntity, passEncripted);

       passwordRepository.save(pass);

       return passwordMapper.responseCreate(pass);
    }

    @Transactional(readOnly = true)
    public List<PasswordResponseDto> findAll(Integer id) {

        if(!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User");
        }

        return passwordRepository.findAll().stream()
                .filter(password -> password.getUserEntity().getId().equals(id))
                .map(passwordMapper :: responseCreate)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PasswordResponseDto> showFindAll(Integer id){

        if(!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User");
        }

        return findAll(id).stream().map(
                password -> new PasswordResponseDto(
                        password.id(),
                        password.titlePassword(),
                        password.observation(),
                        encriptPass.decrypt(password.password())
                )
        ).toList();

    }

    @Transactional
    public PasswordResponseDto updatePassword(Integer userId, Integer passwordId, PasswordRequestDto dto) {

        if(!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User");
        }



        PasswordEntity password = passwordRepository.findByIdAndUserEntity_Id(passwordId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Password"));

        String passwordEncripted = encriptPass.encript(dto.password());

        password.setTitlePassword(dto.titlePassword());
        password.setObservation(dto.observation());
        password.setPassword(passwordEncripted);

        passwordRepository.save(password);

        return passwordMapper.responseCreate(password);
    }

    @Transactional
    public void deletePassword(Integer userId, Integer passwordId) {

        if(!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User");
        }


        PasswordEntity password = passwordRepository.findByIdAndUserEntity_Id(passwordId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Password"));

        passwordRepository.delete(password);
    }

}
