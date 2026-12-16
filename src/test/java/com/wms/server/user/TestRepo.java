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

    @Override
    public List<User> findAll() {
        return List.copyOf(users);
    }

    @Override
    public boolean updateRole(String login, Role role) {
        for (int i = 0; i < users.size(); i++) {
            User old = users.get(i);
            if (old.login().equalsIgnoreCase(login)) {
                users.set(i, new User(old.login(), role, old.salt(), old.passwordHash()));
                return true;
            }
        }
        return false;
    }

    int size() {
        return users.size();
    }
}
