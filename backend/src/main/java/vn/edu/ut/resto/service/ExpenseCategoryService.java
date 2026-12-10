package vn.edu.ut.resto.service;

import vn.edu.ut.resto.dto.response.ExpenseCategoryResponse;

import java.util.List;

public interface ExpenseCategoryService {

    List<ExpenseCategoryResponse> getCategories(boolean activeOnly);

    ExpenseCategoryResponse createCategory(String name);

    ExpenseCategoryResponse renameCategory(Long id, String name);

    ExpenseCategoryResponse setCategoryActive(Long id, boolean active);
}
