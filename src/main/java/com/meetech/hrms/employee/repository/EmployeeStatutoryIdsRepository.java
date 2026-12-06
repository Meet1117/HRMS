package com.meetech.hrms.employee.repository;

import java.util.Optional;

import com.meetech.hrms.employee.entity.EmployeeStatutoryIds;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeStatutoryIdsRepository extends JpaRepository<EmployeeStatutoryIds, Long> {

    Optional<EmployeeStatutoryIds> findByEmployeeId(Long employeeId);

    @Query("SELECT COUNT(s) > 0 FROM EmployeeStatutoryIds s WHERE s.panHash = :hash AND s.employee.id <> :employeeId")
    boolean panUsedByOther(@Param("hash") String hash, @Param("employeeId") Long employeeId);

    @Query("SELECT COUNT(s) > 0 FROM EmployeeStatutoryIds s WHERE s.aadhaarHash = :hash AND s.employee.id <> :employeeId")
    boolean aadhaarUsedByOther(@Param("hash") String hash, @Param("employeeId") Long employeeId);

    @Query("SELECT COUNT(s) > 0 FROM EmployeeStatutoryIds s WHERE s.uan = :uan AND s.employee.id <> :employeeId")
    boolean uanUsedByOther(@Param("uan") String uan, @Param("employeeId") Long employeeId);
}
