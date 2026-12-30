package com.api.identity.application.users;

import com.api.identity.domain.users.User;
import com.api.identity.dto.users.UserMe;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserMapper {

    @Mapping(target = "metadata", expression = "java(toMetadata(isFirstLogin, hasSeenTour, roles))")
    UserMe toUserMe(User user, boolean isFirstLogin, boolean hasSeenTour, List<String> roles);

    UserMe toUserMe(User user);

    List<UserMe> toUserMe(List<User> users);

    default UserMe.Metadata toMetadata(boolean isFirstLogin, boolean hasSeenTour, List<String> roles) {
        return UserMe.Metadata.builder()
                .isFirstLogin(isFirstLogin)
                .hasSeenTour(hasSeenTour)
                .userRole(roles)
                .build();
    }
}
