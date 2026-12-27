package repository;

import model.Bill;

import java.util.Optional;

public class BillRepository extends InMemoryRepository<Bill> {
    public Optional<Bill> findByTokenId(Integer tokenId) {
        return findAll().stream()
                .filter(b -> b.getToken() != null && tokenId.equals(b.getToken().getId()))
                .findFirst();
    }
}
