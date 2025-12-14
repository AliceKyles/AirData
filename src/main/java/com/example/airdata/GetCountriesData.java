package com.example.airdata;

import com.example.airdata.repository.CountriesOfTheDay;
import com.example.airdata.repository.CountriesRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
public class GetCountriesData {

    private final CountriesRepository repository;

    GetCountriesData(@Autowired CountriesRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/arrivals")
    public String getArrivalsForDate(@RequestParam LocalDate date) {
        return getCountriesForDate(true, date);
    }

    @GetMapping("/departures")
    public String getDeparturesForDate(@RequestParam LocalDate date) {
        return getCountriesForDate(false, date);
    }

    @GetMapping("/all")
    public String getAllForDate(@RequestParam LocalDate date) {
        return getUniqueValues(repository.findByDate(date), true);
    }

    @GetMapping("/dates")
    public String getAllForDate(@RequestParam String country) {
        return getUniqueValues(repository.findByCountriesContainingIgnoreCase(country), false);
    }

    public String getUniqueValues(List<CountriesOfTheDay> countries, boolean country) {
        if (countries.isEmpty()) {
            throw new NotFoundException();
        }
        List<String> values = countries.stream().map(c -> country ? c.getCountries() : c.getDate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))).toList();
        if (country) {
            values = values.stream().flatMap(s -> Arrays.stream(s.split(","))).collect(Collectors.toList());
        }
        return StringUtils.collectionToCommaDelimitedString(values.stream().filter(Objects::nonNull).collect(Collectors.toSet()));
    }

    public String getCountriesForDate(boolean arrivals, LocalDate date) {
        CountriesOfTheDay country = repository.findByArrivalsAndDate(arrivals, date);
        if (country == null) {
            throw new NotFoundException();
        }
        return country.getCountries();
    }
}
