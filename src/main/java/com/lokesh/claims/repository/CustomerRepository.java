package com.lokesh.claims.repository;

import com.lokesh.claims.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    List<Customer> findByFullNameContainingIgnoreCaseOrderByFullName(String namePart);
}
