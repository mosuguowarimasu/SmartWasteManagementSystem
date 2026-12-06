package com.wms.server.user;

import java.util.Optional;



public interface UserRepository {

    Optional<User> findByLogin(String login); //finds user by login

    void save(User user); //save or update
}
