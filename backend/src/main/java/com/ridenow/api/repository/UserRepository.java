package com.ridenow.api.repository;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ridenow.api.entity.UserEntity;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    @EntityGraph(attributePaths = "roles")
    Optional<UserEntity> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    @Query("select count(distinct customer.id) from UserEntity customer join customer.roles role where role.code = 'CUSTOMER'")
    long countCustomers();

    @EntityGraph(attributePaths = "roles")
    @Query("""
        select distinct customer from UserEntity customer
        join customer.roles role
        where role.code = 'CUSTOMER'
          and (:search is null
               or lower(customer.fullName) like lower(concat('%', :search, '%'))
               or lower(customer.email) like lower(concat('%', :search, '%'))
               or lower(customer.phoneNumber) like lower(concat('%', :search, '%')))
        order by customer.createdAt desc
        """)
    List<UserEntity> searchCustomers(@Param("search") String search);
}
