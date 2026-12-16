package com.wms.server.user;

import java.util.List;
import java.util.Optional;



public interface UserRepository {

    Optional<User> findByLogin(String login); //finds user by login

    void save(User user); //adds a new user

    List<User> findAll(); //every user, in file order

    boolean updateRole(String login, Role role); //false if there is no such login
}
