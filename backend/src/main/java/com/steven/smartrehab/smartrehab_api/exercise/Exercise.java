package com.steven.smartrehab.smartrehab_api.exercise;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "exercises")
public class Exercise {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private String id;

    @Column(name = "name", nullable = false)
    private String name;

    protected Exercise() {
        // requis par JPA
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}