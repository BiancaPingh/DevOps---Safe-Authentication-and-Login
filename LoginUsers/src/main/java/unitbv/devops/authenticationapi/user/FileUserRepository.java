package unitbv.devops.authenticationapi.user;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.locks.ReentrantReadWriteLock;

@Repository
public class FileUserRepository implements UserRepository {

    private final Path storagePath;
    private final ObjectMapper mapper;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final Map<String, User> users = new HashMap<>();

    public FileUserRepository(ObjectMapper mapper, UserStorageProperties props) {
        this.mapper = mapper;
        this.storagePath = Paths.get(props.getFilePath());
        initFile();
        loadUsers();
    }

    private void initFile() {
        try {
            if (storagePath.getParent() != null) {
                Files.createDirectories(storagePath.getParent());
            }
            if (!Files.exists(storagePath)) {
                Files.writeString(storagePath, "[]");
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize user storage", e);
        }
    }

    private void loadUsers() {
        lock.writeLock().lock();
        try {
            List<User> list = mapper.readValue(Files.readString(storagePath), new TypeReference<List<User>>(){});
            users.clear();
            for (User u : list) {
                users.put(u.getId(), u);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to load users", e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void saveToFile() {
        lock.readLock().lock();
        try {
            List<User> list = new ArrayList<>(users.values());
            Files.writeString(storagePath,
                    mapper.writerWithDefaultPrettyPrinter().writeValueAsString(list),
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.CREATE);
        } catch (IOException e) {
            throw new RuntimeException("Failed to save users", e);
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public User save(User user) {
        lock.writeLock().lock();
        try {
            if (user.getId() == null || user.getId().isBlank()) {
                user.setId(UUID.randomUUID().toString());
            }
            users.put(user.getId(), user);
            saveToFile();
            return user;
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public Optional<User> findById(String id) {
        lock.readLock().lock();
        try {
            return Optional.ofNullable(users.get(id));
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public Optional<User> findByUsername(String username) {
        lock.readLock().lock();
        try {
            return users.values().stream()
                    .filter(u -> u.getUsername().equalsIgnoreCase(username))
                    .findFirst();
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public Optional<User> findByEmail(String email) {
        lock.readLock().lock();
        try {
            return users.values().stream()
                    .filter(u -> u.getEmail().equalsIgnoreCase(email))
                    .findFirst();
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public boolean existsByUsername(String username) {
        return findByUsername(username).isPresent();
    }

    @Override
    public boolean existsByEmail(String email) {
        return findByEmail(email).isPresent();
    }

    @Override
    public List<User> findAll() {
        lock.readLock().lock();
        try {
            return new ArrayList<>(users.values());
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public void deleteById(String id) {
        lock.writeLock().lock();
        try {
            users.remove(id);
            saveToFile();
        } finally {
            lock.writeLock().unlock();
        }
    }
}