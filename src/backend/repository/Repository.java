package backend.repository;

import java.util.List;
import java.util.Optional;

public interface Repository<T> {
    void save(T object);
    Optional<T> findById(String id);
    List<T> findAll();
    void update(T object);
    void deleteById(String id);
}