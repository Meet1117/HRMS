package com.meetech.hrms.employee.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A postal address (an employee has a current and a permanent one). {@code state} is an
 * {@code IndianState} code (e.g. MAHARASHTRA) when the country is India, otherwise free text.
 * Column names are set by the owner's {@code @AttributeOverride}s.
 */
@Getter
@Embeddable
@NoArgsConstructor
@AllArgsConstructor
public class Address {

    public static final String INDIA = "India";

    @Column(name = "address_line1", length = 200)
    private String line1;

    @Column(name = "address_line2", length = 200)
    private String line2;

    @Column(name = "address_line3", length = 200)
    private String line3;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "state", length = 60)
    private String state;

    @Column(name = "country", length = 60)
    private String country;

    @Column(name = "postal_code", length = 10)
    private String postalCode;

    public static Address empty() {
        return new Address(null, null, null, null, null, INDIA, null);
    }

    public Address copy() {
        return new Address(line1, line2, line3, city, state, country, postalCode);
    }
}
