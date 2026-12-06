package com.wms.server.user;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

class TestRepo implements UserRepository {

    private final List<User> users = new ArrayList<>();

    @Override
    public Optional<User> findByLogin(String login) {
        return users.stream().filter(u -> u.login().equalsIgnoreCase(login)).findFirst();
    }

    @Override
    public void save(User user) {
        users.add(user);
    }

    int size() {
        return users.size();
    }
}
