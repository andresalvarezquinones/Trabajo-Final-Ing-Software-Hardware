package com.iot.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import com.iot.models.entities.IrEvent;

public interface IrEventRepository extends JpaRepository<IrEvent, Integer> {}
