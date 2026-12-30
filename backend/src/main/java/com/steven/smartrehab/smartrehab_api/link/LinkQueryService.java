package com.steven.smartrehab.smartrehab_api.link;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class LinkQueryService {

    private final TherapistPatientRepository links;

    public LinkQueryService(TherapistPatientRepository links) {
        this.links = links;
    }

    @Transactional(readOnly = true)
    public List<TherapistSummary> therapistsOf(UUID patientId) {
        return links.findTherapistsOf(patientId).stream()
                .map(u -> new TherapistSummary(u.id(), u.displayName(), u.linkedAt()))
                .toList();
    }

    // Les statistiques de seances seront branchees avec l'API des seances.
    @Transactional(readOnly = true)
    public List<PatientSummary> patientsOf(UUID therapistId) {
        return links.findPatientsOf(therapistId).stream()
                .map(u -> new PatientSummary(u.id(), u.displayName(), u.linkedAt(), 0, null, null))
                .toList();
    }
}