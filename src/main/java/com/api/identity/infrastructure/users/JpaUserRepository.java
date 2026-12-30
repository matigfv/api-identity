package com.api.identity.infrastructure.users;

import com.api.identity.domain.users.User;
import com.api.identity.domain.users.UserRepository;
import com.api.identity.domain.users.UserType;
import com.api.identity.infrastructure.users.datasource.jpa.UserJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaUserRepository implements UserRepository {

    private final UserJpaRepository jpa;

    @Override
    public long count() {
        return this.jpa.count();
    }

    @Override
    public List<User> findAll() {
        return this.jpa.findAll();
    }

    @Override
    public List<User> findAllById(Iterable<Long> ids) {
        return this.jpa.findAllById(ids);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return this.jpa.findByEmail(email);
    }

    @Override
    public List<User> findByEmail(List<String> email) {
        return this.jpa.findByEmail(email);
    }

    @Override
    public Optional<User> findById(Long id) {
        return this.jpa.findById(id);
    }

    @Override
    public User save(User entity) {
        return this.jpa.save(entity);
    }

    @Override
    public int updateUserType(String email, UserType userType) {
        return this.jpa.updateUserType(email, userType);
    }
}
