package ch.martinelli.edu.hrs.core;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration(proxyBeanMethods = false)
public class HotelConfiguration {

    /**
     * The clock at the location of the hotel; "today" in the business rules is its current date.
     */
    @Bean
    public Clock clock(@Value("${hrs.hotel.time-zone}") ZoneId hotelTimeZone) {
        return Clock.system(hotelTimeZone);
    }

}
