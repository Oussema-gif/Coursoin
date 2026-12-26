package com.coursoin.hms.security;

import java.util.Optional;

public interface UserSecurityService {

    Optional<AuthenticatedUser> loadById(Long userId);
}