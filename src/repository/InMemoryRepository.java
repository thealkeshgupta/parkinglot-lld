package repository;

import model.BaseEntity;

import java.util.*;

public class InMemoryRepository <T extends BaseEntity> {
    private final Map<Integer, T> items = new LinkedHashMap<>();
    private int lastId = 0;

    public T save(T item) {
        if (item.getId() == null) {
            item.setId(++lastId);
            item.setCreatedAt(new Date());
        } else {
            lastId = Math.max(lastId, item.getId());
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