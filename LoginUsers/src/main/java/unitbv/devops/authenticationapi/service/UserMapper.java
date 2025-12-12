package unitbv.devops.authenticationapi.service;

import unitbv.devops.authenticationapi.dto.UserResponse;
import unitbv.devops.authenticationapi.user.Role;
import unitbv.devops.authenticationapi.user.User;

import java.util.Set;
import java.util.stream.Collectors;

public class UserMapper {

    public static UserResponse toResponse(User user) {
        Set<String> roleNames = user.getRoles().stream()
                .map(Role::name)
                .collect(Collectors.toSet());

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                roleNames,
                user.getCreatedAt(),
                user.isEnabled()
        );
    }
}