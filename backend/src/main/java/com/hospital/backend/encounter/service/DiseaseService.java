package com.hospital.backend.encounter.service;

import com.hospital.backend.encounter.common.SearchTerm;
import com.hospital.backend.encounter.dto.DiseaseView;
import com.hospital.backend.encounter.repository.DiseaseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 4-5 질병 검색. */
@Service
@Transactional(readOnly = true)
public class DiseaseService {
    private final DiseaseRepository diseases;

    public DiseaseService(DiseaseRepository diseases) {
        this.diseases = diseases;
    }

    /** 질병코드로 시작하거나 질병명에 들어간 것. 질병코드 순. */
    public List<DiseaseView> search(String q) {
        String term = SearchTerm.normalize(q);
        if (term == null) return diseases.findAllViews();
        return diseases.searchViews(SearchTerm.startsWith(term), SearchTerm.contains(term));
    }
}
