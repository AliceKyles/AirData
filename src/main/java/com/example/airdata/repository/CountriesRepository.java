package com.example.airdata.repository;

import org.springframework.data.repository.CrudRepository;

import java.time.LocalDate;
import java.util.List;

public interface CountriesRepository extends CrudRepository<CountriesOfTheDay, Long> {

    CountriesOfTheDay findByArrivalsAndDate(boolean arrivals, LocalDate date);

    List<CountriesOfTheDay> findByDate(LocalDate date);

    List<CountriesOfTheDay> findByCountriesContainingIgnoreCase(String countries);
}
