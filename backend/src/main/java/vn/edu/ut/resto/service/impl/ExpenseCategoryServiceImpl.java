package vn.edu.ut.resto.service.impl;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ut.resto.dto.response.ExpenseCategoryResponse;
import vn.edu.ut.resto.exception.DuplicateException;
import vn.edu.ut.resto.exception.ResourceNotFoundException;
import vn.edu.ut.resto.model.ExpenseCategory;
import vn.edu.ut.resto.repository.ExpenseCategoryRepository;
import vn.edu.ut.resto.service.ExpenseCategoryService;

import java.util.List;

@Service
public class ExpenseCategoryServiceImpl implements ExpenseCategoryService {

    private final ExpenseCategoryRepository categoryRepository;

    public ExpenseCategoryServiceImpl(ExpenseCategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExpenseCategoryResponse> getCategories(boolean activeOnly) {
        List<ExpenseCategory> categories = activeOnly
                ? categoryRepository.findByActiveTrueOrderByNameAsc()
                : categoryRepository.findAll(Sort.by("name"));
        return categories.stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public ExpenseCategoryResponse createCategory(String name) {
        return saveCategory(new ExpenseCategory(name));
    }

    @Override
    @Transactional
    public ExpenseCategoryResponse renameCategory(Long id, String name) {
        ExpenseCategory category = findForUpdate(id);
        category.setName(name);
        return saveCategory(category);
    }

    @Override
    @Transactional
    public ExpenseCategoryResponse setCategoryActive(Long id, boolean active) {
        ExpenseCategory category = findForUpdate(id);
        category.setActive(active);
        return toResponse(category);
    }

    private ExpenseCategory findForUpdate(Long id) {
        return categoryRepository.findForUpdateById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục chi phí có ID: " + id));
    }

    private ExpenseCategoryResponse saveCategory(ExpenseCategory category) {
        try {
            return toResponse(categoryRepository.saveAndFlush(category));
        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof ConstraintViolationException violation
                    && ExpenseCategory.UNIQUE_NAME_CONSTRAINT.equals(violation.getConstraintName())) {
                throw new DuplicateException("Tên danh mục chi phí đã tồn tại!");
            }
            throw ex;
        }
    }

    private ExpenseCategoryResponse toResponse(ExpenseCategory category) {
        return new ExpenseCategoryResponse(category.getId(), category.getName(), category.isActive());
    }
}
