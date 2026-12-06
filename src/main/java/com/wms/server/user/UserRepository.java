package com.wms.server.user;

import java.util.Optional;


public interface UserRepository {

    Optional<User> findByLogin(String login);

    void save(User user);
}
