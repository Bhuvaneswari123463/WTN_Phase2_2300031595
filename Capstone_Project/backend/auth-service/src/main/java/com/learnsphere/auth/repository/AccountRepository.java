package com.learnsphere.auth.repository;

import com.learnsphere.auth.entity.Account;
import com.learnsphere.auth.entity.AccountStatus;
import com.learnsphere.auth.entity.Role;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountRepository extends JpaRepository<Account, String> {

    Optional<Account> findByEmail(String email);

    boolean existsByEmail(String email);

    List<Account> findTop50ByProfileProvisionedFalseOrderByCreatedAtAsc();

    @Query("""
            SELECT a FROM Account a
            WHERE (:role IS NULL OR a.role = :role)
              AND (:status IS NULL OR a.status = :status)
              AND (:search IS NULL OR LOWER(a.email) LIKE LOWER(CONCAT('%', :search, '%'))
                                  OR LOWER(a.fullName) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Account> search(
            @Param("role") Role role,
            @Param("status") AccountStatus status,
            @Param("search") String search,
            Pageable pageable
    );
}
