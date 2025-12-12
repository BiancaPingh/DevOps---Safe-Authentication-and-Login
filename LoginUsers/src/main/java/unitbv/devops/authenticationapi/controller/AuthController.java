package unitbv.devops.authenticationapi.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import unitbv.devops.authenticationapi.dto.*;
import unitbv.devops.authenticationapi.service.UserService;
import unitbv.devops.authenticationapi.user.User;
import unitbv.devops.authenticationapi.user.UserRepository;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService service;
    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;

    public AuthController(UserService service, AuthenticationManager authenticationManager, UserRepository userRepository) {
        this.service = service;
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody @Valid RegisterRequest request) {
        return service.register(request)
                .<ResponseEntity<?>>map(user -> ResponseEntity.status(HttpStatus.CREATED).body(user))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.CONFLICT)
                        .body(new SimpleError("Username or email already in use")));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody @Valid LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.usernameOrEmail(), request.password())
            );
            User user = (User) authentication.getPrincipal();
            return service.login(new LoginRequest(user.getEmail(), request.password()))
                    .map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new LoginResponse(false, null, null, null));
        }
    }

    //returns all users
    @GetMapping("/users")
    public ResponseEntity<Iterable<UserResponse>> getAllUsers() {
        return service.getAllUsers()
                .map(users -> ResponseEntity.<Iterable<UserResponse>>ok(users))
                .orElseGet(() -> ResponseEntity.<Iterable<UserResponse>>status(HttpStatus.NO_CONTENT).body(null));
    }

    //return user by id
    @GetMapping("/users/{id}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable String id) {
        return service.getUserById(id)
                .map(user -> ResponseEntity.ok(user))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body(null));
    }

    //add the tokens endpoint
    @PostMapping("/token")
    public ResponseEntity<TokenResponse> generateTokens(@RequestBody @Valid TokenRequest request) {
        return service.generateTokens(request)
                .map(tokens -> ResponseEntity.ok(tokens))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(null));
    }

    /** Minimal error payload for this lab (no global exception handler yet). */
    public record SimpleError(String error) {}


}