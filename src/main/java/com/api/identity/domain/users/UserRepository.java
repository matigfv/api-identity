package com.api.identity.domain.users;

import java.util.List;
import java.util.Optional;

public interface UserRepository {

    long count();

    List<User> findAll();

    List<User> findAllById(Iterable<Long> ids);

    Optional<User> findByEmail(String email);

    List<User> findByEmail(List<String> email);

    Optional<User> findById(Long id);

    User save(User entity);

    int updateUserType(String email, UserType userType);
}
