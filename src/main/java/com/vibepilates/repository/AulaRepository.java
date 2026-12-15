package com.vibepilates.repository;

import com.vibepilates.model.Aula;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AulaRepository extends MongoRepository<Aula, String> {
}
