package unitbv.devops.authenticationapi.dto;

public record TokenResponse(
        String accessToken,
        String refreshToken
) {}

