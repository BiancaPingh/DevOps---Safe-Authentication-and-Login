package unitbv.devops.authenticationapi.user.service.impl;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import unitbv.devops.authenticationapi.dto.*;
import unitbv.devops.authenticationapi.security.JwtProvider;
import unitbv.devops.authenticationapi.user.*;
import unitbv.devops.authenticationapi.service.UserMapper;
import unitbv.devops.authenticationapi.user.UserRepository;
import unitbv.devops.authenticationapi.service.UserService;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl implements UserService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtProvider jwtProvider;
    private final TokenRepository tokenRepository;

    public UserServiceImpl(UserRepository users, PasswordEncoder encoder, JwtProvider jwtProvider, TokenRepository tokenRepository) {
        this.users = users;
        this.encoder = encoder;
        this.jwtProvider = jwtProvider;
        this.tokenRepository = tokenRepository;
    }

    @Override
    public Optional<UserResponse> register(RegisterRequest req) {

        if (users.existsByUsername(req.username()) || users.existsByEmail(req.email())) {
            return Optional.empty();
        }

        User u = User.builder()
                .username(req.username())
                .email(req.email())
                .passwordHash(encoder.encode(req.password()))
                .roles(new HashSet<>(Set.of(Role.USER)))
                .createdAt(Instant.now())
                .enabled(true)
                .build();

        u = users.save(u);

        return Optional.of(UserMapper.toResponse(u));
    }

    @Override
    public Optional<LoginResponse> login(LoginRequest req) {

        Optional<User> found = users.findByUsername(req.usernameOrEmail());

        if (found.isEmpty()) {
            found = users.findByEmail(req.usernameOrEmail());
        }

        if (found.isEmpty()) {
            return Optional.empty();
        }

        User u = found.get();

        if (!encoder.matches(req.password(), u.getPasswordHash())) {
            return Optional.empty();
        }

        UserResponse userResp = UserMapper.toResponse(u);
        List<String> roles = u.getRoles().stream().map(Enum::name).collect(Collectors.toList());

        // Access token: 15 minutes
        String accessToken = jwtProvider.generateAccessToken(u.getId(), roles, 15 * 60);
        // Refresh token: 7 days
        String refreshToken = jwtProvider.generateRefreshToken(u.getId(), 7 * 24 * 60 * 60);

        // persist tokens (single row holds both tokens)
        Token token = new Token();
        token.setAccessToken(accessToken);
        token.setRefreshToken(refreshToken);
        token.setCreatedAt(Instant.now());
        token.setUser(u);
        tokenRepository.save(token);

        return Optional.of(new LoginResponse(true, userResp, accessToken, refreshToken));
    }
    public Optional<UserResponse> getUserById(String id) {
        return users.findById(id).map(UserMapper::toResponse);
    }
    public Optional<Iterable<UserResponse>> getAllUsers() {
        List<UserResponse> list = users.findAll().stream().map(UserMapper::toResponse).toList();
        return list.isEmpty() ? Optional.empty() : Optional.of(list);
    }

    public Optional<TokenResponse> generateTokens(TokenRequest request){
        if (request == null || request.refreshToken() == null) {
            return Optional.empty();
        }

        String providedRefresh = request.refreshToken();
        Optional<Token> storedRefreshOpt = tokenRepository.findByRefreshToken(providedRefresh);

        if (storedRefreshOpt.isEmpty()) {
            // Could be expired or not issued by us
            return Optional.empty();
        }

        Token storedRefresh = storedRefreshOpt.get();

        if (storedRefresh.isBlacklisted()) {
            return Optional.empty();
        }

        // Ensure the refresh token is valid (signature + expiration)
        if (!jwtProvider.isTokenValid(providedRefresh)) {
            return Optional.empty();
        }

        // Extract subject (user id) from refresh token
        Optional<String> maybeUserId = jwtProvider.getSubject(providedRefresh);
        if (maybeUserId.isEmpty()) {
            return Optional.empty();
        }

        String userId = maybeUserId.get();

        Optional<User> userOpt = users.findById(userId);
        if (userOpt.isEmpty()) {
            return Optional.empty();
        }

        User user = userOpt.get();

        // Blacklist both provided tokens if they're present in DB
        Instant now = Instant.now();

        if (request.accessToken() != null) {
            tokenRepository.findByAccessToken(request.accessToken()).ifPresent(t -> {
                t.setBlacklisted(true);
                t.setBlacklistedAt(now);
                tokenRepository.save(t);
            });
        }

        // Blacklist the provided refresh token
        storedRefresh.setBlacklisted(true);
        storedRefresh.setBlacklistedAt(now);
        tokenRepository.save(storedRefresh);

        // Generate new tokens
        List<String> roles = user.getRoles().stream().map(Enum::name).collect(Collectors.toList());
        String newAccess = jwtProvider.generateAccessToken(user.getId(), roles, 15 * 60);
        String newRefresh = jwtProvider.generateRefreshToken(user.getId(), 7 * 24 * 60 * 60);

        Token newToken = new Token();
        newToken.setAccessToken(newAccess);
        newToken.setRefreshToken(newRefresh);
        newToken.setCreatedAt(now);
        newToken.setUser(user);
        tokenRepository.save(newToken);

        return Optional.of(new TokenResponse(newAccess, newRefresh));
    }
}