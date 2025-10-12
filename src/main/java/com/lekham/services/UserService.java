package com.lekham.services;

import com.lekham.api.RestApiResponse;
import com.lekham.dto.UserDto;
import com.lekham.dto.request.UserRegisterDto;
import com.lekham.entities.Users;
import com.lekham.entities.audit.UsersAudit;
import com.lekham.jwt.JwtService;
import com.lekham.repositories.UserAuditRepository;
import com.lekham.repositories.UserRepository;
import com.lekham.util.MessageUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.coyote.BadRequestException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final MessageUtil messageUtil;
    private final PasswordEncoder passwordEncoder;
    private final UserAuditRepository userAuditRepository;
    private final JwtService jwtService;

    public UserService(UserRepository userRepository,
                       MessageUtil messageUtil,
                       PasswordEncoder passwordEncoder,
                       UserAuditRepository userAuditRepository,
                       JwtService jwtService) {

        this.userRepository = userRepository;
        this.messageUtil = messageUtil;
        this.passwordEncoder = passwordEncoder;
        this.userAuditRepository = userAuditRepository;
        this.jwtService = jwtService;

    }

    public RestApiResponse<Users> addUser(Users user) {
        int userCount  = userRepository.isUserExistsByEmail(user.getEmail());
        if(userCount == 0){
            String encryptedPassword = passwordEncoder.encode(user.getPassword());
            user.setPassword(encryptedPassword);
            Users savedUser = userRepository.save(user);
            return RestApiResponse.successResponseBuilder(messageUtil.get("user.added.successfully"),savedUser);
        }else{
            return RestApiResponse.badResponseBuilder(messageUtil.get("user.already.registered"));
        }

    }

    public RestApiResponse<List<UserDto>> getAllUsers() {
        List<Users> list = (List<Users>) userRepository.findAll();
        List<UserDto> userDtos = new ArrayList<>();
        for(Users user : list){
            userDtos.add(new UserDto(user.getUsername(),user.getEmail(),user.getUserBio(),user.getPhoneNumber()));
        }
        return RestApiResponse.successResponseBuilder("User Received",userDtos);
    }

    public RestApiResponse<Users> updateUsers(Users user) {
        Optional<Users> fetchUser = userRepository.findById(user.getId());
        if(fetchUser.isPresent()){
            userAuditRepository.save(UsersAudit.fromUser(user));
            userRepository.save(user);
            return RestApiResponse.successResponseBuilder(messageUtil.get("user.updated.successfully"),user);
        }else{
            return RestApiResponse.badResponseBuilder(messageUtil.get("user.update.failed"));
        }
    }

    public Users getCurrentUser() throws BadRequestException {
        String token = getTokenFromRequest();
        if(token == null){
            throw new BadRequestException(messageUtil.get("token.invalid"));
        }
        String username = jwtService.extractUsername(token);
        Optional<Users> userOpt = userRepository.findByUsername(username);

        if(userOpt.isPresent()){
            return (Users)userOpt.get();
        }else{
            return null;
        }

    }

    private String getTokenFromRequest() {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder
                .getRequestAttributes()).getRequest();
        String authHeader = request.getHeader("Authorization");
        return (authHeader != null && authHeader.startsWith("Bearer "))
                ? authHeader.substring(7)
                : null;
    }

    public void logoutUser(){
        String token = getTokenFromRequest();
        jwtService.logout(token);
    }

    public  ResponseEntity<RestApiResponse<UserRegisterDto>> addNewUser(UserRegisterDto userRegisterDto) {

        int userCount  = userRepository.isUserExistsByEmail(userRegisterDto.getEmail());
        if(userCount == 0){
            Users user = new Users();
            user.setUserBio(userRegisterDto.getUser_bio());
            user.setUsername(userRegisterDto.getUsername());
            user.setEmail(userRegisterDto.getEmail());
            user.setPhoneNumber(userRegisterDto.getPhone_number());
            user.setPassword(passwordEncoder.encode(userRegisterDto.getPassword()));
            user.setCreatedBy(1);
            user.setUpdatedBy(1);
            user.setCreatedTime(new Date());

            Users savedUser = userRepository.save(user);
            return new ResponseEntity<>(RestApiResponse.successResponseBuilder(messageUtil.get("user.added.successfully"),userRegisterDto),HttpStatus.CREATED);
        }else{
            return  new ResponseEntity<>(RestApiResponse.badResponseBuilder(messageUtil.get("user.already.registered")),HttpStatus.BAD_REQUEST);
        }

    }
}
