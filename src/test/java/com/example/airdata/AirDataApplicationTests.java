package com.example.airdata;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AirDataApplicationTests {

    @Autowired
    private MockMvc mvc;

    @Test
    public void getArrivals() throws Exception {
        mvc.perform(MockMvcRequestBuilders.get("/arrivals?date=25.11.2025").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
        mvc.perform(MockMvcRequestBuilders.get("/arrivals?date=" + LocalDate.now().plusDays(1).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    public void getAll() throws Exception {
        String countries = mvc.perform(MockMvcRequestBuilders.get("/all?date=25.11.2025").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertNotNull(countries);
        List<String> countriesList = Arrays.stream(countries.split(",")).toList();
        assertEquals(3, countriesList.size());
        assertTrue(countriesList.stream().allMatch(StringUtils::hasText));
        mvc.perform(MockMvcRequestBuilders.get("/all?date=" + LocalDate.now().plusDays(1).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    public void getDates() throws Exception {
        String dates = mvc.perform(MockMvcRequestBuilders.get("/dates?country=france").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertNotNull(dates);
        List<LocalDate> dateList = Arrays.stream(dates.split(",")).map(s -> LocalDate.parse(s, DateTimeFormatter.ofPattern("dd.MM.yyyy"))).toList();
        assertTrue(dateList.size() >= 3);
        assertTrue(dateList.stream().noneMatch(Objects::isNull));
        mvc.perform(MockMvcRequestBuilders.get("/dates?country=Russia").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

}
