package unitbv.devops.authenticationapi.service;

import unitbv.devops.authenticationapi.dto.LoginRequest;
import unitbv.devops.authenticationapi.dto.LoginResponse;
import unitbv.devops.authenticationapi.dto.RegisterRequest;
import unitbv.devops.authenticationapi.dto.TokenRequest;
import unitbv.devops.authenticationapi.dto.TokenResponse;
import unitbv.devops.authenticationapi.dto.UserResponse;

import java.util.Optional;

public interface UserService {

    Optional<UserResponse> register(RegisterRequest request);

    Optional<LoginResponse> login(LoginRequest request);

    Optional<UserResponse> getUserById(String id);

    Optional<Iterable<UserResponse>> getAllUsers();

    Optional<TokenResponse> generateTokens(TokenRequest request);
}