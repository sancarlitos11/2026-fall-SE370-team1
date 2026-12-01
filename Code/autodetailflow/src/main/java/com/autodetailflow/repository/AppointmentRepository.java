
package com.autodetailflow.repository;

import com.autodetailflow.model.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentRepository
        extends JpaRepository<Appointment, Integer> {

}
