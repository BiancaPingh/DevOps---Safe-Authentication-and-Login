package unitbv.devops.authenticationapi.dto;

public record LoginResponse(
        boolean authenticated,
        UserResponse user,
        String accessToken,
        String refreshToken
) {}