package com.lokesh.claims.service;

import com.lokesh.claims.dto.CustomerDtos.CustomerRequest;
import com.lokesh.claims.dto.CustomerDtos.CustomerResponse;
import com.lokesh.claims.exception.DuplicateResourceException;
import com.lokesh.claims.exception.ResourceNotFoundException;
import com.lokesh.claims.model.Customer;
import com.lokesh.claims.repository.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> findAll(String nameFilter) {
        List<Customer> customers = (nameFilter == null || nameFilter.isBlank())
                ? customerRepository.findAll()
                : customerRepository.findByFullNameContainingIgnoreCaseOrderByFullName(nameFilter.trim());
        return customers.stream().map(CustomerResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CustomerResponse findById(Long id) {
        return CustomerResponse.from(getEntity(id));
    }

    public CustomerResponse create(CustomerRequest request) {
        if (customerRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateResourceException("A customer with email " + request.email() + " already exists");
        }
        Customer customer = new Customer();
        copy(request, customer);
        return CustomerResponse.from(customerRepository.save(customer));
    }

    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = getEntity(id);
        if (customerRepository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new DuplicateResourceException("Another customer already uses email " + request.email());
        }
        copy(request, customer);
        return CustomerResponse.from(customerRepository.save(customer));
    }

    Customer getEntity(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", id));
    }

    private static void copy(CustomerRequest request, Customer customer) {
        customer.setFullName(request.fullName().trim());
        customer.setEmail(request.email().trim().toLowerCase());
        customer.setPhone(request.phone());
        customer.setCity(request.city());
    }
}
