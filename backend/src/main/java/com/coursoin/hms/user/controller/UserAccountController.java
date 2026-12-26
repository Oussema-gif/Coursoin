package com.coursoin.hms.user.controller;

import com.coursoin.hms.auth.service.CustomUserDetailsService;
import com.coursoin.hms.common.api.ApiResponse;
import com.coursoin.hms.user.dto.CreateUserAccountRequest;
import com.coursoin.hms.user.dto.UserAccountResponse;
import com.coursoin.hms.user.service.UserAccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@PreAuthorize("hasRole('ADMINISTRATOR')")
public class UserAccountController {

    private final UserAccountService userAccountService;

    public UserAccountController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UserAccountResponse>> create(
            @Valid @RequestBody CreateUserAccountRequest request,
            @AuthenticationPrincipal
            CustomUserDetailsService.AccountPrincipal authenticatedUser) {

        UserAccountResponse response = userAccountService.create(
                request,
                authenticatedUser.getUserAccount().getId());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        response,
                        "User account created successfully"));
    }
}
