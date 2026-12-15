package com.hospital.backend.order.service;

import com.hospital.backend.encounter.common.SearchTerm;
import com.hospital.backend.order.dto.DrugView;
import com.hospital.backend.order.dto.ExamItemView;
import com.hospital.backend.order.repository.DrugRepository;
import com.hospital.backend.order.repository.ExamItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 약품·검사항목 기준정보 (4-6, 4-7). */
@Service
@Transactional(readOnly = true)
public class MasterDataService {
    private final DrugRepository drugs;
    private final ExamItemRepository examItems;

    public MasterDataService(DrugRepository drugs, ExamItemRepository examItems) {
        this.drugs = drugs;
        this.examItems = examItems;
    }

    public List<DrugView> drugs(String q) {
        String term = SearchTerm.normalize(q);
        var found = term == null ? drugs.findAllByOrderByCode() : drugs.search(SearchTerm.contains(term));
        return found.stream().map(d -> new DrugView(d.getCode(), d.getName(), d.getIngredient(), d.getForm(),
                d.getUnit(), d.getUnitPrice())).toList();
    }

    public List<ExamItemView> examItems(String q) {
        String term = SearchTerm.normalize(q);
        var found = term == null ? examItems.findAllByOrderByCode() : examItems.search(SearchTerm.contains(term));
        return found.stream().map(i -> new ExamItemView(i.getCode(), i.getName(), i.getCategory().label(),
                i.getReferenceRange(), i.getUnit(), i.getFee())).toList();
    }
}
