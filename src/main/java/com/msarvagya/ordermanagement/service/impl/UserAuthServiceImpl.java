package com.msarvagya.ordermanagement.service.impl;

import com.msarvagya.ordermanagement.exception.UnauthenticatedUserException;
import com.msarvagya.ordermanagement.repository.UsersRepository;
import com.msarvagya.ordermanagement.service.UserAuthService;

import java.util.UUID;

public class UserAuthServiceImpl implements UserAuthService {

    UsersRepository repository;

    @Override
    public void authenticateUser(UUID userId) {
        boolean isAuthenticated = repository.existsById(userId);
        if(!isAuthenticated) throw new UnauthenticatedUserException();
    }
}
