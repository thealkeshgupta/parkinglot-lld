package repository;

import model.BaseEntity;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class InMemoryRepository <T extends BaseEntity> {
    private final Map<Integer, T> items = new ConcurrentHashMap<>();
    private final AtomicInteger lastId = new AtomicInteger(0);

    public T save(T item) {
        if (item.getId() == null) {
            item.setId(lastId.incrementAndGet());
            item.setCreatedAt(new Date());
        } else {
            lastId.accumulateAndGet(item.getId(), Math::max);
            item.setUpdatedAt(new Date());
        }

        items.put(item.getId(), item);
        return item;
    }

    public Optional<T> findById(Integer id) {
        return Optional.ofNullable(items.get(id));
    }

    public List<T> findAll(){
        return new ArrayList<>(items.values());
    }
}