package com.sigme.app.daily.checklist;

import com.sigme.app.daily.checklist.domain.ChecklistCategory;
import com.sigme.app.daily.checklist.domain.ChecklistItem;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

final class ChecklistFixture {

    private ChecklistFixture() {}

    static ChecklistItem item(String code, String label, short order) {
        ChecklistItem item = BeanUtils.instantiateClass(ChecklistItem.class);
        ReflectionTestUtils.setField(item, "itemCode", code);
        ReflectionTestUtils.setField(item, "category", ChecklistCategory.ROUTINE);
        ReflectionTestUtils.setField(item, "defaultLabel", label);
        ReflectionTestUtils.setField(item, "displayOrder", order);
        return item;
    }
}