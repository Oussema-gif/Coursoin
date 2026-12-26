package com.coursoin.hms.user.mapper;

import com.coursoin.hms.security.AuthenticatedUser;
import com.coursoin.hms.user.domain.UserAccount;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserAccountMapper {

    @Mapping(target = "userId", source = "id")
    @Mapping(
            target = "role",
            expression = "java(account.getRole() != null ? account.getRole().name() : null)"
    )
    @Mapping(
            target = "enabled",
            expression = "java(account.canAuthenticate(java.time.Instant.now()))"
    )
    @Mapping(
            target = "accountNonLocked",
            expression = "java(account.getStatus() != com.coursoin.hms.user.domain.UserAccountStatus.LOCKED)"
    )
    AuthenticatedUser toAuthenticatedUser(UserAccount account);
}