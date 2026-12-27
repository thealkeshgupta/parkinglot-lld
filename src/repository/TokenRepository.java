package repository;

import model.Token;

import java.util.Optional;

public class TokenRepository extends InMemoryRepository<Token> {
    public Optional<Token> findByTokenNumber(String tokenNumber){
        return findAll().stream()
                .filter(t -> t.getTokenNumber() != null && tokenNumber.equals(t.getTokenNumber()))
                .findFirst();
    }
}
