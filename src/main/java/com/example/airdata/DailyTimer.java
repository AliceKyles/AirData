package com.example.airdata;

import com.example.airdata.repository.CountriesOfTheDay;
import com.example.airdata.repository.CountriesRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.time.LocalDate;

@Component
public final class DailyTimer {

    private static final Logger log = LoggerFactory.getLogger(DailyTimer.class);

    private final CountriesRepository repository;

    DailyTimer(@Autowired CountriesRepository repository) {
        this.repository = repository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "0 0 0 * * MON-SAT")
    public void getYesterday() {
        getData(LocalDate.now().minusDays(1));
    }

    @Scheduled(cron = "0 0 0 * * SUN")
    public void getAllWeek() {
        LocalDate from = LocalDate.now().minusDays(7);
        LocalDate yesterday = from.plusDays(6);
        for (; !from.isAfter(yesterday); from = from.plusDays(1)) {
            getData(from);
        }
    }


    public void getData(LocalDate date) {
        if (date == null) {
            return;
        }
        log.info("Starting to gather data for " + date);
        CountriesOfTheDay record = new CountriesOfTheDay();
        record.setDate(date);
        try {
            addRecord(record, date, true);
            addRecord(record, date, false);
        } catch (Exception e) {
            log.error("Data gathering could not be complete: " + e.getMessage());
        }
    }

    private void addRecord(CountriesOfTheDay record, LocalDate date, boolean arrivals) throws IOException {
        String dataName = arrivals ? "Arrivals" : "Departures";
        if (repository.findByArrivalsAndDate(arrivals, date) == null) {
            record.setId(null);
            record.setArrivals(arrivals);
            record.setCountries(StringUtils.collectionToCommaDelimitedString(OpenSkyController.getInstance().getCountries(arrivals, date)));
            repository.save(record);
            log.info(dataName + " data gathered");
        } else {
            log.info(dataName + " data has been gathered already");
        }
    }
}
