package com.controlaccess.repositories;

import com.controlaccess.models.GlobalConfiguration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface GlobalConfigurationRepository extends JpaRepository<GlobalConfiguration, String> {
}
