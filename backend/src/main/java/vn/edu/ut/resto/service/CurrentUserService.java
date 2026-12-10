package vn.edu.ut.resto.service;

import vn.edu.ut.resto.model.User;

import java.util.Optional;

public interface CurrentUserService {

    Optional<User> findCurrentUser();

    String getCurrentUsername();
}
