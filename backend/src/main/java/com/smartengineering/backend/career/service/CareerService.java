package com.smartengineering.backend.career.service;

import com.smartengineering.backend.career.dao.CareerDAO;
import com.smartengineering.backend.career.model.Career;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
@org.springframework.context.annotation.Profile("!roadmap")
public class CareerService {

    private final CareerDAO careerDAO;

    public CareerService(CareerDAO careerDAO) {
        this.careerDAO = careerDAO;
    }

    public List<Career> getCareers() {
        return careerDAO.findAll();
    }
}
