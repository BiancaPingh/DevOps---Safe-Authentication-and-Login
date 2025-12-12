package unitbv.devops.authenticationapi.dto;

public record TokenRequest(
        String accessToken,
        String refreshToken
) {}

